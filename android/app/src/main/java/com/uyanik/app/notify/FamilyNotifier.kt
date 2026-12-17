package com.uyanik.app.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat

/**
 * Yakina bildirim arayuzu.
 * Su an: kullanicinin tek dokunusuyla SMS (IntentFamilyNotifier).
 * Faz 2: otomatik arka plan bildirimi (FCM / BiP) bu arayuzun yeni bir uygulamasi olarak eklenecek.
 */
interface FamilyNotifier {
    /** Kirmizi uyarida yakina hazir mesajli SMS ekranini acar. Yakin tanimli degilse false. */
    fun notifyRedAlert(signals: Set<String>): Boolean

    /** Uzun rehber disi gorusmede kullaniciya "Yakinina haber ver" eylemli bildirim gosterir. */
    fun notifyLongUnknownCall(minutes: Int): Boolean
}

/**
 * Internet ve SEND_SMS izni OLMADAN yakina haber verme: ACTION_SENDTO + smsto: ile kullanicinin
 * kendi SMS uygulamasi hazir mesajla acilir; mesaji kullanici gonderir. Otomatik gonderim yoktur.
 */
class IntentFamilyNotifier(
    private val context: Context,
    private val contacts: TrustedContactStore = TrustedContactStore(context),
) : FamilyNotifier {

    override fun notifyRedAlert(signals: Set<String>): Boolean =
        openHelpSms(FamilyMessage.redAlertBody(signals))

    /**
     * Opens the user's own SMS composer with a pre-filled, strictly generic message body.
     * Uses ACTION_SENDTO + smsto: (zero SEND_SMS or INTERNET permission; zero automatic sending).
     */
    fun openHelpSms(body: String): Boolean {
        val spec = FamilyMessage.smsSpec(contacts.load().phone, body) ?: return false
        return try {
            context.startActivity(spec.toIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: ActivityNotFoundException) {
            false // cihazda SMS uygulamasi yok (tablet vb.)
        }
    }

    override fun notifyLongUnknownCall(minutes: Int): Boolean {
        val contact = contacts.load()
        val spec = FamilyMessage.smsSpec(contact.phone, FamilyMessage.longCallBody(minutes))
        val nm = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(CHANNEL, "Yakınına haber ver", NotificationManager.IMPORTANCE_HIGH).apply {
            // Version 3.5 lock-screen privacy: keep notification content private on locked screens.
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }
        nm.createNotificationChannel(channel)

        // Version 3.5 privacy fix (FamilyNotifier.kt:52): never embed trusted contact name PII
        // in notification text (protects both lock screen and notification listeners).
        val metin = if (spec != null) {
            "Tanımadığınız bir numarayla $minutes dakikadır konuşuyorsunuz. İsterseniz yakınınıza tek dokunuşla haber verin."
        } else {
            "Tanımadığınız bir numarayla $minutes dakikadır konuşuyorsunuz. Uygulamaya bir yakınınızı eklerseniz ona tek dokunuşla haber verebilirsiniz."
        }
        val publicText = "Tanımadığınız bir numarayla $minutes dakikadır konuşuyorsunuz. Ayrıntılar için kilidi açın."
        val publicVersion = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Uyanık — Uzun görüşme")
            .setContentText(publicText)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        val b = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Uyanık — Uzun görüşme")
            .setContentText(metin)
            .setStyle(NotificationCompat.BigTextStyle().bigText(metin))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
            .setAutoCancel(true)
        if (spec != null) {
            val pi = PendingIntent.getActivity(
                context, REQ_SMS, spec.toIntent(),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            // Require device unlock (API 31+) before firing the SMS composer action from lock screen.
            val action = NotificationCompat.Action.Builder(
                android.R.drawable.ic_dialog_email,
                "Yakınına haber ver",
                pi,
            ).setAuthenticationRequired(true).build()
            b.addAction(action).setContentIntent(pi)
        }
        nm.notify(NOTIF_ID, b.build())
        return spec != null
    }

    companion object {
        const val CHANNEL = "uyanik_yakin_haber"
        const val NOTIF_ID = 1003
        private const val REQ_SMS = 3001

        fun SmsIntentSpec.toIntent(): Intent =
            Intent(action, Uri.parse(uri)).putExtra(SmsIntentSpec.EXTRA_SMS_BODY, body)
    }
}
