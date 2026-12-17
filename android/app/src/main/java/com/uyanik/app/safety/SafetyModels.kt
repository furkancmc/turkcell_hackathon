/*
 * Copyright 2026 Uyanık Contributors
 *
 * Phase 3.4.1 (M3.4.1) — Safety Intelligence Core domain contracts.
 *
 * Strict privacy & purity invariants:
 * - Pure Kotlin ONLY: zero android.*, androidx.*, Compose, network, logging, or persistence imports.
 * - Zero raw SMS text, zero raw URLs, zero phone numbers, zero contact names, zero call transcripts.
 * - All cross-domain payloads are immutable and filtered through explicit static allowlists.
 */
package com.uyanik.app.safety

import com.uyanik.app.ml.Alert
import com.uyanik.app.ml.Decision
import com.uyanik.app.protection.ProtectionProvenance
import com.uyanik.app.protection.ProtectionSource
import com.uyanik.app.protection.UnifiedProtectionResult
import com.uyanik.app.protection.UnifiedRiskCategory
import java.util.Locale

/**
 * Closed set of application domains from which a [SafetyGuidanceCard] can originate.
 */
enum class GuidanceOrigin(val labelTr: String) {
    CALL_PROTECTION("Çağrı Koruması"),
    SMS_PROTECTION("Mesaj Kontrolü"),
    URL_PROTECTION("Bağlantı Kontrolü"),
    ACADEMY("Uyanık Akademi"),
    GENERAL_ASSISTANCE("Genel Yardım"),
}

/**
 * Epistemic classification so users can always distinguish model output,
 * deterministic rule output, general educational guidance, and unverified states.
 */
enum class GuidanceKind(val labelTr: String) {
    MODEL_CLASSIFIER("Model sınıflandırması (clf4)"),
    DETERMINISTIC_RULE("Deterministik kural sonucu"),
    EDUCATIONAL_GUIDE("Genel eğitim rehberi"),
    UNVERIFIED("Değerlendirilemedi"),
}

/**
 * Explicit static allowlist of non-PII indicator and signal codes permitted inside
 * [SafetyContextSnapshot] and [RedactedProtectionSummary].
 */
object SafetyCodeAllowlist {
    const val MAX_CODES: Int = 16
    const val MAX_HOST_LENGTH: Int = 253

    val ALLOWED_CODES: Set<String> = buildSet {
        // Call classifier (clf4 / Decision.SIGNALS)
        addAll(Decision.SIGNALS)
        add("CALL_UNCLASSIFIED")
        add("CALL_NO_SIGNAL")

        // SMS Protection (com.uyanik.app.sms)
        addAll(
            listOf(
                "URL_INDICATOR", "FOREIGN_SENDER", "PREMIUM_SENDER", "SENDER_BRAND_MISMATCH",
                "CARGO_FEE", "HGS_LEGAL", "EDEVLET_AID", "BANK_BLOCK", "PRIZE_SCAM",
                "CREDENTIAL_ASK", "URGENCY", "IBAN_PAYMENT", "BENIGN_OTP",
                "EMPTY_INPUT", "TOO_SHORT", "NO_KNOWN_INDICATOR",
            )
        )

        // URL Protection (com.uyanik.app.url)
        addAll(
            listOf(
                "DANGEROUS_SCHEME", "MALFORMED_URL", "IP_HOST", "URL_SHORTENER",
                "PUNYCODE_IDN", "HOMOGRAPH_SCRIPT", "SUSPICIOUS_SUBDOMAIN", "BRAND_IMPERSONATION",
                "EXCESSIVE_SUBDOMAINS", "RISKY_TLD", "AT_USERINFO", "NON_STANDARD_PORT",
                "TRAILING_DOT", "CONTROL_CHARS", "DOUBLE_ENCODING", "MALFORMED_ENCODING",
                "EXCESSIVE_LENGTH", "CREDENTIAL_LURE", "BANKING_PAYMENT_LURE",
                "SUSPICIOUS_EXTENSION", "MISLEADING_PATH",
            )
        )
    }

    /**
     * Filters arbitrary indicator/signal codes down to the static allowlist, sorted and capped.
     */
    fun filterCodes(rawCodes: Iterable<String>): Set<String> =
        rawCodes.asSequence()
            .filter { it in ALLOWED_CODES }
            .distinct()
            .sorted()
            .take(MAX_CODES)
            .toSet()

    /**
     * Validates that [rawHost] is strictly a lowercase hostname with no scheme, path,
     * query, fragment, userinfo, port, whitespace, or control characters.
     */
    fun sanitizeHostOnly(rawHost: String?): String? {
        if (rawHost.isNullOrBlank()) return null
        val trimmed = rawHost.trim().trimEnd('.').lowercase(Locale.ROOT)
        if (trimmed.isEmpty() || trimmed.length > MAX_HOST_LENGTH) return null
        if (trimmed.contains("..") || trimmed.startsWith('.') || trimmed.startsWith('-')) return null
        for (c in trimmed) {
            if (c.isWhitespace() || c == '/' || c == '\\' || c == '?' || c == '#' || c == '@' || c == ':') {
                return null
            }
            if (Character.isISOControl(c)) return null
        }
        return if (trimmed.contains('.')) trimmed else null
    }
}

