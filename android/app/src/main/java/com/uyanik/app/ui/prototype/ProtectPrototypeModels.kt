package com.uyanik.app.ui.prototype

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Phase 3.1 Modern Personal Security UI models.
 * Prototype visual states remain decoupled from production call-screening persistence.
 */
enum class PrototypeTab(
    val label: String,
    val contentDesc: String,
) {
    KORUMA("Koruma", "Koruma ana ekranı"),
    ASISTAN("Asistan", "Uyanık Asistan ekranı"),
    AILE("Aile", "Aile ekranı"),
    AKADEMI("Akademi", "Akademi ekranı");

    fun icon(): ImageVector = when (this) {
        KORUMA -> UyanikIcons.Shield
        ASISTAN -> UyanikIcons.Mic
        AILE -> UyanikIcons.Family
        AKADEMI -> UyanikIcons.Academy
    }
}

/**
 * Reusable 4-state security status visual model.
 * Never makes absolute safety claims (never says "Tamamen Güvendesiniz").
 */
enum class PrototypeSecurityState(
    val title: String,
    val supportingText: String,
    val statusBadgeText: String,
    val accessibleStateDesc: String,
) {
    NOT_ANALYZED(
        title = "Henüz İncelenmedi",
        supportingText = "Henüz incelenmiş bir görüşme, mesaj veya bağlantı bulunmuyor.",
        statusBadgeText = "DURUM BEKLENİYOR",
        accessibleStateDesc = "Henüz incelenmiş bir işlem yok",
    ),
    NO_KNOWN_THREAT(
        title = "Bilinen Bir Tehdit Bulunamadı",
        supportingText = "Şu anda incelenmiş bir işlemde bilinen bir tehdit tespit edilmedi.",
        statusBadgeText = "ÇEVRİMDIŞI KORUMA HAZIR",
        accessibleStateDesc = "Bilinen bir tehdit bulunamadı",
    ),
    WARNING(
        title = "Dikkatli Olun",
        supportingText = "İncelenen bir işlemde şüpheli işaretler görüldü. Emin olmadan bilgi paylaşmayın.",
        statusBadgeText = "DİKKAT GEREKİR",
        accessibleStateDesc = "Dikkat gerektiren şüpheli işaretler var",
    ),
    HIGH_RISK(
        title = "Yüksek Risk Tespit Edildi",
        supportingText = "Dolandırıcılık belirtileri görüldü. Para, altın veya şifre paylaşmayın.",
        statusBadgeText = "YÜKSEK RİSK",
        accessibleStateDesc = "Yüksek riskli dolandırıcılık uyarısı",
    );

    fun icon(): ImageVector = when (this) {
        NOT_ANALYZED -> UyanikIcons.Info
        NO_KNOWN_THREAT -> UyanikIcons.ShieldCheck
        WARNING -> UyanikIcons.Warning
        HIGH_RISK -> UyanikIcons.Warning
    }
}

data class MockActivityEntry(
    val title: String,
    val subtitle: String,
    val timeLabel: String,
    val kind: ActivityKind,
)

enum class ActivityKind { CALL, MESSAGE, STATUS }

val DEFAULT_MOCK_ACTIVITIES = listOf(
    MockActivityEntry(
        title = "Telefon görüşmesi incelendi.",
        subtitle = "Bilinen bir tehdit görülmedi",
        timeLabel = "Bugün",
        kind = ActivityKind.CALL,
    ),
    MockActivityEntry(
        title = "Bir mesaj kontrol edildi.",
        subtitle = "Şüpheli bağlantı tespit edilmedi",
        timeLabel = "Dün",
        kind = ActivityKind.MESSAGE,
    ),
    MockActivityEntry(
        title = "Güvenlik durumu güncellendi.",
        subtitle = "Cihaz içi koruma hazır",
        timeLabel = "2 gün önce",
        kind = ActivityKind.STATUS,
    ),
)

val ASSISTANT_SUGGESTED_QUESTIONS = listOf(
    "Şüpheli bir telefon aldım.",
    "Bana bir mesaj geldi.",
    "Benden para istediler.",
    "Bankadan aradıklarını söylediler.",
    "Yakınımdan yardım istiyorum.",
)
