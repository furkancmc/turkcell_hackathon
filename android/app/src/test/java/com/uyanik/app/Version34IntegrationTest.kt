package com.uyanik.app

import com.uyanik.app.ml.ActiveModel
import com.uyanik.app.ml.Alert
import com.uyanik.app.protection.ProtectionProvenance
import com.uyanik.app.protection.ProtectionSource
import com.uyanik.app.protection.UnifiedProtectionMapper
import com.uyanik.app.protection.UnifiedRiskCategory
import com.uyanik.app.safety.CallResultSanitizer
import com.uyanik.app.safety.GuidanceKind
import com.uyanik.app.safety.GuidanceOrigin
import com.uyanik.app.safety.RedactedProtectionSummary
import com.uyanik.app.safety.SafetyCodeAllowlist
import com.uyanik.app.safety.SafetyGuidanceEngine
import com.uyanik.app.sms.SmsAnalyzer
import com.uyanik.app.sms.SmsInput
import com.uyanik.app.ui.QuestionActivity
import com.uyanik.app.ui.prototype.modelAvailabilityLabelTr
import com.uyanik.app.url.UrlAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Version 3.4 integration, redaction, and privacy-boundary regression tests
 * (completing M3.4.3 Assistant Evolution & M3.4.4 Cross-Domain Integration).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Version34IntegrationTest {

    @Test
    fun assistantSourceRemovesMisleadingPreviewAndDisclosesLocalScope() {
        val src = File("src/main/java/com/uyanik/app/ui/prototype/AssistantScreen.kt").readText()
        assertFalse("Misleading YEREL ÖNİZLEME fallback must stay removed", src.contains("YEREL ÖNİZLEME"))
        assertTrue("Assistant must disclose it is not a generative chatbot", src.contains("üretken bir sohbet botu değildir"))
        assertTrue("Assistant must show honest failure tag", src.contains("İNCELEME TAMAMLANAMADI"))
        assertFalse("Private assistant messages must never use rememberSaveable", src.contains("messages by rememberSaveable"))
    }

    @Test
    fun protectAppSavesOnlyTopLevelTabNameAndKeepsSensitiveStateTransient() {
        val src = File("src/main/java/com/uyanik/app/ui/prototype/ProtectPrototypeApp.kt").readText()
        assertTrue("Top-level tab must use rememberSaveable", src.contains("savedTabName by rememberSaveable"))
        val saveableCallLines = src.lines().filter { line ->
            val t = line.trimStart()
            !t.startsWith("import ") && !t.startsWith("//") && !t.startsWith("*") && line.contains("rememberSaveable")
        }
        assertEquals("Only savedTabName should call rememberSaveable in ProtectPrototypeApp", 1, saveableCallLines.size)
        assertTrue(saveableCallLines.single().contains("savedTabName"))
    }

    @Test
    fun questionActivityRedactedResultIntentFiltersUnknownSignalsAndOmitsTranscript() {
        val intent = QuestionActivity.buildRedactedResultIntent(
            alert = Alert.RED,
            signals = setOf("resmi_kimlik_iddiasi", "INJECTED_RAW_TRANSCRIPT_05321234567", "tehdit_aciliyet"),
        )
        assertEquals("RED", intent.getStringExtra(QuestionActivity.EXTRA_RESULT_ALERT))
        val returned = intent.getStringArrayListExtra(QuestionActivity.EXTRA_RESULT_SIGNALS)?.toSet()
        assertEquals(setOf("resmi_kimlik_iddiasi", "tehdit_aciliyet"), returned)
        assertEquals(2, intent.extras?.keySet()?.size)

        val unknownIntent = QuestionActivity.buildRedactedResultIntent(null, setOf("BAD_CODE"))
        assertNull(unknownIntent.getStringExtra(QuestionActivity.EXTRA_RESULT_ALERT))
        assertTrue(unknownIntent.getStringArrayListExtra(QuestionActivity.EXTRA_RESULT_SIGNALS).isNullOrEmpty())

        val parsed = CallResultSanitizer.sanitize(
            unknownIntent.getStringExtra(QuestionActivity.EXTRA_RESULT_ALERT),
            unknownIntent.getStringArrayListExtra(QuestionActivity.EXTRA_RESULT_SIGNALS),
        )
        assertNull(parsed.alert)
        assertTrue(parsed.signals.isEmpty())
    }

    @Test
    fun structuredExplanationStripsRawPiiAndExplainsAllRequiredSections() {
        val secret = "TOP_SECRET_SMS_TOKEN_7788"
        val smsRes = SmsAnalyzer.analyze(
            SmsInput(body = "PTT kargonuz teslim edilemedi $secret hemen https://ptt-kargo.xyz/odeme?tok=999")
        )
        val unified = UnifiedProtectionMapper.fromSms(smsRes, ProtectionProvenance.MANUAL_INPUT)
        val summary = RedactedProtectionSummary.from(unified)
        val exp = SafetyGuidanceEngine.buildStructuredExplanation(summary)

        assertEquals(GuidanceOrigin.SMS_PROTECTION, exp.origin)
        assertEquals(GuidanceKind.DETERMINISTIC_RULE, exp.kind)
        assertTrue(exp.whatItMeansTr.isNotBlank())
        assertTrue(exp.whatItEstablishesTr.isNotBlank())
        assertTrue(exp.whatItDoesNotEstablishTr.isNotBlank())
        assertNull(exp.whyUnknownTr)
        assertTrue(exp.nextStepsTr.isNotEmpty())
        assertEquals("sms_kargo", exp.recommendedLessonId)

        val serialized = exp.toString()
        assertFalse("Raw SMS secret must never appear in structured explanation", serialized.contains(secret))
        assertFalse("Raw URL query token must never appear in structured explanation", serialized.contains("tok=999"))
    }

    @Test
    fun structuredExplanationForUrlPreservesHostOnlyAndUnknownRemainsInconclusive() {
        val urlRes = UrlAnalyzer.analyze("https://e-devlet-giris.xyz/dogrula?tc=11111111111")
        val urlSummary = RedactedProtectionSummary.from(UnifiedProtectionMapper.fromUrl(urlRes))
        val urlExp = SafetyGuidanceEngine.buildStructuredExplanation(urlSummary)
        assertEquals("e-devlet-giris.xyz", urlExp.summary.safeHostOnly)
        assertFalse(urlExp.toString().contains("11111111111"))
        assertFalse(urlExp.toString().contains("/dogrula"))

        val unknownUnified = UnifiedProtectionMapper.fromCallAlert(null, emptySet())
        val unknownExp = SafetyGuidanceEngine.buildStructuredExplanation(RedactedProtectionSummary.from(unknownUnified))
        assertEquals(UnifiedRiskCategory.UNKNOWN, unknownExp.summary.category)
        assertEquals(GuidanceKind.UNVERIFIED, unknownExp.kind)
        assertNotNull("UNKNOWN must explain why it remains inconclusive", unknownExp.whyUnknownTr)
        assertTrue(unknownExp.whatItMeansTr.contains("güvenli kabul edilmez"))
    }

    @Test
    fun explainIndicatorCodeCoversAllAllowlistedCodesAndNeverEchoesUnknown() {
        for (code in SafetyCodeAllowlist.ALLOWED_CODES) {
            val text = SafetyGuidanceEngine.explainIndicatorCodeTr(code)
            assertTrue("Missing Turkish explanation for $code", text.isNotBlank())
        }
        val injected = "SECRET_PHONE_05559998877"
        val fallback = SafetyGuidanceEngine.explainIndicatorCodeTr(injected)
        assertFalse("Unknown indicator code must never be echoed", fallback.contains(injected))
    }

    @Test
    fun modelAvailabilityLabelsAreExplicitAndDeterministic() {
        assertTrue(modelAvailabilityLabelTr(ActiveModel.NONE, isDisposed = true).contains("Kullanılamıyor"))
        assertTrue(modelAvailabilityLabelTr(ActiveModel.NONE, isDisposed = false).contains("Hazır"))
        assertTrue(modelAvailabilityLabelTr(ActiveModel.ASR, isDisposed = false).contains("SEDA"))
        assertTrue(modelAvailabilityLabelTr(ActiveModel.CLASSIFIER, isDisposed = false).contains("clf4"))
    }

    @Test
    fun explainRedactedSummaryMatchesExplainResultDeterministically() {
        val unified = UnifiedProtectionMapper.fromCallAlert(Alert.YELLOW, setOf("tehdit_aciliyet"))
        val redacted = RedactedProtectionSummary.from(unified)
        assertEquals(
            SafetyGuidanceEngine.explainResult(unified),
            SafetyGuidanceEngine.explainRedactedSummary(redacted),
        )
    }
}
