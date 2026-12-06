package com.uyanik.app.call

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import androidx.core.app.NotificationCompat
import com.uyanik.app.ui.QuestionActivity

/**
 * PHONE_STATE: OFFHOOK->IDLE suresini olcer.
 * - OFFHOOK: rehber disi aramaysa gorusme ici "hatta tutma" zamanlayicisini (4 dk / 6 dk) kurar.
 * - IDLE   : zamanlayiciyi iptal eder; sure >= minSeconds ise cagri sonrasi soru ekranini acar.
 */
class CallStateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val tracker = CallTracker(context)
        when (intent.getStringExtra(TelephonyManager.EXTRA_STATE)) {
            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                if (tracker.onAnswered()) {
                    OngoingCallGuardReceiver.schedule(
                        context,
                        warnSeconds = tracker.ongoingWarnSeconds,
                        familySeconds = tracker.ongoingFamilySeconds,
                    )
                }
            }
            TelephonyManager.EXTRA_STATE_IDLE -> {
                OngoingCallGuardReceiver.cancel(context)
                if (tracker.onEnded()) showQuestion(context)
            }
        }
    }

    /** Android 10+ arka plandan dogrudan Activity baslatmayi engeller: tam ekran bildirim kullanilir. */
    private fun showQuestion(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Görüşme sonrası kontrol", NotificationManager.IMPORTANCE_HIGH)
        )
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, QuestionActivity::class.java)
                .putExtra(QuestionActivity.EXTRA_POST_CALL, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Uyanık — Güvende misiniz?")
            .setContentText("Tanımadığınız numarayla uzun konuştunuz. Kontrol etmek için dokunun.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setAutoCancel(true)
            .setContentIntent(open)
            .setFullScreenIntent(open, true)
            .build()
        nm.notify(1001, n)
    }

    companion object { const val CHANNEL = "uyanik_soru" }
}
