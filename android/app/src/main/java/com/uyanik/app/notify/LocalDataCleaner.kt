package com.uyanik.app.notify

import android.content.Context
import com.uyanik.app.call.AndroidKeystoreHmacProvider
import com.uyanik.app.call.CallTracker
import com.uyanik.app.ml.LocalAiEngine
import java.security.KeyStore

/** Explicit outcome of KVKK local personal-data deletion; UI must never claim success if [succeeded] is false. */
data class LocalDataDeletionResult(
    val succeeded: Boolean,
    val contactKeyDeleted: Boolean,
    val contactPrefsCleared: Boolean,
    val hmacKeyDeleted: Boolean,
    val callPrefsCleared: Boolean,
)

/**
 * KVKK local personal-data deletion utility.
 *
 * Deletes all user-specific local personal data:
 * - Encrypted trusted contact (`uyanik_yakin` prefs + Keystore AES-256-GCM key `uyanik_contact_aes_v1`).
 * - Call tracking metadata, safe-caller HMAC hashes, counters, and state (`uyanik_calls` prefs +
 *   Keystore HMAC key `uyanik_caller_hmac_v1`).
 * - Triggers non-blocking release of any in-RAM ML session state.
 *
 * Strictly preserves bundled model assets (`assets/`) and extracted read-only model caches
 * (`noBackupFilesDir/ml_cache/`) so offline protection remains immediately usable.
 */
object LocalDataCleaner {
    fun deleteAllPersonalData(
        context: Context,
        contactStore: TrustedContactStore = TrustedContactStore(context),
        hmacKeyDeleter: () -> Boolean = ::deleteHmacKeyFromAndroidKeystore,
    ): LocalDataDeletionResult {
        val appCtx = context.applicationContext

        // 1. Atomically clear uyanik_yakin preferences and delete AES-256-GCM key under TrustedContactStore lock
        val (contactKeyDeleted, contactPrefsCleared) = contactStore.purgeAllForDeletion()

        // 2. Clear call tracking prefs and delete HMAC-SHA256 key from AndroidKeyStore
        val callPrefsCleared = appCtx.getSharedPreferences(CallTracker.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        val hmacKeyDeleted = hmacKeyDeleter()

        // 3. Release any in-RAM ML session state (does NOT touch model assets or ml_cache)
        LocalAiEngine.shared.releaseIdleAsync()

        return LocalDataDeletionResult(
            succeeded = contactKeyDeleted && contactPrefsCleared && hmacKeyDeleted && callPrefsCleared,
            contactKeyDeleted = contactKeyDeleted,
            contactPrefsCleared = contactPrefsCleared,
            hmacKeyDeleted = hmacKeyDeleted,
            callPrefsCleared = callPrefsCleared,
        )
    }

    internal fun deleteHmacKeyFromAndroidKeystore(): Boolean = try {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (ks.containsAlias(AndroidKeystoreHmacProvider.KEY_ALIAS)) {
            ks.deleteEntry(AndroidKeystoreHmacProvider.KEY_ALIAS)
        }
        !ks.containsAlias(AndroidKeystoreHmacProvider.KEY_ALIAS)
    } catch (_: Exception) {
        false
    }
}
