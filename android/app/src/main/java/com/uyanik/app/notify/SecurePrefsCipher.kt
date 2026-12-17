package com.uyanik.app.notify

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Abstraction over Android Keystore AES-256-GCM key lifecycle for deterministic JVM/Robolectric testing. */
interface AesKeyProvider {
    /** Returns the existing key without generating a replacement; `null` if absent. */
    fun getExistingKey(): SecretKey?

    /** Returns the existing key or generates a new non-exportable AES-256-GCM key in Keystore. */
    fun getOrCreateKey(): SecretKey

    /**
     * Deletes the key alias from Keystore (used on explicit recovery or Delete All Local Data).
     * @return `true` if the alias is absent or was successfully deleted; `false` on KeyStore failure.
     */
    fun deleteKey(): Boolean
}

/**
 * Production Android Keystore AES-256-GCM key provider.
 *
 * - Non-exportable 256-bit AES key (`uyanik_contact_aes_v1`).
 * - `setRandomizedEncryptionRequired(true)` guarantees unique Keystore-generated 12-byte GCM nonces.
 * - `setUserAuthenticationRequired(false)` allows background ongoing-call notifications while locked;
 *   lock-screen PII visibility is enforced separately by `LockScreenGuard` (`SEC-H4`).
 */
object AndroidKeystoreAesProvider : AesKeyProvider {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    const val KEY_ALIAS = "uyanik_contact_aes_v1"

    override fun getExistingKey(): SecretKey? {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return ks.getKey(KEY_ALIAS, null) as? SecretKey
    }

    override fun getOrCreateKey(): SecretKey {
        getExistingKey()?.let { return it }
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .setUserAuthenticationRequired(false)
            .build()
        val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        kg.init(spec)
        return kg.generateKey()
    }

    override fun deleteKey(): Boolean = try {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (ks.containsAlias(KEY_ALIAS)) {
            ks.deleteEntry(KEY_ALIAS)
        }
        !ks.containsAlias(KEY_ALIAS)
    } catch (_: Exception) {
        false
    }
}

/** Explicit decryption outcome — never silently masks key loss, invalidation, or tampering. */
sealed interface DecryptResult {
    data class Ok(val plaintext: String) : DecryptResult
    data object KeyMissing : DecryptResult
    data object KeyInvalidated : DecryptResult
    data object AuthFailed : DecryptResult
    data object CryptoError : DecryptResult
}

/**
 * Native Android Keystore AES-256-GCM authenticated cipher (zero external crypto dependencies).
 *
 * Envelope format: `v1:<base64(12-byte IV)>:<base64(ciphertext + 128-bit GCM tag)>`.
 * Associated Authenticated Data (AAD) binds every ciphertext to its exact preference field name,
 * preventing cross-field substitution attacks. Never logs plaintext, keys, or decrypted values.
 */
class SecurePrefsCipher(
    private val keyProvider: AesKeyProvider = AndroidKeystoreAesProvider,
) {
    /** Encrypts [plaintext] with a unique 12-byte GCM nonce and [aad]; returns `null` on failure. */
    fun encryptOrNull(plaintext: String, aad: String): String? = try {
        val key = keyProvider.getOrCreateKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
        val iv = cipher.iv
        require(iv != null && iv.size == GCM_IV_BYTES) { "Invalid GCM IV length" }
        val ct = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val ctB64 = Base64.encodeToString(ct, Base64.NO_WRAP)
        "$ENVELOPE_PREFIX:$ivB64:$ctB64"
    } catch (_: Exception) {
        null
    }

    /**
     * Decrypts [envelope] using ONLY an already-existing key (`getExistingKey()`).
     * Never silently generates a replacement key when the key is missing or invalidated.
     */
    fun decrypt(envelope: String, aad: String): DecryptResult {
        val parts = envelope.split(":")
        if (parts.size != 3 || parts[0] != ENVELOPE_PREFIX) return DecryptResult.AuthFailed
        val iv = runCatching { Base64.decode(parts[1], Base64.NO_WRAP) }.getOrNull()
            ?: return DecryptResult.AuthFailed
        val ct = runCatching { Base64.decode(parts[2], Base64.NO_WRAP) }.getOrNull()
            ?: return DecryptResult.AuthFailed
        if (iv.size != GCM_IV_BYTES || ct.size <= GCM_TAG_BITS / 8) return DecryptResult.AuthFailed

        val key = try {
            keyProvider.getExistingKey()
        } catch (_: KeyPermanentlyInvalidatedException) {
            return DecryptResult.KeyInvalidated
        } catch (_: Exception) {
            return DecryptResult.CryptoError
        } ?: return DecryptResult.KeyMissing

        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
            val plain = cipher.doFinal(ct).toString(Charsets.UTF_8)
            DecryptResult.Ok(plain)
        } catch (_: KeyPermanentlyInvalidatedException) {
            DecryptResult.KeyInvalidated
        } catch (_: AEADBadTagException) {
            DecryptResult.AuthFailed
        } catch (_: Exception) {
            DecryptResult.CryptoError
        }
    }

    fun deleteKey(): Boolean = keyProvider.deleteKey()

    companion object {
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val ENVELOPE_PREFIX = "v1"
        private const val GCM_IV_BYTES = 12
        private const val GCM_TAG_BITS = 128
    }
}
