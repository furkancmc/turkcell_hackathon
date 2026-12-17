package com.uyanik.app.call

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.uyanik.app.notify.FamilyMessage
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey

/** Abstraction over Android Keystore HMAC key retrieval for deterministic JVM/Robolectric testing. */
interface CallerHmacKeyProvider {
    fun getOrCreateKey(): SecretKey
}

/**
 * Production Android Keystore provider for non-exportable `HmacSHA256` key.
 * `setUserAuthenticationRequired(false)` is required so `CallScreeningService` can hash
 * incoming caller numbers while the device screen is locked.
 */
object AndroidKeystoreHmacProvider : CallerHmacKeyProvider {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    const val KEY_ALIAS = "uyanik_caller_hmac_v1"

    override fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val spec = KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_SIGN)
            .setDigests(KeyProperties.DIGEST_SHA256)
            .setUserAuthenticationRequired(false)
            .build()
        val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, ANDROID_KEYSTORE)
        kg.init(spec)
        return kg.generateKey()
    }
}

/**
 * SEC-H1 remediation: Keystore-backed deterministic HMAC-SHA256 caller identifier.
 *
 * - Normalizes numbers to E.164 via [FamilyMessage.normalizePhone] before hashing so `0532...`,
 *   `+90 532 ...`, and `0090532...` always produce the same 64-hex-char (256-bit) HMAC.
 * - Eliminates co-located plaintext salts (`tuz`).
 * - Fails closed: returns `null` if the Keystore key is unavailable or permanently invalidated,
 *   never falling back to plaintext or unsalted hashing.
 * - Never logs phone numbers or cryptographic material.
 */
class SecureCallerHasher(
    private val keyProvider: CallerHmacKeyProvider = AndroidKeystoreHmacProvider,
) {
    /**
     * Returns a 64-char lowercase hex HMAC-SHA256 digest of the canonicalized phone number,
     * or `null` if [rawNumber] is blank or the cryptographic backend fails (fail-closed).
     */
    fun hashOrNull(rawNumber: String): String? {
        val canonical = canonicalizeNumber(rawNumber) ?: return null
        return try {
            val key = keyProvider.getOrCreateKey()
            val mac = Mac.getInstance(HMAC_ALGORITHM)
            mac.init(key)
            val digest = mac.doFinal(canonical.toByteArray(Charsets.UTF_8))
            digest.joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            // Fail closed: never fall back to plaintext salt or weak hash
            null
        }
    }

    companion object {
        private const val HMAC_ALGORITHM = "HmacSHA256"

        /**
         * Canonicalizes a caller number consistently for both write and lookup paths:
         * Turkish numbers normalize to `+90XXXXXXXXXX`; non-Turkish valid numeric strings
         * strip formatting while preserving leading `+`.
         */
        fun canonicalizeNumber(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            FamilyMessage.normalizePhone(trimmed)?.let { return it }
            val hasPlus = trimmed.startsWith("+")
            val digits = trimmed.filter { it.isDigit() }
            if (digits.length < 4 || digits.length > 15) return null
            return if (hasPlus) "+$digits" else digits
        }
    }
}
