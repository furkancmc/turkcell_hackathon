package com.uyanik.app.notify

/**
 * Yakina gidecek mesajin SAF (Android'e bagimsiz) mantigi: numara bicimleme, mesaj govdesi ve
 * acilacak intent'in tarifi. JVM birim testleri bu sinifi dogrudan dener (FamilyMessageTest).
 *
 * Gonderim HER ZAMAN kullanicinin kendi SMS uygulamasindan, kullanicinin dokunusuyla yapilir:
 * ACTION_SENDTO + smsto: -> SEND_SMS ya da INTERNET izni gerekmez, otomatik gonderim yoktur.
 */

/** Acilacak intent'in Android'den bagimsiz tarifi. IntentFamilyNotifier bunu gercek Intent'e cevirir. */
data class SmsIntentSpec(val action: String, val uri: String, val body: String) {
    companion object {
        const val ACTION_SENDTO = "android.intent.action.SENDTO"
        const val EXTRA_SMS_BODY = "sms_body"
    }
}

object FamilyMessage {
    /** Mesajda kullanilan kisa sinyal adlari (Decision.DESCRIPTIONS ekran icin uzundur). */
    private val SHORT_LABELS = linkedMapOf(
        "resmi_kimlik_iddiasi" to "resmi kimlik iddiası",
        "para_altin_talebi" to "para/altın talebi",
        "sifre_bilgi_talebi" to "şifre/kod talebi",
        "tehdit_aciliyet" to "tehdit/aciliyet",
        "gizlilik_telkini" to "kimseye söyleme telkini",
        "kurye_teslim" to "kurye/teslim",
    )

    /**
     * Kullanicinin girdigi yakin numarasini SMS/arama URI'sinde kullanilacak bicime getirir.
     * Gecersiz ya da bos girdide null doner (o zaman mesaj dugmesi gosterilmez).
     *
     * Ornek girdiler: "0532 123 45 67", "+90 (532) 123-45-67", "5321234567", "00905321234567"
     */
    fun normalizePhone(raw: String): String? {
        val t = raw.trim()
        if (t.isEmpty()) return null
        var d = t.filter { it.isDigit() }
        when {
            // "+" ile yazilmissa ulke kodu acikca verilmistir: yalnizca +90 kabul
            t.startsWith("+") -> if (d.startsWith("90")) d = d.drop(2) else return null
            d.startsWith("0090") -> d = d.drop(4)
            d.startsWith("00") -> return null // baska ulke (uluslararasi onek)
            d.length == 12 && d.startsWith("90") -> d = d.drop(2)
            d.length == 11 && d.startsWith("0") -> d = d.drop(1)
        }
        // 10 hane; cep 5xx, sabit hat 2xx/3xx/4xx. 8xx/9xx ozel hatlar bilerek reddedilir (yanlis numaraya SMS acilmasin)
        if (d.length != 10 || d[0] !in "2345") return null
        return "+90$d"
    }

    /** Kirmizi uyari mesaji. Sinyaller sabit sirayla, en fazla 2 tanesi yazilir (SMS kisa kalsin). */
    fun redAlertBody(signals: Set<String>): String {
        val etiketler = SHORT_LABELS.filterKeys { it in signals }.values.take(2)
        val neden = if (etiketler.isEmpty()) "" else " (" + etiketler.joinToString(" + ") + ")"
        return "Uyanık: Şüpheli bir arama aldım$neden. Lütfen beni hemen ara."
    }

    /** 6 dk'lik uzun rehber disi gorusme mesaji. */
    fun longCallBody(minutes: Int): String =
        "Uyanık: Tanımadığım bir numarayla $minutes dakikadır konuşuyorum. Lütfen beni ara."

    /**
     * Strictly generic, user-initiated help request body (Version 3.5).
     * Never includes raw SMS bodies, raw URLs, phone numbers, or location data.
     */
    fun helpRequestBody(sourceLabelTr: String? = null, categoryTitleTr: String? = null): String {
        val ctx = listOfNotNull(sourceLabelTr?.trim()?.ifEmpty { null }, categoryTitleTr?.trim()?.ifEmpty { null })
            .joinToString(" — ")
        return if (ctx.isNotEmpty()) {
            "Uyanık: $ctx konusunda yardımına ihtiyacım var. Lütfen beni ara."
        } else {
            "Uyanık: Şüpheli bir durum nedeniyle yardımına ihtiyacım var. Lütfen beni ara."
        }
    }

    /** smsto: intent tarifi; numara gecersizse null. */
    fun smsSpec(rawPhone: String, body: String): SmsIntentSpec? =
        normalizePhone(rawPhone)?.let { SmsIntentSpec(SmsIntentSpec.ACTION_SENDTO, "smsto:$it", body) }
}
