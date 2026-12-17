package com.uyanik.app

import com.uyanik.app.ml.Alert
import com.uyanik.app.protection.IndicatorKind
import com.uyanik.app.protection.ProtectionProvenance
import com.uyanik.app.protection.ProtectionRoute
import com.uyanik.app.protection.ProtectionSource
import com.uyanik.app.protection.UnifiedProtectionMapper
import com.uyanik.app.protection.UnifiedRiskCategory
import com.uyanik.app.sms.SmsAnalyzer
import com.uyanik.app.sms.SmsInput
import com.uyanik.app.sms.SmsUrlExtractor
import com.uyanik.app.ui.prototype.PrototypeSecurityState
import com.uyanik.app.url.UrlAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Comprehensive unit tests for Phase 3.2.3 Unified Protection orchestration & result contract.
 */
class UnifiedProtectionTest {

    @Test
    fun callMappingPreservesRiskAndUnknownAndSignals() {
        val red = UnifiedProtectionMapper.fromCallAlert(Alert.RED, setOf("resmi_kimlik_iddiasi", "para_altin_talebi"), timestampMs = 100L)
        assertEquals(ProtectionSource.CALL, red.source)
        assertEquals(UnifiedRiskCategory.HIGH_RISK, red.category)
        assertEquals(2, red.indicators.size)
        assertTrue(red.indicators.all { it.kind == IndicatorKind.HEURISTIC })

        val yellow = UnifiedProtectionMapper.fromCallAlert(Alert.YELLOW, setOf("tehdit_aciliyet"))
        assertEquals(UnifiedRiskCategory.SUSPICIOUS, yellow.category)

        val green = UnifiedProtectionMapper.fromCallAlert(Alert.GREEN)
        assertEquals(UnifiedRiskCategory.SAFE, green.category)
        assertEquals("Bilinen Bir Tehdit Bulunamadı", green.category.titleTr)

        val unknown = UnifiedProtectionMapper.fromCallAlert(null)
        assertEquals(UnifiedRiskCategory.UNKNOWN, unknown.category)
        assertTrue(unknown.indicators.any { it.kind == IndicatorKind.UNVERIFIED })
    }

    @Test
    fun smsMappingRedactsRawBodyAndClassifiesIndicatorKinds() {
        val secret = "SECRET_OTP_CANARY_8842"
        val smsRes = SmsAnalyzer.analyze(
            SmsInput(
                sender = "+447911123456",
                body = "PTT kargonuz askida $secret odeme icin https://ptt-kargo.xyz",
            )
        )
        val unified = UnifiedProtectionMapper.fromSms(smsRes, ProtectionProvenance.EXTERNAL_SHARE, timestampMs = 200L)
        assertEquals(ProtectionSource.SMS, unified.source)
        assertEquals(ProtectionProvenance.EXTERNAL_SHARE, unified.provenance)
        assertEquals(UnifiedRiskCategory.HIGH_RISK, unified.category)
        assertFalse("Raw SMS body must never leak into inputReference", unified.inputReference.contains(secret))
        assertTrue(unified.indicators.any { it.kind == IndicatorKind.TECHNICAL })
        assertTrue(unified.indicators.any { it.kind == IndicatorKind.HEURISTIC })

        val empty = UnifiedProtectionMapper.fromSms(SmsAnalyzer.analyze(SmsInput(body = "alo")))
        assertEquals(UnifiedRiskCategory.UNKNOWN, empty.category)
        assertTrue(empty.indicators.any { it.kind == IndicatorKind.UNVERIFIED })
    }

    @Test
    fun urlMappingRedactsQueryTokensAndPreservesUnknown() {
        val urlRes = UrlAnalyzer.analyze("https://edevlet-iade.xyz/odeme?token=SECRET_TOKEN_773")
        val unified = UnifiedProtectionMapper.fromUrl(urlRes, ProtectionProvenance.CLIPBOARD_PASTE, timestampMs = 300L)
        assertEquals(ProtectionSource.URL, unified.source)
        assertEquals("edevlet-iade.xyz", unified.inputReference)
        assertFalse("Query token must never leak into inputReference", unified.inputReference.contains("SECRET_TOKEN_773"))
        assertEquals(UnifiedRiskCategory.HIGH_RISK, unified.category)

        val malformed = UnifiedProtectionMapper.fromUrl(UrlAnalyzer.analyze("not-a-url"))
        assertEquals(UnifiedRiskCategory.UNKNOWN, malformed.category)
    }

    @Test
    fun smsToUrlCrossEngineInspectionPreservesProvenance() {
        val extracted = SmsUrlExtractor.extract("Hemen tiklayin: https://ziraat-onay.xyz/giris")
        assertEquals(1, extracted.size)
        val unified = UnifiedProtectionMapper.inspectSmsExtractedUrl(
            extracted = extracted[0],
            smsProvenance = ProtectionProvenance.EXTERNAL_SHARE,
            timestampMs = 400L,
        )
        assertEquals(ProtectionSource.URL, unified.source)
        assertEquals(ProtectionProvenance.SMS_EXTRACTED_URL, unified.provenance)
        assertEquals(UnifiedRiskCategory.HIGH_RISK, unified.category)
        assertNotNull(unified.sourceOriginNote)
        assertTrue(unified.sourceOriginNote!!.contains("SMS"))
        assertTrue(unified.sourceOriginNote!!.contains(ProtectionProvenance.EXTERNAL_SHARE.labelTr))
    }

