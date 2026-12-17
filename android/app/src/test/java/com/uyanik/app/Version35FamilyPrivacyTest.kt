package com.uyanik.app

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import com.uyanik.app.notify.FamilyMessage
import com.uyanik.app.notify.IntentFamilyNotifier
import com.uyanik.app.notify.TrustedContactStore
import com.uyanik.app.ui.prototype.familyHelpFaqReply
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File

/**
 * Version 3.5 Family & Connected Protection security and privacy regression tests.
 * Validates the FamilyNotifier.kt:52 lock-screen PII remediation, generic help body,
 * and Assistant FAQ isolation from TrustedContactStore.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Version35FamilyPrivacyTest {

    @Test
    fun longUnknownCallNotificationIsPrivateHasPublicVersionAndRedactsContactNameAndPhone() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val secretName = "Ayşe Yıldırım Secret"
        val secretPhone = "05321234567"

        // Use a store backed by an in-memory stub/save if Keystore unavailable in Robolectric:
        val store = TrustedContactStore(ctx)
        val saved = store.save(secretName, "+905321234567")

        val notifier = IntentFamilyNotifier(ctx, store)
        notifier.notifyLongUnknownCall(minutes = 7)

        val nm = ctx.getSystemService(NotificationManager::class.java)
        val shadowNm = Shadows.shadowOf(nm)
        val channel = nm.getNotificationChannel(IntentFamilyNotifier.CHANNEL)
        assertNotNull("Notification channel must exist", channel)
        assertEquals(Notification.VISIBILITY_PRIVATE, channel.lockscreenVisibility)

        val notif = shadowNm.getNotification(IntentFamilyNotifier.NOTIF_ID)
        assertNotNull("Notification must be posted", notif)
        assertEquals(NotificationCompat.VISIBILITY_PRIVATE, notif.visibility)
        assertNotNull("Public fallback notification must be set", notif.publicVersion)

        val text = notif.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = notif.extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val pubText = notif.publicVersion.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val combined = "$text $bigText $pubText"

        assertFalse("Contact name must never appear in notification", combined.contains(secretName))
        assertFalse("Contact first name must never appear in notification", combined.contains("Ayşe"))
        assertFalse("Phone number must never appear in notification", combined.contains("5321234567"))
        assertFalse("Phone number must never appear in notification", combined.contains(secretPhone))
        assertTrue("Notification must still explain duration", combined.contains("7"))

        if (saved && notif.actions != null && notif.actions.isNotEmpty()) {
            val action = notif.actions[0]
            assertTrue("Lock-screen SMS quick action must require authentication", action.isAuthenticationRequired)
        }
    }

    @Test
    fun familyNotifierSourceDoesNotInterpolateContactNameIntoNotification() {
        val src = File("src/main/java/com/uyanik/app/notify/FamilyNotifier.kt").readText()
        assertFalse("contact.name must not be interpolated into notification text", src.contains("contact.name"))
        assertTrue(src.contains("VISIBILITY_PRIVATE"))
        assertTrue(src.contains("setPublicVersion"))
        assertTrue(src.contains("setAuthenticationRequired(true)"))
    }

    @Test
    fun helpRequestBodyIsGenericAndContainsNoRawContentOrLocation() {
        val generic = FamilyMessage.helpRequestBody()
        assertTrue(generic.contains("Uyanık:"))
        assertTrue(generic.contains("yardım"))
        assertFalse(generic.contains("http"))

        val withCtx = FamilyMessage.helpRequestBody("Mesaj Kontrolü", "Yüksek Risk Tespit Edildi")
        assertTrue(withCtx.contains("Mesaj Kontrolü"))
        assertTrue(withCtx.contains("Yüksek Risk Tespit Edildi"))
        assertFalse(withCtx.contains("http"))
    }

    @Test
    fun assistantScreenNeverAccessesTrustedContactStoreAndAnswersFamilyFaq() {
        val code = File("src/main/java/com/uyanik/app/ui/prototype/AssistantScreen.kt")
            .readLines()
            .filterNot { it.trimStart().startsWith("//") || it.trimStart().startsWith("*") }
            .joinToString("\n")
        assertFalse("Assistant must never import or reference TrustedContactStore", code.contains("TrustedContactStore"))

        assertNotNull(familyHelpFaqReply("Güvenilir yakın nasıl eklenir?"))
        assertTrue(familyHelpFaqReply("Yakınımı silmek istiyorum")!!.contains("düzenlemek veya silmek"))
        val shareReply = familyHelpFaqReply("Yardım isteyince ne paylaşılır?")!!
        assertTrue(shareReply.contains("SMS uygulaması açılır"))
        val asciiShareReply = familyHelpFaqReply("Guvenilir yakin ne paylasilir")!!
        assertTrue("ASCII 'paylasilir' must not false-match 'sil'", asciiShareReply.contains("SMS uygulaması açılır"))
        assertNull(familyHelpFaqReply("Kendini savcı olarak tanıtan biri aradı"))
    }
}
