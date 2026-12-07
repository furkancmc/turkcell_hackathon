package com.uyanik.app.call

import android.content.Context

/**
 * Rehber disi aramalari, surelerini ve kullanicinin "tanidigimdi" dedigi guvenli hash'leri YEREL saklar.
 * Numaralar saklanmaz (yalnizca tuzlu hash). Durum: SharedPreferences (cihaz disina cikmaz).
 *
 * Akis: UyanikScreeningService.onScreenCall -> guvenli degilse markUnknownIncoming()
 *       CallStateReceiver OFFHOOK -> onAnswered() (+ uzun gorusme uyarisi planlanir)
 *       CallStateReceiver IDLE    -> onEnded() => sure >= minSeconds ise soru ekrani acilir
 */
class CallTracker(context: Context) {
    private val p = context.applicationContext.getSharedPreferences("uyanik_calls", Context.MODE_PRIVATE)

    /** Cagri sonrasi soru esigi (varsayilan 45 sn: kargo/yanlis numara gibi kisa gorusmeleri eler). */
    var minSeconds: Int
        get() = p.getInt("min_saniye", CallPolicy.DEFAULT_MIN_POST_CALL_SECONDS)
        set(v) = p.edit().putInt("min_saniye", v).apply()

    /** Gorusme ici "hatta tutma" uyari esigi (varsayilan 4 dk = 240 sn). */
    var ongoingWarnSeconds: Int
        get() = p.getInt("gorusme_uyari_sn", CallPolicy.DEFAULT_ONGOING_WARN_SECONDS)
        set(v) = p.edit().putInt("gorusme_uyari_sn", v).apply()

    /** Gorusme ici sessiz yakin uyarisi esigi (varsayilan 6 dk = 360 sn). */
    var ongoingFamilySeconds: Int
        get() = p.getInt("gorusme_yakin_sn", CallPolicy.DEFAULT_ONGOING_FAMILY_SECONDS)
        set(v) = p.edit().putInt("gorusme_yakin_sn", v).apply()

    val unknownCount: Int get() = p.getInt("bilinmeyen_adet", 0)
    val unknownTotalSeconds: Long get() = p.getLong("bilinmeyen_toplam_sn", 0)
    val lastNumberHash: String? get() = p.getString("son_hash", null)
    val safeHashCount: Int get() = safeHashes().size

    fun safeHashes(): Set<String> = p.getStringSet("guvenli_hashler", emptySet())?.toSet() ?: emptySet()

    fun isSafeHash(hash: String?): Boolean = hash != null && hash in safeHashes()

    /** Kullanici "tanidigimdi, bir daha sorma" dediginde son bilinmeyen numaranin hash'ini yerel beyaz listeye ekler. */
    fun markLastCallerSafe(): Boolean {
        val h = lastNumberHash ?: return false
        val updated = safeHashes() + h
        p.edit().putStringSet("guvenli_hashler", updated).apply()
        return true
    }

    fun clearSafeHashes() {
        p.edit().remove("guvenli_hashler").apply()
    }

    fun isUnknownCallActive(): Boolean =
        p.getBoolean("bekleyen_bilinmeyen", false) && p.getLong("cevap_zamani", 0) > 0L

    fun activeCallElapsedSeconds(): Int {
        val start = p.getLong("cevap_zamani", 0)
        return if (isUnknownCallActive() && start > 0L) ((now() - start) / 1000).toInt() else 0
    }

    fun markUnknownIncoming(numberHash: String?) {
        p.edit().putBoolean("bekleyen_bilinmeyen", true).putLong("isaret_zamani", now())
            .putString("son_hash", numberHash).putLong("cevap_zamani", 0).apply()
    }

    fun clearPending() {
        p.edit().putBoolean("bekleyen_bilinmeyen", false).putLong("cevap_zamani", 0).apply()
    }

    /** OFFHOOK: arama acildi. Gelen+rehber disi isaretliyse baslangici kaydet ve true don. */
    fun onAnswered(): Boolean {
        if (p.getBoolean("bekleyen_bilinmeyen", false) && p.getLong("cevap_zamani", 0) == 0L) {
            p.edit().putLong("cevap_zamani", now()).apply()
            return true
        }
        return false
    }

    /** IDLE: arama bitti. Soru ekrani acilmali ise true doner ve sayaclari gunceller. */
    fun onEnded(): Boolean {
        val pending = p.getBoolean("bekleyen_bilinmeyen", false)
        val start = p.getLong("cevap_zamani", 0)
        if (!pending || start == 0L) {
            if (pending && now() - p.getLong("isaret_zamani", 0) > 2 * 60_000) clearPending() // cevapsiz arama
            return false
        }
        val seconds = ((now() - start) / 1000).toInt()
        clearPending()
        p.edit().putInt("bilinmeyen_adet", unknownCount + 1)
            .putLong("bilinmeyen_toplam_sn", unknownTotalSeconds + seconds).apply()
        return CallPolicy.shouldTriggerPostCall(seconds, minSeconds, lastNumberHash, safeHashes())
    }

    private fun now() = System.currentTimeMillis()

    companion object {
        fun hashNumber(context: Context, number: String): String {
            val p = context.getSharedPreferences("uyanik_calls", Context.MODE_PRIVATE)
            val salt = p.getString("tuz", null) ?: java.util.UUID.randomUUID().toString().also {
                p.edit().putString("tuz", it).apply()
            }
            return CallPolicy.hashWithSalt(salt, number)
        }
    }
}
