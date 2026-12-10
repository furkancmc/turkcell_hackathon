package com.uyanik.app.notify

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

    override fun notifyRedAlert(signals: Set<String>): Boolean {
        val spec = FamilyMessage.smsSpec(contacts.load().phone, FamilyMessage.redAlertBody(signals)) ?: return false
        return try {
            context.startActivity(spec.toIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: ActivityNotFoundException) {
            false // cihazda SMS uygulamasi yok (tablet vb.)
        }
    }

    override fun notifyLongUnknownCall(minutes: Int): Boolean {
        val contact = contacts.load()
        val spec = FamilyMessage.smsSpec(contact.phone, FamilyMessage.longCallBody(minutes))
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Yakınına haber ver", NotificationManager.IMPORTANCE_HIGH)
        )
        val metin = if (spec != null) {
            "Tanımadığınız bir numarayla $minutes dakikadır konuşuyorsunuz. İsterseniz ${contact.name.ifBlank { "yakınınıza" }} tek dokunuşla haber verin."
        } else {
            "Tanımadığınız bir numarayla $minutes dakikadır konuşuyorsunuz. Uygulamaya bir yakınınızı eklerseniz ona tek dokunuşla haber verebilirsiniz."
        }
        val b = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Uyanık — Uzun görüşme")
            .setContentText(metin)
            .setStyle(NotificationCompat.BigTextStyle().bigText(metin))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
        if (spec != null) {
            val pi = PendingIntent.getActivity(
                context, REQ_SMS, spec.toIntent(),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            b.addAction(android.R.drawable.ic_dialog_email, "Yakınına haber ver", pi).setContentIntent(pi)
        }
        nm.notify(NOTIF_ID, b.build())
        return spec != null
    }

    companion object {
        private const val CHANNEL = "uyanik_yakin_haber"
        private const val NOTIF_ID = 1003
        private const val REQ_SMS = 3001

        fun SmsIntentSpec.toIntent(): Intent =
            Intent(action, Uri.parse(uri)).putExtra(SmsIntentSpec.EXTRA_SMS_BODY, body)
    }
}