/**
 * Minimal, immutable, transient, strictly non-PII cross-domain safety context snapshot.
 * Must NEVER be persisted to disk, logged, or stored in `rememberSaveable`.
 */
@ConsistentCopyVisibility
data class SafetyContextSnapshot private constructor(
    val highestCategory: UnifiedRiskCategory?,
    val eventCount: Int,
    val lastSource: ProtectionSource?,
    val lastProvenance: ProtectionProvenance?,
    val lastIndicatorCodes: Set<String>,
) {
    companion object {
        val EMPTY = SafetyContextSnapshot(
            highestCategory = null,
            eventCount = 0,
            lastSource = null,
            lastProvenance = null,
            lastIndicatorCodes = emptySet(),
        )

        /**
         * Creates a sanitized snapshot, filtering [lastIndicatorCodes] through [SafetyCodeAllowlist]
         * and clamping [eventCount] to non-negative values.
         */
        fun of(
            highestCategory: UnifiedRiskCategory?,
            eventCount: Int,
            lastSource: ProtectionSource? = null,
            lastProvenance: ProtectionProvenance? = null,
            lastIndicatorCodes: Iterable<String> = emptySet(),
        ): SafetyContextSnapshot = SafetyContextSnapshot(
            highestCategory = highestCategory,
            eventCount = eventCount.coerceAtLeast(0),
            lastSource = lastSource,
            lastProvenance = lastProvenance,
            lastIndicatorCodes = SafetyCodeAllowlist.filterCodes(lastIndicatorCodes),
        )
    }
}

/**
 * Strictly redacted protection summary safe for cross-domain handoff to Assistant.
 * Carries zero raw SMS body, zero full URL, zero query tokens, and zero phone numbers.
 */
@ConsistentCopyVisibility
data class RedactedProtectionSummary private constructor(
    val source: ProtectionSource,
    val category: UnifiedRiskCategory,
    val provenance: ProtectionProvenance,
    val indicatorCodes: List<String>,
    val kind: GuidanceKind,
    val safeHostOnly: String?,
) {
    companion object {
        fun from(unified: UnifiedProtectionResult): RedactedProtectionSummary {
            val codes = SafetyCodeAllowlist.filterCodes(unified.indicators.map { it.code }).toList()
            val kind = when {
                unified.category == UnifiedRiskCategory.UNKNOWN -> GuidanceKind.UNVERIFIED
                unified.source == ProtectionSource.CALL -> GuidanceKind.MODEL_CLASSIFIER
                else -> GuidanceKind.DETERMINISTIC_RULE
            }
            val host = if (unified.source == ProtectionSource.URL) {
                SafetyCodeAllowlist.sanitizeHostOnly(unified.inputReference)
            } else {
                null
            }
            return RedactedProtectionSummary(
                source = unified.source,
                category = unified.category,
                provenance = unified.provenance,
                indicatorCodes = codes,
                kind = kind,
                safeHostOnly = host,
            )
        }
    }
}

/**
 * Sanitizes redacted `ActivityResult` extras returned by `QuestionActivity`.
 * Any unknown alert string becomes `null` (UNKNOWN); any unknown signal code is dropped.
 */
data class RedactedCallResult(
    val alert: Alert?,
    val signals: Set<String>,
)

object CallResultSanitizer {
    fun sanitize(alertName: String?, rawSignals: Iterable<String>?): RedactedCallResult {
        val alert = when (alertName?.trim()?.uppercase(Locale.ROOT)) {
            "GREEN" -> Alert.GREEN
            "YELLOW" -> Alert.YELLOW
            "RED" -> Alert.RED
            else -> null
        }
        val signals = rawSignals
            ?.asSequence()
            ?.filter { it in Decision.SIGNALS }
            ?.toSortedSet()
            ?.toSet()
            ?: emptySet()
        return RedactedCallResult(alert = alert, signals = signals)
    }
}

/**
 * Closed, typed cross-domain handoff actions.
 * Strictly forbids raw SMS body, raw URLs, phone numbers, or contact names.
 */
sealed interface SafetyHandoffAction {
    data object OpenSmsCheck : SafetyHandoffAction
    data object OpenUrlCheck : SafetyHandoffAction
    data class OpenAcademyLesson(val lessonId: String) : SafetyHandoffAction
    data class OpenAssistantWithContext(val summary: RedactedProtectionSummary) : SafetyHandoffAction
    data class OpenFamilyHelp(
        val category: UnifiedRiskCategory,
        val source: ProtectionSource,
    ) : SafetyHandoffAction
}

/**
 * Immutable, user-understandable guidance card rendered in calm Turkish.
 */
data class SafetyGuidanceCard(
    val id: String,
    val titleTr: String,
    val explanationTr: String,
    val origin: GuidanceOrigin,
    val kind: GuidanceKind,
    val stepsTr: List<String>,
    val provenance: ProtectionProvenance? = null,
    val recommendedLessonId: String? = null,
    val handoffAction: SafetyHandoffAction? = null,
)
