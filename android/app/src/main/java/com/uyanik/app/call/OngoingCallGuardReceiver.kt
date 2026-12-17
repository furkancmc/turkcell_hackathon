package com.uyanik.app.call

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.uyanik.app.notify.IntentFamilyNotifier

/**
 * Katman 1 — Gorusme ici "hatta tutma" korumasi (cagri SESI DINLENMEDEN; yalnizca sure ve rehber bilgisi).
 *
 * Uses monotonic [AlarmManager.ELAPSED_REALTIME_WAKEUP] and validates [EXTRA_CALL_ID] against the
 * active [CallTracker] session so stale alarms can never trigger for a different call.
 */
class OngoingCallGuardReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != ACTION_WARN && action != ACTION_FAMILY) return
        val callId = intent.getStringExtra(EXTRA_CALL_ID)
        val tracker = CallTracker(context)
        if (!tracker.isCallActive(callId)) return
        val minutes = maxOf(1, tracker.activeCallElapsedSeconds() / 60)

        when (action) {
            ACTION_WARN -> showCalmReminder(context, minutes)
            ACTION_FAMILY -> IntentFamilyNotifier(context).notifyLongUnknownCall(minutes)
        }
    }

    private fun showCalmReminder(context: Context, minutes: Int) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Uzun görüşme hatırlatması", NotificationManager.IMPORTANCE_HIGH)
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Uyanık — Kısa Hatırlatma")
            .setContentText("Tanımadığınız numarayla $minutes dakikadır konuşuyorsunuz. Polis, savcı veya banka para/şifre istemez.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Tanımadığınız bir numarayla $minutes dakikadır konuşuyorsunuz. " +
                        "Polis, savcı ya da banka görevlileri sizden asla para, altın veya şifre istemez."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIF_ID, n)
    }

    companion object {
        const val ACTION_WARN = "com.uyanik.app.ACTION_ONGOING_WARN"
        const val ACTION_FAMILY = "com.uyanik.app.ACTION_ONGOING_FAMILY"
        const val EXTRA_CALL_ID = "extra_call_id"
        private const val CHANNEL = "uyanik_gorusme_ici"
        private const val NOTIF_ID = 1002

        private fun pending(context: Context, action: String, reqCode: Int, callId: String? = null): PendingIntent {
            val intent = Intent(context, OngoingCallGuardReceiver::class.java).setAction(action)
            if (callId != null) intent.putExtra(EXTRA_CALL_ID, callId)
            return PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        }

        fun schedule(context: Context, callId: String, warnSeconds: Int, familySeconds: Int) {
            val am = context.getSystemService(AlarmManager::class.java)
            val nowElapsed = SystemClock.elapsedRealtime()
            am.set(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                nowElapsed + warnSeconds * 1000L,
                pending(context, ACTION_WARN, 2001, callId),
            )
            am.set(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                nowElapsed + familySeconds * 1000L,
                pending(context, ACTION_FAMILY, 2002, callId),
            )
        }

        fun cancel(context: Context) {
            val am = context.getSystemService(AlarmManager::class.java)
            am.cancel(pending(context, ACTION_WARN, 2001))
            am.cancel(pending(context, ACTION_FAMILY, 2002))
            context.getSystemService(NotificationManager::class.java).cancel(NOTIF_ID)
        }
    }
}
