/*
 * Copyright 2026 Uyanık Contributors
 *
 * Pure, deterministic, stateless mapper bridging the three independent protection engines
 * (Call / clf4 Alert, SMS / SmsAnalyzer, URL / UrlAnalyzer) into [UnifiedProtectionResult].
 *
 * Never averages or blends numerical scores across engines.
 * Never opens URLs, never persists data, never calls android.util.Log.
 */
package com.uyanik.app.protection

import com.uyanik.app.ml.Alert
import com.uyanik.app.ml.Decision
import com.uyanik.app.sms.ExtractedUrl
import com.uyanik.app.sms.SmsAnalysisResult
import com.uyanik.app.sms.SmsRiskLevel
import com.uyanik.app.ui.prototype.PrototypeSecurityState
import com.uyanik.app.url.UrlAnalysisResult
import com.uyanik.app.url.UrlAnalyzer
import com.uyanik.app.url.UrlRiskLevel

object UnifiedProtectionMapper {
    const val MAX_RECENT_EVENTS: Int = 10

    private const val CALL_LIMITATIONS_TR =
        "Çağrı analizi yalnızca kullanıcının aktardığı konuşma özetine dayanır; canlı telefon görüşmesi sesi dinlenmez. " +
            "Belirti görülmemesi aramanın kesinlikle güvenilir olduğu anlamına gelmez."

    private val SMS_TECHNICAL_CODES = setOf("URL_INDICATOR", "FOREIGN_SENDER", "PREMIUM_SENDER")
    private val SMS_UNVERIFIED_CODES = setOf("EMPTY_INPUT", "TOO_SHORT", "NO_KNOWN_INDICATOR")

    private val URL_TECHNICAL_CODES = setOf(
        "DANGEROUS_SCHEME", "IP_HOST", "PUNYCODE_IDN", "HOMOGRAPH_SCRIPT", "AT_USERINFO",
        "NON_STANDARD_PORT", "TRAILING_DOT", "CONTROL_CHARS", "DOUBLE_ENCODING",
        "MALFORMED_ENCODING", "EXCESSIVE_LENGTH", "SUSPICIOUS_EXTENSION",
    )
    private val URL_UNVERIFIED_CODES = setOf("MALFORMED_URL", "NO_KNOWN_INDICATOR")

    /**
     * Maps a Call-protection [Alert] (from [Decision.decide]) to [UnifiedProtectionResult].
     * A null alert maps strictly to [UnifiedRiskCategory.UNKNOWN].
     */
    fun fromCallAlert(
        alert: Alert?,
        signals: Set<String> = emptySet(),
        provenance: ProtectionProvenance = ProtectionProvenance.VOICE_SESSION,
        timestampMs: Long = System.currentTimeMillis(),
    ): UnifiedProtectionResult {
        val category = when (alert) {
            Alert.GREEN -> UnifiedRiskCategory.SAFE
            Alert.YELLOW -> UnifiedRiskCategory.SUSPICIOUS
            Alert.RED -> UnifiedRiskCategory.HIGH_RISK
            null -> UnifiedRiskCategory.UNKNOWN
        }
        val indicators = if (signals.isNotEmpty()) {
            signals.map { sig ->
                UnifiedIndicator(
                    code = sig,
                    title = sig.replace('_', ' ').replaceFirstChar { it.uppercaseChar() },
                    detail = Decision.DESCRIPTIONS[sig] ?: "Görüşmede dikkat çeken ifade tespit edildi.",
                    kind = IndicatorKind.HEURISTIC,
                )
            }
        } else {
            listOf(
                UnifiedIndicator(
                    code = if (alert == null) "CALL_UNCLASSIFIED" else "CALL_NO_SIGNAL",
                    title = if (alert == null) "Görüşme değerlendirilemedi" else "Bilinen risk sinyali görülmedi",
                    detail = if (alert == null) "Sesli özet alınamadı veya yetersiz." else "Bilinen dolandırıcılık sinyali saptanmadı.",
                    kind = IndicatorKind.UNVERIFIED,
                )
            )
        }
        val explanation = when (category) {
            UnifiedRiskCategory.SAFE -> "Çağrı özetinde bilinen dolandırıcılık sinyali saptanmadı."
            UnifiedRiskCategory.SUSPICIOUS -> "Çağrı özetinde dikkat gerektiren işaretler bulundu."
            UnifiedRiskCategory.HIGH_RISK -> "Çağrı özetinde yüksek riskli dolandırıcılık belirtileri bulundu."
            UnifiedRiskCategory.UNKNOWN -> "Çağrı değerlendirilemedi."
        }
        val actions = when (category) {
            UnifiedRiskCategory.HIGH_RISK -> listOf("Görüşmeyi sonlandırın; para, altın veya şifre paylaşmayın.", "Ailem sekmesinden bir yakınınızı arayın.")
            UnifiedRiskCategory.SUSPICIOUS -> listOf("Kurumu resmi numarasından kendiniz arayarak doğrulayın.")
            UnifiedRiskCategory.SAFE -> listOf("Yine de tanımadığınız kişilere şifre veya onay kodu vermeyin.")
            UnifiedRiskCategory.UNKNOWN -> listOf("Şüphe duyuyorsanız sessiz bir ortamda tekrar deneyin.")
        }
        return UnifiedProtectionResult(
            source = ProtectionSource.CALL,
            provenance = provenance,
            inputReference = "Sesli çağrı incelemesi",
            category = category,
            explanation = explanation,
            indicators = indicators,
            limitations = CALL_LIMITATIONS_TR,
            recommendedActions = actions,
            timestampMs = timestampMs,
            engineScoreLabel = when (alert) {
                Alert.RED -> "Çağrı motoru: Kırmızı"
                Alert.YELLOW -> "Çağrı motoru: Sarı"
                Alert.GREEN -> "Çağrı motoru: Yeşil"
                null -> "Çağrı motoru: Belirsiz"
            },
        )
    }

