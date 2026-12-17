package com.uyanik.app

import com.uyanik.app.ml.Alert
import com.uyanik.app.protection.ProtectionProvenance
import com.uyanik.app.protection.ProtectionSource
import com.uyanik.app.protection.UnifiedProtectionMapper
import com.uyanik.app.protection.UnifiedRiskCategory
import com.uyanik.app.safety.AcademyRecommendationEngine
import com.uyanik.app.safety.CallResultSanitizer
import com.uyanik.app.safety.GuidanceKind
import com.uyanik.app.safety.GuidanceOrigin
import com.uyanik.app.safety.RecommendationReason
import com.uyanik.app.safety.RedactedProtectionSummary
import com.uyanik.app.safety.SafetyCodeAllowlist
import com.uyanik.app.safety.SafetyContextSnapshot
import com.uyanik.app.safety.SafetyGuidanceEngine
import com.uyanik.app.safety.SafetyHandoffAction
import com.uyanik.app.sms.SmsAnalyzer
import com.uyanik.app.sms.SmsInput
import com.uyanik.app.ui.prototype.AcademyCatalog
import com.uyanik.app.url.UrlAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Comprehensive unit test suite for Phase 3.4.1 (M3.4.1 — Safety Intelligence Core).
 * Covers contracts, allowlists, redaction, determinism, Academy recommendations,
 * ActivityResult sanitization, and strict static privacy/purity source guards.
 */
class SafetyIntelligenceTest {

    // --- 1. Safety Contracts & Allowlists (DeepSeek condition) ---

    @Test
    fun safetyContextSnapshotFiltersUnknownCodesAndCapsAt16() {
        val raw = listOf("CARGO_FEE", "UNKNOWN_INJECTED_PII_05321234567", "IBAN_PAYMENT", "CARGO_FEE") +
            SafetyCodeAllowlist.ALLOWED_CODES.take(25)
        val snap = SafetyContextSnapshot.of(
            highestCategory = UnifiedRiskCategory.HIGH_RISK,
            eventCount = -5, // clamped to 0
            lastSource = ProtectionSource.SMS,
            lastProvenance = ProtectionProvenance.EXTERNAL_SHARE,
            lastIndicatorCodes = raw,
        )
        assertEquals(0, snap.eventCount)
        assertTrue(snap.lastIndicatorCodes.size <= SafetyCodeAllowlist.MAX_CODES)
        assertFalse(snap.lastIndicatorCodes.any { it.contains("PII") })
        assertTrue(snap.lastIndicatorCodes.all { it in SafetyCodeAllowlist.ALLOWED_CODES })
    }

    @Test
    fun sanitizeHostOnlyRejectsPathsQueriesUserinfoPortsAndWhitespace() {
        assertEquals("ptt-kargo.xyz", SafetyCodeAllowlist.sanitizeHostOnly("  PTT-KARGO.XYZ. "))
        assertNull(SafetyCodeAllowlist.sanitizeHostOnly("https://ptt-kargo.xyz/login"))
        assertNull(SafetyCodeAllowlist.sanitizeHostOnly("ptt-kargo.xyz?token=123"))
        assertNull(SafetyCodeAllowlist.sanitizeHostOnly("ptt-kargo.xyz#frag"))
        assertNull(SafetyCodeAllowlist.sanitizeHostOnly("user@ptt-kargo.xyz"))
        assertNull(SafetyCodeAllowlist.sanitizeHostOnly("ptt-kargo.xyz:8443"))
        assertNull(SafetyCodeAllowlist.sanitizeHostOnly("bad host.com"))
        assertNull(SafetyCodeAllowlist.sanitizeHostOnly("localhost"))
        assertNull(SafetyCodeAllowlist.sanitizeHostOnly("a..b.com"))
        assertNull(SafetyCodeAllowlist.sanitizeHostOnly(null))
    }

    @Test
    fun redactedProtectionSummaryStripsRawSmsAndUrlQueryTokens() {
        val smsSecret = "SECRET_SMS_BODY_9911"
        val smsUnified = UnifiedProtectionMapper.fromSms(
            SmsAnalyzer.analyze(SmsInput(body = "PTT kargonuz askida $smsSecret https://ptt-kargo.xyz/odeme")),
            ProtectionProvenance.EXTERNAL_SHARE,
        )
        val smsRedacted = RedactedProtectionSummary.from(smsUnified)
        assertEquals(ProtectionSource.SMS, smsRedacted.source)
        assertEquals(GuidanceKind.DETERMINISTIC_RULE, smsRedacted.kind)
        assertNull(smsRedacted.safeHostOnly)
        assertFalse(smsRedacted.toString().contains(smsSecret))

        val urlUnified = UnifiedProtectionMapper.fromUrl(
            UrlAnalyzer.analyze("https://edevlet-iade.xyz/odeme?token=SECRET_TOK_77"),
            ProtectionProvenance.CLIPBOARD_PASTE,
        )
        val urlRedacted = RedactedProtectionSummary.from(urlUnified)
        assertEquals("edevlet-iade.xyz", urlRedacted.safeHostOnly)
        assertFalse(urlRedacted.toString().contains("SECRET_TOK_77"))

        val callUnknown = UnifiedProtectionMapper.fromCallAlert(null)
        assertEquals(GuidanceKind.UNVERIFIED, RedactedProtectionSummary.from(callUnknown).kind)
    }

