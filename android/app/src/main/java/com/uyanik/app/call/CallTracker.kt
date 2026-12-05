package com.uyanik.app.call

import android.content.Context
import java.security.MessageDigest

/**
 * Rehber disi aramalari ve surelerini YEREL olarak sayar. Numaralar saklanmaz (yalnizca tuzlu hash).
 * Durum: SharedPreferences (cihaz disina cikmaz).
 *
 * Akis: UyanikScreeningService.onScreenCall -> markUnknownIncoming()
 *       CallStateReceiver OFFHOOK -> onAnswered(), IDLE -> onEnded() => soru ekrani gerekli mi?
 */
class CallTracker(context: Context) {
    private val p = context.applicationContext.getSharedPreferences("uyanik_calls", Context.MODE_PRIVATE)

    var minSeconds: Int
        get() = p.getInt("min_saniye", 30)
        set(v) = p.edit().putInt("min_saniye", v).apply()

    val unknownCount: Int get() = p.getInt("bilinmeyen_adet", 0)
    val unknownTotalSeconds: Long get() = p.getLong("bilinmeyen_toplam_sn", 0)

    fun markUnknownIncoming(numberHash: String?) {
        p.edit().putBoolean("bekleyen_bilinmeyen", true).putLong("isaret_zamani", now())
            .putString("son_hash", numberHash).putLong("cevap_zamani", 0).apply()
    }

    fun clearPending() {
        p.edit().putBoolean("bekleyen_bilinmeyen", false).putLong("cevap_zamani", 0).apply()
    }

    /** OFFHOOK: arama acildi. Gelen+rehber disi isaretliyse baslangici kaydet. */
    fun onAnswered() {
        if (p.getBoolean("bekleyen_bilinmeyen", false) && p.getLong("cevap_zamani", 0) == 0L) {
            p.edit().putLong("cevap_zamani", now()).apply()
        }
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
        return seconds >= minSeconds
    }

    private fun now() = System.currentTimeMillis()

    companion object {
        fun hashNumber(context: Context, number: String): String {
            val p = context.getSharedPreferences("uyanik_calls", Context.MODE_PRIVATE)
            val salt = p.getString("tuz", null) ?: java.util.UUID.randomUUID().toString().also {
                p.edit().putString("tuz", it).apply()
            }
            return MessageDigest.getInstance("SHA-256").digest((salt + number).toByteArray())
                .joinToString("") { "%02x".format(it) }.take(16)
        }
    }
}
