/*
 * Copyright 2026 Uyanık Contributors
 *
 * Phase 3.2.3 Unified Protection result contract and navigation models.
 * Orchestration & presentation layer only — does NOT merge classification algorithms
 * or average incompatible numerical scores across Call, SMS, and URL engines.
 *
 * Privacy invariants:
 * - Zero persistence (transient in-memory session state only).
 * - Zero android.util.Log calls.
 * - Never stores raw SMS body text or full URL query parameters in recent events.
 */
package com.uyanik.app.protection

enum class ProtectionSource(
    val labelTr: String,
    val shortTr: String,
) {
    CALL("Çağrı Koruması", "Çağrı"),
    SMS("Mesaj Kontrolü", "Mesaj"),
    URL("Bağlantı Kontrolü", "Bağlantı"),
}

enum class ProtectionProvenance(val labelTr: String) {
    VOICE_SESSION("Sesli görüşme incelemesi"),
    MANUAL_INPUT("Elle yazılan metin"),
    CLIPBOARD_PASTE("Panodan yapıştırıldı"),
    EXTERNAL_SHARE("Başka bir uygulamadan paylaşıldı"),
    SMS_EXTRACTED_URL("İncelenen SMS içinden aktarıldı"),
}

/**
 * Shared four-state presentation category across Call, SMS, and URL protection.
 * UNKNOWN must never silently become SAFE.
 * SAFE never implies guaranteed security.
 */
enum class UnifiedRiskCategory(
    val titleTr: String,
    val badgeTr: String,
    val accessibleStateTr: String,
) {
    SAFE(
        titleTr = "Bilinen Bir Tehdit Bulunamadı",
        badgeTr = "BİLİNEN TEHDİT YOK",
        accessibleStateTr = "Bilinen bir tehdit bulunamadı",
    ),
    SUSPICIOUS(
        titleTr = "Dikkat Gerektiren İşaretler",
        badgeTr = "DİKKAT",
        accessibleStateTr = "Dikkat gerektiren işaretler tespit edildi",
    ),
    HIGH_RISK(
        titleTr = "Yüksek Risk Tespit Edildi",
        badgeTr = "YÜKSEK RİSK",
        accessibleStateTr = "Yüksek risk tespit edildi",
    ),
    UNKNOWN(
        titleTr = "Değerlendirilemedi",
        badgeTr = "DEĞERLENDİRİLEMEDİ",
        accessibleStateTr = "Değerlendirilemedi",
    ),
}

/**
 * Allows the user to distinguish confirmed technical indicators from heuristic warnings
 * and unverified / unknown outcomes.
 */
enum class IndicatorKind(val labelTr: String) {
    TECHNICAL("Teknik belirti"),
    HEURISTIC("Sezgisel uyarı"),
    UNVERIFIED("Doğrulanamadı"),
}

data class UnifiedIndicator(
    val code: String,
    val title: String,
    val detail: String,
    val kind: IndicatorKind,
)

/**
 * Shared, engine-agnostic presentation contract.
 * Intentionally carries NO universal averaged numerical score — only each engine's
 * native coarse label ([engineScoreLabel]) and preserved [indicators].
 */
data class UnifiedProtectionResult(
    val source: ProtectionSource,
    val provenance: ProtectionProvenance,
    val inputReference: String,
    val category: UnifiedRiskCategory,
    val explanation: String,
    val indicators: List<UnifiedIndicator>,
    val limitations: String,
    val recommendedActions: List<String>,
    val timestampMs: Long,
    val engineScoreLabel: String,
    val sourceOriginNote: String? = null,
)

/**
 * Transient, in-memory-only recent activity summary for the Protect home screen.
 * Contains strictly non-PII labels (no raw SMS text, no phone numbers, no full URL queries).
 */
data class RecentProtectionEvent(
    val id: Long,
    val source: ProtectionSource,
    val provenance: ProtectionProvenance,
    val category: UnifiedRiskCategory,
    val titleTr: String,
    val subtitleTr: String,
    val timestampMs: Long,
)

/**
 * Testable, deterministic navigation state for the Protect tab.
 */
sealed interface ProtectionRoute {
    data object Home : ProtectionRoute
    data object Sms : ProtectionRoute
    data class Url(
        val prefillUrl: String? = null,
        val prefillNonce: Int = 0,
        val provenance: ProtectionProvenance = ProtectionProvenance.MANUAL_INPUT,
        val originNote: String? = null,
    ) : ProtectionRoute
}
