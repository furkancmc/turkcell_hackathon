/*
 * Copyright 2026 Uyanık Contributors
 *
 * Independent offline SMS Protection domain models (Phase 3.2.1).
 * Strictly isolated from the clf4 phone-call ONNX classifier.
 * Zero persistence, zero network access, zero logging of raw SMS content.
 */
package com.uyanik.app.sms

/**
 * Transient, in-memory SMS input provided explicitly by the user (typing, explicit paste tap,
 * or Android Sharesheet ACTION_SEND pre-fill). Never persisted to disk or logged.
 */
data class SmsInput(
    val sender: String = "",
    val body: String = "",
    val fromExternalShare: Boolean = false,
)

/**
 * Four-state explainable risk classification.
 * UNKNOWN must never silently degrade to SAFE.
 * SAFE is always presented as "Bilinen Bir Tehdit Bulunamadı" — never absolute safety.
 */
enum class SmsRiskLevel(
    val titleTr: String,
    val badgeTr: String,
    val summaryTr: String,
    val accessibleStateTr: String,
) {
    SAFE(
        titleTr = "Bilinen Bir Tehdit Bulunamadı",
        badgeTr = "BİLİNEN TEHDİT YOK",
        summaryTr = "Bu mesajda bilinen dolandırıcılık belirtisi veya şüpheli bağlantı görülmedi. Yine de tanımadığınız kişilere şifre veya para göndermeyin.",
        accessibleStateTr = "Bilinen bir tehdit bulunamadı",
    ),
    SUSPICIOUS(
        titleTr = "Dikkat Gerektiren İşaretler",
        badgeTr = "DİKKAT",
        summaryTr = "Mesajda dolandırıcılık girişimlerinde sık görülen bazı işaretler var. Bağlantılara tıklamadan önce resmi kanallardan doğrulayın.",
        accessibleStateTr = "Dikkat gerektiren işaretler tespit edildi",
    ),
    HIGH_RISK(
        titleTr = "Yüksek Riskli Mesaj",
        badgeTr = "YÜKSEK RİSK",
        summaryTr = "Mesajda birden fazla güçlü dolandırıcılık belirtisi bulundu. Bağlantılara tıklamayın, kod veya kart bilgisi paylaşmayın.",
        accessibleStateTr = "Yüksek riskli mesaj tespit edildi",
    ),
    UNKNOWN(
        titleTr = "Değerlendirilemedi",
        badgeTr = "DEĞERLENDİRİLEMEDİ",
        summaryTr = "Mesaj güvenli veya riskli demek için çok kısa ya da boş. Lütfen mesajın tamamını yapıştırıp tekrar inceleyin.",
        accessibleStateTr = "Mesaj değerlendirilemedi",
    ),
}

data class SmsReason(
    val code: String,
    val title: String,
    val detail: String,
    val weight: Int,
)

data class ExtractedUrl(
    val raw: String,
    val host: String,
    val isHttps: Boolean,
    val flags: List<String>,
    val riskScore: Int,
)

data class SmsAnalysisResult(
    val risk: SmsRiskLevel,
    val score: Int,
    val confidenceLabel: String,
    val reasons: List<SmsReason>,
    val extractedUrls: List<ExtractedUrl>,
    val recommendedActions: List<String>,
    val limitations: String,
    val wasTruncated: Boolean = false,
)
