package com.uyanik.app.notify

import android.content.Context

/** Guvenilir yakin bilgilerini YALNIZCA cihaz icinde (AES-256-GCM sifreli) saklar. */
data class TrustedContact(val name: String, val phone: String) {
    val isConfigured: Boolean
        get() = name.isNotBlank() && FamilyMessage.normalizePhone(phone) != null
}

enum class ContactStorageStatus {
    /** Storage is empty or decrypted cleanly. */
    OK,
    /** Encrypted data could not be decrypted (key missing/invalidated or ciphertext tampered). */
    NEEDS_RECOVERY,
}

data class ContactLoadResult(
    val contact: TrustedContact,
    val status: ContactStorageStatus,
    val failureReason: String? = null,
)

/**
 * SEC-H3 & SEC-M1: Validates, E.164-normalizes, and encrypts trusted-contact PII at rest using
 * native Android Keystore AES-256-GCM ([SecurePrefsCipher]).
 *
 * - Atomic plaintext -> encrypted migration preserves existing user data and purges legacy
 *   `yakin_ad`/`yakin_tel` keys only after encrypted write succeeds (`commit()`).
 * - Fails closed on missing key, `KeyPermanentlyInvalidatedException`, or `AEADBadTagException`
 *   without silently overwriting corrupted data or generating a replacement key.
 * - Never logs plaintext names, phone numbers, keys, or decrypted values.
 */
