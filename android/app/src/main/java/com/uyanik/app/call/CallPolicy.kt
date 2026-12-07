package com.uyanik.app.call

import java.security.MessageDigest

/**
 * 3 katmanli koruma kurallarinin saf Kotlin (Android bagimsiz, birim test edilebilir) cekirdegi.
 * CallTracker bu kurallari kullanir.
 */
object CallPolicy {
    const val DEFAULT_MIN_POST_CALL_SECONDS = 45
    const val DEFAULT_ONGOING_WARN_SECONDS = 240
    const val DEFAULT_ONGOING_FAMILY_SECONDS = 360

    /** Cagri sonrasi soru ekrani acilmali mi? */
    fun shouldTriggerPostCall(
        elapsedSeconds: Int,
        minSeconds: Int,
        numberHash: String?,
        safeHashes: Set<String>,
    ): Boolean {
        if (elapsedSeconds < minSeconds) return false
        if (numberHash != null && numberHash in safeHashes) return false
        return true
    }

    /** Katman 1: gorusme ici 4 dk sakin hatirlatma zamani geldi mi? */
    fun shouldWarnOngoing(elapsedSeconds: Int, warnSeconds: Int = DEFAULT_ONGOING_WARN_SECONDS): Boolean =
        elapsedSeconds >= warnSeconds

    /** Katman 1: gorusme ici 6 dk sessiz yakin uyarisi zamani geldi mi? */
    fun shouldNotifyFamilyOngoing(elapsedSeconds: Int, familySeconds: Int = DEFAULT_ONGOING_FAMILY_SECONDS): Boolean =
        elapsedSeconds >= familySeconds

    /** Numarayi tuzlu SHA-256 ile 16 haneli tek yonlu ozete cevirir (ham numara saklanmaz). */
    fun hashWithSalt(salt: String, number: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest((salt + number.trim()).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(16)
}