    @Test
    fun recentEventsAreNonPiiAndCappedAndNoScoreAveraging() {
        // 1 HIGH_RISK + 9 SAFE -> aggregateStatus MUST be HIGH_RISK (never averaged down!)
        var events = emptyList<com.uyanik.app.protection.RecentProtectionEvent>()
        val hr = UnifiedProtectionMapper.fromUrl(UrlAnalyzer.analyze("https://edevlet-iade.xyz/odeme"))
        events = UnifiedProtectionMapper.appendRecentEvent(events, UnifiedProtectionMapper.toRecentEvent(hr, 1L))
        for (i in 2L..9L) {
            val safe = UnifiedProtectionMapper.fromUrl(UrlAnalyzer.analyze("https://www.turkiye.gov.tr"))
            events = UnifiedProtectionMapper.appendRecentEvent(events, UnifiedProtectionMapper.toRecentEvent(safe, i))
        }
        assertEquals(PrototypeSecurityState.HIGH_RISK, UnifiedProtectionMapper.aggregateStatus(events))

        // Add more beyond MAX_RECENT_EVENTS -> trimmed to 10
        for (i in 10L..15L) {
            val safe = UnifiedProtectionMapper.fromSms(SmsAnalyzer.analyze(SmsInput(body = "Merhaba anne aksam yemege geliyorum.")))
            events = UnifiedProtectionMapper.appendRecentEvent(events, UnifiedProtectionMapper.toRecentEvent(safe, i))
        }
        assertEquals(UnifiedProtectionMapper.MAX_RECENT_EVENTS, events.size)

        // Empty and all-UNKNOWN stay NOT_ANALYZED
        assertEquals(PrototypeSecurityState.NOT_ANALYZED, UnifiedProtectionMapper.aggregateStatus(emptyList()))
        val unk = UnifiedProtectionMapper.toRecentEvent(UnifiedProtectionMapper.fromCallAlert(null), 99L)
        assertEquals(PrototypeSecurityState.NOT_ANALYZED, UnifiedProtectionMapper.aggregateStatus(listOf(unk)))
    }

    @Test
    fun navigationRouteModelsAndTurkishLabelsAndSemantics() {
        val home: ProtectionRoute = ProtectionRoute.Home
        val sms: ProtectionRoute = ProtectionRoute.Sms
        val url: ProtectionRoute = ProtectionRoute.Url(
            prefillUrl = "https://bit.ly/abc",
            prefillNonce = 1,
            provenance = ProtectionProvenance.SMS_EXTRACTED_URL,
            originNote = "SMS içinden",
        )
        assertTrue(home is ProtectionRoute.Home)
        assertTrue(sms is ProtectionRoute.Sms)
        assertTrue(url is ProtectionRoute.Url)
        assertEquals("Çağrı Koruması", ProtectionSource.CALL.labelTr)
        assertEquals("Mesaj Kontrolü", ProtectionSource.SMS.labelTr)
        assertEquals("Bağlantı Kontrolü", ProtectionSource.URL.labelTr)
        assertEquals("Teknik belirti", IndicatorKind.TECHNICAL.labelTr)
        assertEquals("Sezgisel uyarı", IndicatorKind.HEURISTIC.labelTr)
        assertEquals("Doğrulanamadı", IndicatorKind.UNVERIFIED.labelTr)
        for (cat in UnifiedRiskCategory.entries) {
            assertTrue(cat.accessibleStateTr.isNotBlank())
        }
    }

    @Test
    fun protectionPackageHasNoLoggingPersistenceNetworkOrClf4RuntimeCoupling() {
        val dir = File("src/main/java/com/uyanik/app/protection")
        val shared = File("src/main/java/com/uyanik/app/ui/prototype/SharedResultComponents.kt")
        val files = dir.listFiles()?.toList().orEmpty() + shared
        val forbidden = listOf(
            "import android.util.Log",
            "ACTION_VIEW",
            "WebView",
            "ClassifierRuntime",
            "ModelSlot",
            "SignalClassifier",
            "SharedPreferences",
            "openFileOutput",
            "HttpURLConnection",
            "OkHttpClient",
            "READ_SMS",
        )
        for (f in files) {
            assertTrue("Missing ${f.path}", f.exists())
            val code = f.readLines().filterNot { it.trimStart().startsWith("*") || it.trimStart().startsWith("//") }.joinToString("\n")
            for (tok in forbidden) {
                assertFalse("Forbidden token '$tok' in ${f.name}", code.contains(tok))
            }
        }
    }
}