    @Test
    fun callResultSanitizerFiltersOnlyValidAlertsAndDecisionSignals() {
        val valid = CallResultSanitizer.sanitize("red", listOf("resmi_kimlik_iddiasi", "RAW_TRANSCRIPT_LEAK", "para_altin_talebi"))
        assertEquals(Alert.RED, valid.alert)
        assertEquals(setOf("resmi_kimlik_iddiasi", "para_altin_talebi"), valid.signals)

        val invalid = CallResultSanitizer.sanitize("MALICIOUS_VALUE", listOf("DROP TABLE"))
        assertNull(invalid.alert)
        assertTrue(invalid.signals.isEmpty())

        assertEquals(Alert.GREEN, CallResultSanitizer.sanitize("GREEN", null).alert)
        assertEquals(Alert.YELLOW, CallResultSanitizer.sanitize("yellow", emptyList()).alert)
    }

    // --- 2. SafetyGuidanceEngine ---

    @Test
    fun guidanceEngineIsDeterministicAndPreservesUnknown() {
        val emptyCards = SafetyGuidanceEngine.generate(SafetyContextSnapshot.EMPTY)
        assertEquals(1, emptyCards.size)
        assertEquals(GuidanceOrigin.GENERAL_ASSISTANCE, emptyCards[0].origin)
        assertEquals(GuidanceKind.EDUCATIONAL_GUIDE, emptyCards[0].kind)

        val unknownSnap = SafetyContextSnapshot.of(
            highestCategory = UnifiedRiskCategory.UNKNOWN,
            eventCount = 1,
            lastSource = ProtectionSource.URL,
            lastProvenance = ProtectionProvenance.MANUAL_INPUT,
            lastIndicatorCodes = listOf("MALFORMED_URL"),
        )
        val unknownCards = SafetyGuidanceEngine.generate(unknownSnap)
        assertEquals(1, unknownCards.size)
        assertEquals(GuidanceKind.UNVERIFIED, unknownCards[0].kind)
        assertFalse(unknownCards[0].titleTr.contains("Bilinen Bir Tehdit Bulunamadı"))
        // Determinism
        assertEquals(unknownCards, SafetyGuidanceEngine.generate(unknownSnap))
    }

    @Test
    fun guidanceEngineDistinguishesClassifierRuleAndEducationalAndAvoidsDuplicates() {
        val smsSnap = SafetyContextSnapshot.of(
            highestCategory = UnifiedRiskCategory.HIGH_RISK,
            eventCount = 3,
            lastSource = ProtectionSource.SMS,
            lastProvenance = ProtectionProvenance.EXTERNAL_SHARE,
            lastIndicatorCodes = listOf("CARGO_FEE", "CARGO_FEE", "kurye_teslim"),
        )
        val cards = SafetyGuidanceEngine.generate(smsSnap)
        assertEquals(2, cards.size)
        assertEquals(cards.map { it.id }.distinct().size, cards.size)
        assertEquals(GuidanceOrigin.SMS_PROTECTION, cards[0].origin)
        assertEquals(GuidanceKind.DETERMINISTIC_RULE, cards[0].kind)
        assertEquals(ProtectionProvenance.EXTERNAL_SHARE, cards[0].provenance)
        assertTrue(cards[0].handoffAction is SafetyHandoffAction.OpenFamilyHelp)

        assertEquals(GuidanceOrigin.ACADEMY, cards[1].origin)
        assertEquals(GuidanceKind.EDUCATIONAL_GUIDE, cards[1].kind)
        assertEquals("sms_kargo", cards[1].recommendedLessonId)

        val callSnap = SafetyContextSnapshot.of(
            highestCategory = UnifiedRiskCategory.SUSPICIOUS,
            eventCount = 1,
            lastSource = ProtectionSource.CALL,
            lastIndicatorCodes = listOf("resmi_kimlik_iddiasi"),
        )
        val callCards = SafetyGuidanceEngine.generate(callSnap)
        assertEquals(GuidanceKind.MODEL_CLASSIFIER, callCards[0].kind)
        assertEquals("telefon_polis_savci", callCards[1].recommendedLessonId)

        val safeSnap = SafetyContextSnapshot.of(
            highestCategory = UnifiedRiskCategory.SAFE,
            eventCount = 2,
            lastSource = ProtectionSource.URL,
        )
        val safeCards = SafetyGuidanceEngine.generate(safeSnap)
        assertTrue(safeCards[0].explanationTr.contains("kesin güvenlik garantisi değildir"))
    }