    /**
     * Maps an [SmsAnalysisResult] into [UnifiedProtectionResult] without exposing raw SMS body text.
     */
    fun fromSms(
        result: SmsAnalysisResult,
        provenance: ProtectionProvenance = ProtectionProvenance.MANUAL_INPUT,
        timestampMs: Long = System.currentTimeMillis(),
    ): UnifiedProtectionResult {
        val category = when (result.risk) {
            SmsRiskLevel.SAFE -> UnifiedRiskCategory.SAFE
            SmsRiskLevel.SUSPICIOUS -> UnifiedRiskCategory.SUSPICIOUS
            SmsRiskLevel.HIGH_RISK -> UnifiedRiskCategory.HIGH_RISK
            SmsRiskLevel.UNKNOWN -> UnifiedRiskCategory.UNKNOWN
        }
        val indicators = result.reasons.map { r ->
            val kind = when (r.code) {
                in SMS_TECHNICAL_CODES -> IndicatorKind.TECHNICAL
                in SMS_UNVERIFIED_CODES -> IndicatorKind.UNVERIFIED
                else -> IndicatorKind.HEURISTIC
            }
            UnifiedIndicator(code = r.code, title = r.title, detail = r.detail, kind = kind)
        }
        return UnifiedProtectionResult(
            source = ProtectionSource.SMS,
            provenance = provenance,
            inputReference = "SMS incelemesi (${result.extractedUrls.size} bağlantı)",
            category = category,
            explanation = result.risk.summaryTr,
            indicators = indicators,
            limitations = result.limitations,
            recommendedActions = result.recommendedActions,
            timestampMs = timestampMs,
            engineScoreLabel = "Mesaj motoru: ${result.confidenceLabel}",
        )
    }

