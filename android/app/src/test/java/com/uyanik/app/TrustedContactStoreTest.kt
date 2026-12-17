package com.uyanik.app

import android.content.Context
import android.security.keystore.KeyPermanentlyInvalidatedException
import androidx.test.core.app.ApplicationProvider
import com.uyanik.app.call.CallTracker
import com.uyanik.app.notify.AesKeyProvider
import com.uyanik.app.notify.ContactStorageStatus
import com.uyanik.app.notify.DecryptResult
import com.uyanik.app.notify.LocalDataCleaner
import com.uyanik.app.notify.SecurePrefsCipher
import com.uyanik.app.notify.TrustedContactStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.security.SecureRandom
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TrustedContactStoreTest {
    private lateinit var ctx: Context
    private lateinit var fakeProvider: InMemoryAesKeyProvider
    private lateinit var store: TrustedContactStore

    private class InMemoryAesKeyProvider(
        @Volatile private var key: SecretKey? = newKey(),
    ) : AesKeyProvider {
        @Volatile var failWithInvalidated = false
        @Volatile var failAll = false
        @Volatile var failDelete = false
        @Volatile var failOnOrCreateCallNumber: Int? = null
        private val orCreateCalls = AtomicInteger(0)
        val createCount = AtomicInteger(0)
        val deleteCount = AtomicInteger(0)

        @Synchronized
        override fun getExistingKey(): SecretKey? {
            if (failWithInvalidated) throw KeyPermanentlyInvalidatedException("Simulated key invalidation")
            if (failAll) throw RuntimeException("Simulated Keystore outage")
            return key
        }

        @Synchronized
        override fun getOrCreateKey(): SecretKey {
            val callNum = orCreateCalls.incrementAndGet()
            if (failWithInvalidated) throw KeyPermanentlyInvalidatedException("Simulated key invalidation")
            if (failAll) throw RuntimeException("Simulated Keystore outage")
            if (failOnOrCreateCallNumber != null && callNum >= failOnOrCreateCallNumber!!) {
                throw RuntimeException("Simulated mid-migration Keystore outage on call #$callNum")
            }
            return key ?: newKey().also {
                key = it
                createCount.incrementAndGet()
            }
        }

        @Synchronized
        override fun deleteKey(): Boolean {
            deleteCount.incrementAndGet()
            if (failDelete) return false
            key = null
            failWithInvalidated = false
            return true
        }

        @Synchronized
        fun dropKeyWithoutInvalidation() {
            key = null
        }

        fun resetCallCounter() {
            orCreateCalls.set(0)
            failOnOrCreateCallNumber = null
        }

        companion object {
            fun newKey(): SecretKey {
                val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
                return SecretKeySpec(bytes, "AES")
            }
        }
    }

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        ctx.getSharedPreferences(TrustedContactStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        ctx.getSharedPreferences(CallTracker.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        fakeProvider = InMemoryAesKeyProvider()
        store = TrustedContactStore(ctx, SecurePrefsCipher(fakeProvider))
    }

    @Test
    fun validTurkishPhoneIsNormalizedAndEncryptedWithZeroPlaintextPersisted() {
        assertTrue(store.save("  Oğlum Ahmet  ", "0532 123 45 67"))
        val prefs = ctx.getSharedPreferences(TrustedContactStore.PREFS_NAME, Context.MODE_PRIVATE)
        assertFalse("Plaintext name key must not exist", prefs.contains(TrustedContactStore.LEGACY_KEY_NAME))
        assertFalse("Plaintext phone key must not exist", prefs.contains(TrustedContactStore.LEGACY_KEY_PHONE))

        val encName = prefs.getString(TrustedContactStore.KEY_NAME_ENC, null)
        val encPhone = prefs.getString(TrustedContactStore.KEY_PHONE_ENC, null)
        assertNotNull(encName)
        assertNotNull(encPhone)
        assertFalse(encName!!.contains("Ahmet"))
        assertFalse(encPhone!!.contains("5321234567"))

        // Re-saving same values must use unique random GCM nonces
        assertTrue(store.save("Oğlum Ahmet", "0532 123 45 67"))
        val encName2 = prefs.getString(TrustedContactStore.KEY_NAME_ENC, null)
        assertNotEquals("Each encryption must use a unique GCM nonce", encName, encName2)

        val res = store.loadWithStatus()
        assertEquals(ContactStorageStatus.OK, res.status)
        assertTrue(res.contact.isConfigured)
        assertEquals("Oğlum Ahmet", res.contact.name)
        assertEquals("+905321234567", res.contact.phone)
    }

    @Test
    fun invalidOrPremiumNumbersAreRejectedWithoutOverwriting() {
        assertTrue(store.save("Kızım Ayşe", "05331112233"))
        assertFalse(store.save("Kötü", "09001234567"))
        assertFalse(store.save("Kötü", "08881234567"))
        assertFalse(store.save("Kötü", "+1 415 555 0100"))
        assertFalse(store.save("Kötü", "abc"))
        assertFalse(store.save("   ", "05321234567"))

        val loaded = store.load()
        assertEquals("Kızım Ayşe", loaded.name)
        assertEquals("+905331112233", loaded.phone)
    }

    @Test
    fun clearRemovesStoredContact() {
        assertTrue(store.save("Oğlum", "05321234567"))
        store.clear()
        assertFalse(store.load().isConfigured)
    }

    @Test
    fun atomicMigrationPreservesExistingPlaintextContactAndPurgesLegacyKeys() {
        val prefs = ctx.getSharedPreferences(TrustedContactStore.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(TrustedContactStore.LEGACY_KEY_NAME, "Eşim Fatma")
            .putString(TrustedContactStore.LEGACY_KEY_PHONE, "0542 987 65 43")
            .commit()

        val res = store.loadWithStatus()
        assertEquals(ContactStorageStatus.OK, res.status)
        assertEquals("Eşim Fatma", res.contact.name)
        assertEquals("+905429876543", res.contact.phone)
        assertFalse("Legacy plaintext name must be purged", prefs.contains(TrustedContactStore.LEGACY_KEY_NAME))
        assertFalse("Legacy plaintext phone must be purged", prefs.contains(TrustedContactStore.LEGACY_KEY_PHONE))
        assertTrue(prefs.contains(TrustedContactStore.KEY_NAME_ENC))
        assertTrue(prefs.contains(TrustedContactStore.KEY_PHONE_ENC))
    }

    @Test
    fun failedMigrationDoesNotSilentlyDiscardLegacyPlaintextData() {
        val prefs = ctx.getSharedPreferences(TrustedContactStore.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(TrustedContactStore.LEGACY_KEY_NAME, "Oğlum Can")
            .putString(TrustedContactStore.LEGACY_KEY_PHONE, "0532 111 22 33")
            .commit()

        fakeProvider.failAll = true
        val failed = store.loadWithStatus()
        assertEquals(ContactStorageStatus.NEEDS_RECOVERY, failed.status)
        assertFalse(failed.contact.isConfigured)
        // Legacy keys MUST still be intact so data is not silently lost
        assertTrue(prefs.contains(TrustedContactStore.LEGACY_KEY_NAME))
        assertTrue(prefs.contains(TrustedContactStore.LEGACY_KEY_PHONE))

        // Once Keystore recovers, migration completes and preserves the original contact
        fakeProvider.failAll = false
        val recovered = store.loadWithStatus()
        assertEquals(ContactStorageStatus.OK, recovered.status)
        assertEquals("Oğlum Can", recovered.contact.name)
        assertEquals("+905321112233", recovered.contact.phone)
        assertFalse(prefs.contains(TrustedContactStore.LEGACY_KEY_NAME))
    }

    @Test
    fun tamperedCiphertextAndSwappedAadFailClosed() {
        assertTrue(store.save("Kızım Zeynep", "0535 555 44 33"))
        val prefs = ctx.getSharedPreferences(TrustedContactStore.PREFS_NAME, Context.MODE_PRIVATE)
        val origName = prefs.getString(TrustedContactStore.KEY_NAME_ENC, "")!!
        val origPhone = prefs.getString(TrustedContactStore.KEY_PHONE_ENC, "")!!

        // 1) Cross-field AAD substitution attack (swap encrypted name & phone)
        prefs.edit()
            .putString(TrustedContactStore.KEY_NAME_ENC, origPhone)
            .putString(TrustedContactStore.KEY_PHONE_ENC, origName)
            .commit()
        val swapped = store.loadWithStatus()
        assertEquals(ContactStorageStatus.NEEDS_RECOVERY, swapped.status)
        assertEquals("auth_failed", swapped.failureReason)
        assertFalse(swapped.contact.isConfigured)

        // 2) Bit-flip tampering on ciphertext
        val parts = origName.split(":")
        val flippedChar = if (parts[2].last() == 'A') 'B' else 'A'
        val tampered = "${parts[0]}:${parts[1]}:${parts[2].dropLast(1)}$flippedChar"
        prefs.edit()
            .putString(TrustedContactStore.KEY_NAME_ENC, tampered)
            .putString(TrustedContactStore.KEY_PHONE_ENC, origPhone)
            .commit()
        val tamperedRes = store.loadWithStatus()
        assertEquals(ContactStorageStatus.NEEDS_RECOVERY, tamperedRes.status)
        assertEquals("auth_failed", tamperedRes.failureReason)
    }

    @Test
    fun keyInvalidationAndMissingKeyFailClosedWithoutSilentKeyReplacement() {
        assertTrue(store.save("Oğlum Emre", "0530 222 33 44"))

        // 1) KeyPermanentlyInvalidatedException -> NEEDS_RECOVERY, no silent key creation
        fakeProvider.failWithInvalidated = true
        val inv = store.loadWithStatus()
        assertEquals(ContactStorageStatus.NEEDS_RECOVERY, inv.status)
        assertEquals("key_invalidated", inv.failureReason)
        assertEquals(0, fakeProvider.createCount.get())
        assertFalse(inv.contact.isConfigured)

        // 2) Missing key -> NEEDS_RECOVERY, no silent key creation
        fakeProvider.failWithInvalidated = false
        fakeProvider.dropKeyWithoutInvalidation()
        val missing = store.loadWithStatus()
        assertEquals(ContactStorageStatus.NEEDS_RECOVERY, missing.status)
        assertEquals("key_missing", missing.failureReason)
        assertEquals(0, fakeProvider.createCount.get())

        // 3) Explicit user recovery resets cleanly and allows saving a new contact
        assertTrue(store.recoverAndReset())
        assertEquals(1, fakeProvider.deleteCount.get())
        assertEquals(ContactStorageStatus.OK, store.loadWithStatus().status)
        assertTrue(store.save("Oğlum Emre", "0530 222 33 44"))
        assertEquals(1, fakeProvider.createCount.get())
        assertEquals("+905302223344", store.load().phone)
    }

    @Test
    fun deleteAllPersonalDataClearsUserPrefsWhilePreservingModelCache() {
        assertTrue(store.save("Oğlum Ali", "0532 999 88 77"))
        val contactPrefs = ctx.getSharedPreferences(TrustedContactStore.PREFS_NAME, Context.MODE_PRIVATE)
        val oldEncName = contactPrefs.getString(TrustedContactStore.KEY_NAME_ENC, null)!!
        val oldEncPhone = contactPrefs.getString(TrustedContactStore.KEY_PHONE_ENC, null)!!

        val callsPrefs = ctx.getSharedPreferences(CallTracker.PREFS_NAME, Context.MODE_PRIVATE)
        callsPrefs.edit()
            .putInt("bilinmeyen_adet", 7)
            .putStringSet("guvenli_hashler", setOf("deadbeef"))
            .commit()

        // Create a dummy extracted model file in noBackupFilesDir/ml_cache/classifier/
        val modelCache = File(ctx.noBackupFilesDir, "ml_cache/classifier/model.onnx")
        modelCache.parentFile?.mkdirs()
        modelCache.writeText("model-bytes")

        var hmacDeleterCalled = false
        val result = LocalDataCleaner.deleteAllPersonalData(
            context = ctx,
            contactStore = store,
            hmacKeyDeleter = {
                hmacDeleterCalled = true
                true
            },
        )

        assertTrue("Deletion must report succeeded=true when all steps succeed", result.succeeded)
        assertTrue(result.contactKeyDeleted)
        assertTrue(result.contactPrefsCleared)
        assertTrue(result.hmacKeyDeleted)
        assertTrue(result.callPrefsCleared)
        assertTrue(hmacDeleterCalled)
        assertEquals(1, fakeProvider.deleteCount.get())
        assertFalse(store.load().isConfigured)
        assertEquals(0, callsPrefs.getInt("bilinmeyen_adet", 0))
        assertTrue(callsPrefs.getStringSet("guvenli_hashler", emptySet())!!.isEmpty())
        assertTrue("Model cache must NOT be deleted by Delete All Local Data", modelCache.exists())

        // Verify deleted key cannot decrypt old ciphertext even if replayed into prefs
        val replayCipher = SecurePrefsCipher(fakeProvider)
        assertEquals(DecryptResult.KeyMissing, replayCipher.decrypt(oldEncName, "uyanik_yakin:yakin_ad"))
        assertEquals(DecryptResult.KeyMissing, replayCipher.decrypt(oldEncPhone, "uyanik_yakin:yakin_tel"))

        // Even after a brand-new key is generated on next save, old ciphertext must fail authentication
        assertTrue(store.save("Yeni Kişi", "0532 000 11 22"))
        assertEquals(DecryptResult.AuthFailed, replayCipher.decrypt(oldEncName, "uyanik_yakin:yakin_ad"))
        modelCache.delete()
    }

    @Test
    fun deleteAllPersonalDataReportsFailureWhenKeyDeletionFails() {
        assertTrue(store.save("Oğlum Mehmet", "0532 444 55 66"))

        // 1) Contact AES key deletion fails -> succeeded MUST be false
        fakeProvider.failDelete = true
        val contactKeyFail = LocalDataCleaner.deleteAllPersonalData(
            context = ctx,
            contactStore = store,
            hmacKeyDeleter = { true },
        )
        assertFalse("UI must never report success when contact key deletion fails", contactKeyFail.succeeded)
        assertFalse(contactKeyFail.contactKeyDeleted)
        assertTrue(contactKeyFail.hmacKeyDeleted)

        // 2) HMAC key deletion fails -> succeeded MUST be false
        fakeProvider.failDelete = false
        assertTrue(store.save("Oğlum Mehmet", "0532 444 55 66"))
        val hmacKeyFail = LocalDataCleaner.deleteAllPersonalData(
            context = ctx,
            contactStore = store,
            hmacKeyDeleter = { false },
        )
        assertFalse("UI must never report success when HMAC key deletion fails", hmacKeyFail.succeeded)
        assertTrue(hmacKeyFail.contactKeyDeleted)
        assertFalse(hmacKeyFail.hmacKeyDeleted)
    }

    @Test
    fun concurrentReadsWritesMigrationAndDeletionStayConsistentWithNoStaleReadAfterDelete() {
        val threadCount = 8
        val iterationsPerThread = 40
        val executor = Executors.newFixedThreadPool(threadCount)
        val startLatch = CountDownLatch(1)
        val doneLatch = CountDownLatch(threadCount)
        val failures = CopyOnWriteArrayList<Throwable>()

        for (t in 0 until threadCount) {
            executor.submit {
                try {
                    val workerStore = TrustedContactStore(ctx, SecurePrefsCipher(fakeProvider))
                    startLatch.await(5, TimeUnit.SECONDS)
                    for (i in 0 until iterationsPerThread) {
                        when ((t + i) % 4) {
                            0 -> workerStore.save("Yakın $t-$i", "0532 100 ${10 + (i % 89)} ${10 + (t % 89)}")
                            1 -> {
                                val loaded = workerStore.loadWithStatus()
                                // Serialized operations must never observe partial/corrupt ciphertext
                                assertEquals(
                                    "Unexpected corruption under concurrency: ${loaded.failureReason}",
                                    ContactStorageStatus.OK,
                                    loaded.status,
                                )
                                if (loaded.contact.isConfigured) {
                                    assertTrue(loaded.contact.name.isNotBlank())
                                    assertTrue(loaded.contact.phone.startsWith("+90"))
                                }
                            }
                            2 -> workerStore.clear()
                            3 -> LocalDataCleaner.deleteAllPersonalData(
                                context = ctx,
                                contactStore = workerStore,
                                hmacKeyDeleter = { true },
                            )
                        }
                    }
                } catch (e: Throwable) {
                    failures.add(e)
                } finally {
                    doneLatch.countDown()
                }
            }
        }

        startLatch.countDown()
        assertTrue("Concurrency stress test timed out", doneLatch.await(30, TimeUnit.SECONDS))
        executor.shutdownNow()
        assertTrue("Concurrent storage failures: $failures", failures.isEmpty())

        // Final deletion must leave zero stale plaintext or decrypted contact data
        val finalDelete = LocalDataCleaner.deleteAllPersonalData(
            context = ctx,
            contactStore = store,
            hmacKeyDeleter = { true },
        )
        assertTrue(finalDelete.succeeded)
        val afterDelete = TrustedContactStore(ctx, SecurePrefsCipher(fakeProvider)).loadWithStatus()
        assertEquals(ContactStorageStatus.OK, afterDelete.status)
        assertFalse(afterDelete.contact.isConfigured)
        assertEquals("", afterDelete.contact.name)
        assertEquals("", afterDelete.contact.phone)
    }

    @Test
    fun migrationInterruptionBoundariesPreserveLegacyDataAndRecoverCleanly() {
        val prefs = ctx.getSharedPreferences(TrustedContactStore.PREFS_NAME, Context.MODE_PRIVATE)

        // Case A: Interruption after 1st field encrypt succeeds, 2nd field encrypt fails
        prefs.edit()
            .putString(TrustedContactStore.LEGACY_KEY_NAME, "Kızım Elif")
            .putString(TrustedContactStore.LEGACY_KEY_PHONE, "0533 777 88 99")
            .commit()
        fakeProvider.resetCallCounter()
        fakeProvider.failOnOrCreateCallNumber = 2 // 1st encrypt (name) succeeds, 2nd encrypt (phone) fails

        val midFail = store.loadWithStatus()
        assertEquals(ContactStorageStatus.NEEDS_RECOVERY, midFail.status)
        assertEquals("migration_failed", midFail.failureReason)
        assertFalse(midFail.contact.isConfigured)
        assertTrue("Legacy name must be preserved on mid-migration failure", prefs.contains(TrustedContactStore.LEGACY_KEY_NAME))
        assertTrue("Legacy phone must be preserved on mid-migration failure", prefs.contains(TrustedContactStore.LEGACY_KEY_PHONE))
        assertFalse("Partial encrypted name must not be committed", prefs.contains(TrustedContactStore.KEY_NAME_ENC))

        // Retry after crypto recovers -> completes cleanly with zero data loss
        fakeProvider.resetCallCounter()
        val retried = store.loadWithStatus()
        assertEquals(ContactStorageStatus.OK, retried.status)
        assertEquals("Kızım Elif", retried.contact.name)
        assertEquals("+905337778899", retried.contact.phone)
        assertFalse(prefs.contains(TrustedContactStore.LEGACY_KEY_NAME))
        assertFalse(prefs.contains(TrustedContactStore.LEGACY_KEY_PHONE))

        // Case B: Simulated crash leaving partial encrypted key alongside legacy plaintext keys
        prefs.edit()
            .clear()
            .putString(TrustedContactStore.KEY_NAME_ENC, "v1:partial:corrupt")
            .putString(TrustedContactStore.LEGACY_KEY_NAME, "Oğlum Deniz")
            .putString(TrustedContactStore.LEGACY_KEY_PHONE, "0544 333 22 11")
            .commit()

        // If crypto is still failing, must fail closed without discarding legacy keys
        fakeProvider.failAll = true
        val partialBlocked = store.loadWithStatus()
        assertEquals(ContactStorageStatus.NEEDS_RECOVERY, partialBlocked.status)
        assertFalse(partialBlocked.contact.isConfigured)
        assertTrue(prefs.contains(TrustedContactStore.LEGACY_KEY_NAME))
        assertTrue(prefs.contains(TrustedContactStore.LEGACY_KEY_PHONE))

        // Once crypto recovers, next load completes migration cleanly and purges legacy keys
        fakeProvider.failAll = false
        val partialRecovered = store.loadWithStatus()
        assertEquals(ContactStorageStatus.OK, partialRecovered.status)
        assertEquals("Oğlum Deniz", partialRecovered.contact.name)
        assertEquals("+905443332211", partialRecovered.contact.phone)
        assertFalse(prefs.contains(TrustedContactStore.LEGACY_KEY_NAME))
        assertFalse(prefs.contains(TrustedContactStore.LEGACY_KEY_PHONE))
    }
}