    // --- 3. AcademyRecommendationEngine ---

    @Test
    fun academyKnownLessonsStayInSyncWithAcademyCatalog() {
        assertEquals(
            AcademyCatalog.LESSONS.map { it.id },
            AcademyRecommendationEngine.KNOWN_LESSONS.map { it.id },
        )
        assertEquals(
            AcademyCatalog.LESSONS.map { it.category.name },
            AcademyRecommendationEngine.KNOWN_LESSONS.map { it.categoryId },
        )
    }

    @Test
    fun academyRecommendationPriorityAndEdgeCases() {
        // 1. Empty progress -> featured lesson
        val emptyRec = AcademyRecommendationEngine.recommendNext()
        assertEquals("telefon_polis_savci", emptyRec.lesson.id)
        assertEquals(RecommendationReason.NEXT_IN_CATALOG, emptyRec.reason)
        assertFalse(emptyRec.isOptionalReview)

        // 2. In-progress beats indicator match
        val contRec = AcademyRecommendationEngine.recommendNext(
            inProgressIds = setOf("banka_iban", "nonexistent_lesson"),
            recentIndicatorCodes = listOf("CARGO_FEE"),
        )
        assertEquals("banka_iban", contRec.lesson.id)
        assertEquals(RecommendationReason.CONTINUE_IN_PROGRESS, contRec.reason)

        // 3. Indicator match when no in-progress
        val indRec = AcademyRecommendationEngine.recommendNext(
            recentIndicatorCodes = listOf("BRAND_IMPERSONATION"),
        )
        assertEquals("internet_site", indRec.lesson.id)
        assertEquals(RecommendationReason.MATCHES_RECENT_INDICATOR, indRec.reason)

        // 4. Channel fallback when indicator-matched lesson is already completed
        val chanRec = AcademyRecommendationEngine.recommendNext(
            completedIds = setOf("banka_iban"),
            recentIndicatorCodes = listOf("IBAN_PAYMENT"),
            lastSource = ProtectionSource.SMS,
        )
        assertEquals("sms_kargo", chanRec.lesson.id)
        assertEquals(RecommendationReason.MATCHES_RECENT_CHANNEL, chanRec.reason)

        // 5. All 7/7 completed -> optional review
        val allIds = AcademyRecommendationEngine.KNOWN_LESSONS.map { it.id }.toSet()
        val doneRec = AcademyRecommendationEngine.recommendNext(completedIds = allIds)
        assertTrue(doneRec.isOptionalReview)
        assertEquals(RecommendationReason.OPTIONAL_REVIEW, doneRec.reason)

        // 6. Category progress & unknown category/lesson handling
        assertFalse(AcademyRecommendationEngine.isKnownCategory("FAKE_CAT"))
        assertFalse(AcademyRecommendationEngine.isKnownLesson("fake_lesson"))
        assertNull(AcademyRecommendationEngine.categoryProgressFor("FAKE_CAT", emptySet(), emptySet()))

        val telProg = AcademyRecommendationEngine.categoryProgressFor(
            categoryId = "TELEFON",
            completedIds = setOf("telefon_polis_savci", "fake_lesson"),
            inProgressIds = setOf("telefon_polis_savci", "telefon_banka"),
        )
        assertNotNull(telProg)
        assertEquals(1, telProg!!.completedCount)
        assertEquals(1, telProg.inProgressCount)
        assertEquals(2, telProg.totalCount)
    }

    // --- 4. Privacy & Purity Source Guards ---

    @Test
    fun safetyPackageIsPureKotlinWithNoAndroidOrProtectedImports() {
        val dir = File("src/main/java/com/uyanik/app/safety")
        val files = dir.listFiles().orEmpty().filter { it.extension == "kt" }
        assertEquals(3, files.size)
        val forbidden = listOf(
            "import android.",
            "import androidx.",
            "com.uyanik.app.notify",
            "com.uyanik.app.call",
            "com.uyanik.app.speech",
            "com.uyanik.app.ui",
            "ClassifierRuntime",
            "ModelSlot",
            "SignalClassifier",
            "SharedPreferences",
            "SQLite",
            "Room",
            "HttpURLConnection",
            "OkHttpClient",
            "ACTION_VIEW",
            "WebView",
            "rawSms",
            "rawUrl",
            "phoneNumber",
            "contactName",
            "prefillUrl",
            "transcript",
        )
        for (f in files) {
            val code = f.readLines()
                .filterNot { it.trimStart().startsWith("*") || it.trimStart().startsWith("//") }
                .joinToString("\n")
            for (tok in forbidden) {
                assertFalse("Forbidden token '$tok' found in ${f.name}", code.contains(tok))
            }
        }
    }
}
