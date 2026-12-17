package com.uyanik.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.uyanik.app.call.CallerHmacKeyProvider
import com.uyanik.app.call.CallTracker
import com.uyanik.app.call.SecureCallerHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.security.KeyStoreException
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SecureCallerHasherTest {

    private fun fakeProvider(seed: Byte): CallerHmacKeyProvider = object : CallerHmacKeyProvider {
        override fun getOrCreateKey(): SecretKey = SecretKeySpec(ByteArray(32) { seed }, "HmacSHA256")
    }

    @Test
    fun normalizesTurkishFormatsToIdentical256BitHmac() {
        val hasher = SecureCallerHasher(fakeProvider(0x2A))
        val h1 = hasher.hashOrNull("0532 123 45 67")
        val h2 = hasher.hashOrNull("+90 (532) 123-45-67")
        val h3 = hasher.hashOrNull("00905321234567")
        val h4 = hasher.hashOrNull("5321234567")
        assertNotNull(h1)
        assertEquals(64, h1!!.length) // full 256-bit hex
        assertEquals(h1, h2)
        assertEquals(h1, h3)
        assertEquals(h1, h4)

        val differentKey = SecureCallerHasher(fakeProvider(0x5B)).hashOrNull("05321234567")
        assertNotEquals(h1, differentKey)
    }

    @Test
    fun failsClosedWhenKeystoreThrows() {
        val brokenProvider = object : CallerHmacKeyProvider {
            override fun getOrCreateKey(): SecretKey {
                throw KeyStoreException("Simulated Keystore failure")
            }
        }
        val hasher = SecureCallerHasher(brokenProvider)
        assertNull(hasher.hashOrNull("05321234567"))
    }

    @Test
    fun legacyPlaintextSaltAndOldHashesAreDeletedOnMigration() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ctx.getSharedPreferences(CallTracker.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .clear()
            .putString("tuz", "legacy-plaintext-salt")
            .putString("son_hash", "0123456789abcdef")
            .putStringSet("guvenli_hashler", setOf("0123456789abcdef"))
            .commit()

        val tracker = CallTracker(ctx, hasher = SecureCallerHasher(fakeProvider(0x11)))
        assertFalse("Legacy plaintext salt 'tuz' must be deleted", prefs.contains("tuz"))
        assertNull("Legacy last hash must be cleared", tracker.lastNumberHash)
        assertEquals(0, tracker.safeHashCount)
        assertTrue(prefs.getInt("schema_version", 0) >= CallTracker.SCHEMA_VERSION)
    }
}