    /**
     * Maps a [UrlAnalysisResult] into [UnifiedProtectionResult], using normalized host only
     * as [inputReference] (omitting sensitive query parameters/tokens).
     */
    fun fromUrl(
        result: UrlAnalysisResult,
        provenance: ProtectionProvenance = ProtectionProvenance.MANUAL_INPUT,
        originNote: String? = null,
        timestampMs: Long = System.currentTimeMillis(),
    ): UnifiedProtectionResult {
        val category = when (result.risk) {
            UrlRiskLevel.SAFE -> UnifiedRiskCategory.SAFE
            UrlRiskLevel.SUSPICIOUS -> UnifiedRiskCategory.SUSPICIOUS
            UrlRiskLevel.HIGH_RISK -> UnifiedRiskCategory.HIGH_RISK
            UrlRiskLevel.UNKNOWN -> UnifiedRiskCategory.UNKNOWN
        }
        val indicators = result.indicators.map { ind ->
            val kind = when (ind.code) {
                in URL_TECHNICAL_CODES -> IndicatorKind.TECHNICAL
                in URL_UNVERIFIED_CODES -> IndicatorKind.UNVERIFIED
                else -> IndicatorKind.HEURISTIC
            }
            UnifiedIndicator(code = ind.code, title = ind.title, detail = ind.detail, kind = kind)
        }
        val ref = result.normalizedHost.ifEmpty { "Çözümlenemeyen adres" }
        return UnifiedProtectionResult(
            source = ProtectionSource.URL,
            provenance = provenance,
            inputReference = ref,
            category = category,
            explanation = result.risk.summaryTr,
            indicators = indicators,
            limitations = result.confidenceLimitations,
            recommendedActions = result.recommendedActions,
            timestampMs = timestampMs,
            engineScoreLabel = "Bağlantı motoru: ${result.riskBandLabel}",
            sourceOriginNote = originNote,
        )
    }

    /**
     * Cross-engine SMS -> URL inspection preserving provenance and source origin.
     * Invokes [UrlAnalyzer.analyzeExtracted] without mutating or coupling [com.uyanik.app.sms.SmsAnalyzer].
     */
    fun inspectSmsExtractedUrl(
        extracted: ExtractedUrl,
        smsProvenance: ProtectionProvenance = ProtectionProvenance.MANUAL_INPUT,
        timestampMs: Long = System.currentTimeMillis(),
    ): UnifiedProtectionResult {
        val urlResult = UrlAnalyzer.analyzeExtracted(extracted)
        val originNote = "SMS içinden çıkarılan bağlantı (${smsProvenance.labelTr})"
        return fromUrl(
            result = urlResult,
            provenance = ProtectionProvenance.SMS_EXTRACTED_URL,
            originNote = originNote,
            timestampMs = timestampMs,
        )
    }

    /**
     * Builds a strictly non-PII transient event for the Protect home screen recent list.
     */
    fun toRecentEvent(result: UnifiedProtectionResult, id: Long): RecentProtectionEvent {
        val title = when (result.source) {
            ProtectionSource.CALL -> "Çağrı incelendi"
            ProtectionSource.SMS -> "Mesaj incelendi"
            ProtectionSource.URL -> "Bağlantı incelendi: ${result.inputReference}"
        }
        return RecentProtectionEvent(
            id = id,
            source = result.source,
            provenance = result.provenance,
            category = result.category,
            titleTr = title,
            subtitleTr = "${result.category.titleTr} · ${result.provenance.labelTr}",
            timestampMs = result.timestampMs,
        )
    }

    /**
     * Prepends a new event and trims to [MAX_RECENT_EVENTS].
     */
    fun appendRecentEvent(
        current: List<RecentProtectionEvent>,
        event: RecentProtectionEvent,
    ): List<RecentProtectionEvent> = (listOf(event) + current).take(MAX_RECENT_EVENTS)

    /**
     * Deterministic highest-severity aggregation across session events — NO score averaging.
     * Empty session or all-UNKNOWN stays [PrototypeSecurityState.NOT_ANALYZED].
     */
    fun aggregateStatus(events: List<RecentProtectionEvent>): PrototypeSecurityState {
        if (events.isEmpty()) return PrototypeSecurityState.NOT_ANALYZED
        if (events.any { it.category == UnifiedRiskCategory.HIGH_RISK }) return PrototypeSecurityState.HIGH_RISK
        if (events.any { it.category == UnifiedRiskCategory.SUSPICIOUS }) return PrototypeSecurityState.WARNING
        if (events.any { it.category == UnifiedRiskCategory.SAFE }) return PrototypeSecurityState.NO_KNOWN_THREAT
        return PrototypeSecurityState.NOT_ANALYZED
    }
}
