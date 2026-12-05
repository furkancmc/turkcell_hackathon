package com.uyanik.app.ml

/** classifier/common.py ile AYNI kural (iki kademeli karar). Degisirse ikisini birlikte guncelleyin. */
enum class Alert { GREEN, YELLOW, RED }

object Decision {
    val SIGNALS = listOf(
        "resmi_kimlik_iddiasi", "para_altin_talebi", "gizlilik_telkini",
        "tehdit_aciliyet", "sifre_bilgi_talebi", "kurye_teslim",
    )
    val STRONG = setOf("resmi_kimlik_iddiasi", "para_altin_talebi", "tehdit_aciliyet", "sifre_bilgi_talebi")

    /** Kirmizi: >=2 guclu sinyal VEYA (1 guclu + gizlilik telkini). Sari: en az 1 sinyal. */
    fun decide(signals: Set<String>): Alert {
        val strong = signals.count { it in STRONG }
        if (strong >= 2 || (strong >= 1 && "gizlilik_telkini" in signals)) return Alert.RED
        return if (signals.isNotEmpty()) Alert.YELLOW else Alert.GREEN
    }

    val DESCRIPTIONS = mapOf(
        "resmi_kimlik_iddiasi" to "Arayan kendini polis, savcı ya da banka görevlisi gibi tanıttı",
        "para_altin_talebi" to "Sizden para ya da altın istendi",
        "gizlilik_telkini" to "Size \"kimseye söylemeyin\" dendi",
        "tehdit_aciliyet" to "Sizi korkutup acele ettirdiler",
        "sifre_bilgi_talebi" to "Şifre, kod ya da kişisel bilgi istendi",
        "kurye_teslim" to "Evinize birinin gelip almasından söz edildi",
    )
}
