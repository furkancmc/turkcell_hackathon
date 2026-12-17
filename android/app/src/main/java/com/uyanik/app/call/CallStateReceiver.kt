package com.uyanik.app.call

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.telephony.TelephonyManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.uyanik.app.ui.QuestionActivity

/**
 * PHONE_STATE receiver: drives [CallTracker] / [CallStateMachine] for unknown incoming calls
 * previously verified by [UyanikScreeningService] (protected by BIND_SCREEN_CALL_SERVICE).
 *
 * SEC-H2 defense-in-depth:
 * - Rejects intents without [TelephonyManager.ACTION_PHONE_STATE_CHANGED] or valid `EXTRA_STATE`.
 * - Cross-checks actual OS call state via [TelephonyManager] (when `READ_PHONE_STATE` is granted)
 *   so third-party apps cannot spoof explicit `OFFHOOK` / `IDLE` broadcasts.
 * - Never reads `EXTRA_INCOMING_NUMBER` or call logs.
 */
class CallStateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val extraState = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        if (!matchesSystemCallState(context, extraState)) return

        val tracker = CallTracker(context)
        when (extraState) {
            TelephonyManager.EXTRA_STATE_RINGING -> tracker.onRinging()
            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                val callId = tracker.onAnswered()
                if (callId != null) {
                    OngoingCallGuardReceiver.schedule(
                        context = context,
                        callId = callId,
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

    companion object {
        const val CHANNEL = "uyanik_soru"

        /**
         * Verifies that the broadcast's `EXTRA_STATE` is consistent with [TelephonyManager]'s
         * authoritative OS call state, blocking spoofed explicit intents from third-party apps.
         */
        @Suppress("DEPRECATION")
        internal fun matchesSystemCallState(context: Context, extraState: String): Boolean {
            if (extraState != TelephonyManager.EXTRA_STATE_RINGING &&
                extraState != TelephonyManager.EXTRA_STATE_OFFHOOK &&
                extraState != TelephonyManager.EXTRA_STATE_IDLE
            ) {
                return false
            }
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE)
                != PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
            val tm = context.getSystemService(TelephonyManager::class.java) ?: return false
            val sysState = runCatching { tm.callState }.getOrElse { return false }
            return when (extraState) {
                TelephonyManager.EXTRA_STATE_RINGING -> sysState == TelephonyManager.CALL_STATE_RINGING
                TelephonyManager.EXTRA_STATE_OFFHOOK -> sysState == TelephonyManager.CALL_STATE_OFFHOOK
                TelephonyManager.EXTRA_STATE_IDLE -> sysState == TelephonyManager.CALL_STATE_IDLE
                else -> false
            }
        }
    }
}
