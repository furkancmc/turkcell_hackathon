/*
 * Copyright 2026 Uyanık Contributors
 *
 * Independent offline URL Protection domain models (Phase 3.2.2).
 * Strictly isolated from clf4, ModelSlot, and call classification.
 * Zero persistence, zero network access, zero logging.
 */
package com.uyanik.app.url

/**
 * Explicit four-state URL risk classification.
 * UNKNOWN must never be represented as verified SAFE.
 * SAFE is always presented as "Bilinen Bir Tehdit Bulunamadı" — never absolute safety.
 */
enum class UrlRiskLevel(
    val titleTr: String,
    val badgeTr: String,
    val bandLabelTr: String,
    val summaryTr: String,
    val accessibleStateTr: String,
) {
    SAFE(
        titleTr = "Bilinen Bir Tehdit Bulunamadı",
        badgeTr = "BİLİNEN TEHDİT YOK",
        bandLabelTr = "Düşük belirti",
        summaryTr = "Bu bağlantıda bilinen oltalama veya gizleme belirtisi görülmedi. Yine de tanımadığınız adreslere şifre veya kart bilgisi girmeyin.",
        accessibleStateTr = "Bilinen bir tehdit bulunamadı",
    ),
    SUSPICIOUS(
        titleTr = "Dikkat Gerektiren İşaretler",
        badgeTr = "DİKKAT",
        bandLabelTr = "Orta belirti",
        summaryTr = "Bağlantıda dikkat edilmesi gereken işaretler var. Açmadan önce adresin gerçekten güvendiğiniz kuruma ait olduğunu doğrulayın.",
        accessibleStateTr = "Dikkat gerektiren işaretler tespit edildi",
    ),
    HIGH_RISK(
        titleTr = "Yüksek Riskli Bağlantı",
        badgeTr = "YÜKSEK RİSK",
        bandLabelTr = "Yüksek belirti",
        summaryTr = "Bağlantıda birden fazla güçlü dolandırıcılık veya gizleme belirtisi bulundu. Bu bağlantıyı açmayın ve bilgi paylaşmayın.",
        accessibleStateTr = "Yüksek riskli bağlantı tespit edildi",
    ),
    UNKNOWN(
        titleTr = "Değerlendirilemedi",
        badgeTr = "DEĞERLENDİRİLEMEDİ",
        bandLabelTr = "İncelenemedi",
        summaryTr = "Girilen metin boş veya geçerli bir internet adresi olarak çözümlenemedi. Eksiksiz bağlantıyı yapıştırıp tekrar deneyin.",
        accessibleStateTr = "Bağlantı değerlendirilemedi",
    ),
}

data class UrlIndicator(
    val code: String,
    val title: String,
    val detail: String,
    val weight: Int,
)

data class NormalizedUrl(
    val originalInput: String,
    val cleanedInput: String,
    val scheme: String,
    val hasExplicitScheme: Boolean,
    val hasUserInfo: Boolean,
    val rawHost: String,
    val normalizedHost: String,
    val unicodeHost: String,
    val hasTrailingDot: Boolean,
    val port: Int?,
    val path: String,
    val decodedPathAndQuery: String,
    val hasEncodedChars: Boolean,
    val hasDoubleEncoding: Boolean,
    val hasMalformedEncoding: Boolean,
    val hasControlChars: Boolean,
    val wasTruncated: Boolean,
    val isMalformed: Boolean,
    val malformedReason: String? = null,
)

data class UrlAnalysisResult(
    val originalUrl: String,
    val normalizedHost: String,
    val unicodeHost: String,
    val scheme: String,
    val isHttps: Boolean,
    val risk: UrlRiskLevel,
    val score: Int,
    val riskBandLabel: String,
    val indicators: List<UrlIndicator>,
    val explanations: List<String>,
    val confidenceLimitations: String,
    val recommendedActions: List<String>,
    val wasTruncated: Boolean = false,
    val isMalformed: Boolean = false,
)