class TrustedContactStore(
    context: Context,
    private val cipher: SecurePrefsCipher = SecurePrefsCipher(),
) {
    private val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): TrustedContact = loadWithStatus().contact

    fun loadWithStatus(): ContactLoadResult = synchronized(LOCK) {
        migrateLegacyPlaintextIfPresent()

        val encName = p.getString(KEY_NAME_ENC, null)
        val encPhone = p.getString(KEY_PHONE_ENC, null)
        if (encName == null && encPhone == null) {
            // If legacy plaintext still exists (because migration failed due to Keystore error), fail closed
            if (p.contains(LEGACY_KEY_NAME) || p.contains(LEGACY_KEY_PHONE)) {
                return@synchronized ContactLoadResult(
                    TrustedContact("", ""),
                    ContactStorageStatus.NEEDS_RECOVERY,
                    "migration_failed",
                )
            }
            return@synchronized ContactLoadResult(TrustedContact("", ""), ContactStorageStatus.OK)
        }
        if (encName == null || encPhone == null) {
            return@synchronized ContactLoadResult(
                TrustedContact("", ""),
                ContactStorageStatus.NEEDS_RECOVERY,
                "incomplete_ciphertext",
            )
        }

        val nameRes = cipher.decrypt(encName, AAD_NAME)
        val phoneRes = cipher.decrypt(encPhone, AAD_PHONE)
        if (nameRes is DecryptResult.Ok && phoneRes is DecryptResult.Ok) {
            val normalized = FamilyMessage.normalizePhone(phoneRes.plaintext) ?: ""
            return@synchronized ContactLoadResult(
                contact = TrustedContact(name = nameRes.plaintext.trim(), phone = normalized),
                status = ContactStorageStatus.OK,
            )
        }
        val reason = when {
            nameRes is DecryptResult.KeyInvalidated || phoneRes is DecryptResult.KeyInvalidated -> "key_invalidated"
            nameRes is DecryptResult.KeyMissing || phoneRes is DecryptResult.KeyMissing -> "key_missing"
            nameRes is DecryptResult.AuthFailed || phoneRes is DecryptResult.AuthFailed -> "auth_failed"
            else -> "crypto_error"
        }
        ContactLoadResult(TrustedContact("", ""), ContactStorageStatus.NEEDS_RECOVERY, reason)
    }

    /**
     * Atomically migrates legacy plaintext `yakin_ad`/`yakin_tel` to AES-256-GCM encrypted keys.
     * If encryption fails, legacy keys are preserved (never silently discarded).
     */
    private fun migrateLegacyPlaintextIfPresent() {
        val hasLegacy = p.contains(LEGACY_KEY_NAME) || p.contains(LEGACY_KEY_PHONE)
        if (!hasLegacy) return
        val rawName = (p.getString(LEGACY_KEY_NAME, "") ?: "").trim().take(MAX_NAME_LENGTH)
        val rawPhone = p.getString(LEGACY_KEY_PHONE, "") ?: ""
        val normalizedPhone = FamilyMessage.normalizePhone(rawPhone)

        if (rawName.isEmpty() || normalizedPhone == null) {
            // Invalid/empty legacy entry: clean up legacy keys safely
            p.edit()
                .remove(LEGACY_KEY_NAME)
                .remove(LEGACY_KEY_PHONE)
                .putInt(KEY_SCHEMA_VERSION, SCHEMA_VERSION)
                .commit()
            return
        }

        val encName = cipher.encryptOrNull(rawName, AAD_NAME) ?: return
        val encPhone = cipher.encryptOrNull(normalizedPhone, AAD_PHONE) ?: return
        p.edit()
            .putString(KEY_NAME_ENC, encName)
            .putString(KEY_PHONE_ENC, encPhone)
            .remove(LEGACY_KEY_NAME)
            .remove(LEGACY_KEY_PHONE)
            .putInt(KEY_SCHEMA_VERSION, SCHEMA_VERSION)
            .commit()
    }

    /**
     * Validates [name], E.164-normalizes [phone], and persists both encrypted via AES-256-GCM.
     * @return `true` if valid and encrypted-saved; `false` if invalid or encryption failed (storage unchanged).
     */
    fun save(name: String, phone: String): Boolean = synchronized(LOCK) {
        val cleanName = name.trim().take(MAX_NAME_LENGTH)
        val normalizedPhone = FamilyMessage.normalizePhone(phone) ?: return@synchronized false
        if (cleanName.isEmpty()) return@synchronized false
        val encName = cipher.encryptOrNull(cleanName, AAD_NAME) ?: return@synchronized false
        val encPhone = cipher.encryptOrNull(normalizedPhone, AAD_PHONE) ?: return@synchronized false
        p.edit()
            .putString(KEY_NAME_ENC, encName)
            .putString(KEY_PHONE_ENC, encPhone)
            .remove(LEGACY_KEY_NAME)
            .remove(LEGACY_KEY_PHONE)
            .putInt(KEY_SCHEMA_VERSION, SCHEMA_VERSION)
            .commit()
    }

    /**
     * Explicit user-initiated recovery after key invalidation / corruption:
     * deletes the invalidated Keystore key and clears corrupted ciphertext so the user can re-enter cleanly.
     * @return `true` only if both Keystore deletion and preference clearing succeeded.
     */
    fun recoverAndReset(): Boolean = synchronized(LOCK) {
        val keyDeleted = cipher.deleteKey()
        val prefsCleared = clearUnlocked()
        keyDeleted && prefsCleared
    }

    /** Atomically clears all `uyanik_yakin` prefs and deletes the Keystore AES key under [LOCK]. */
    internal fun purgeAllForDeletion(): Pair<Boolean, Boolean> = synchronized(LOCK) {
        val prefsCleared = p.edit().clear().commit()
        val keyDeleted = cipher.deleteKey()
        keyDeleted to prefsCleared
    }

    fun clear(): Boolean = synchronized(LOCK) {
        clearUnlocked()
    }

    private fun clearUnlocked(): Boolean = p.edit()
        .remove(KEY_NAME_ENC)
        .remove(KEY_PHONE_ENC)
        .remove(LEGACY_KEY_NAME)
        .remove(LEGACY_KEY_PHONE)
        .putInt(KEY_SCHEMA_VERSION, SCHEMA_VERSION)
        .commit()

    companion object {
        private val LOCK = Any()
        const val PREFS_NAME = "uyanik_yakin"
        const val SCHEMA_VERSION = 2
        private const val KEY_SCHEMA_VERSION = "schema_version"
        internal const val LEGACY_KEY_NAME = "yakin_ad"
        internal const val LEGACY_KEY_PHONE = "yakin_tel"
        internal const val KEY_NAME_ENC = "yakin_ad_enc"
        internal const val KEY_PHONE_ENC = "yakin_tel_enc"
        private const val AAD_NAME = "uyanik_yakin:yakin_ad"
        private const val AAD_PHONE = "uyanik_yakin:yakin_tel"
        private const val MAX_NAME_LENGTH = 60
    }
}
