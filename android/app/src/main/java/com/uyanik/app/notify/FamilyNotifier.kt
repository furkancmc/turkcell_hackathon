package com.uyanik.app.notify

import android.content.Context
import android.util.Log

/** Yakina bildirim arayuzu. Firebase (FCM) kurulunca bu arayuzun yeni bir uygulamasi yazilir. */
interface FamilyNotifier {
    fun notifyRedAlert(signals: Set<String>)
    fun notifyLongUnknownCall(minutes: Int)
}

/** YER TUTUCU: yalnizca yerelde log yazar ve kuyruga ekler; hicbir sey AG UZERINDEN gonderilmez. */
class LocalPlaceholderNotifier(private val context: Context) : FamilyNotifier {
    override fun notifyRedAlert(signals: Set<String>) {
        Log.i("Uyanik", "[YER TUTUCU] Yakina KIRMIZI uyari gonderilecekti: $signals")
        context.getSharedPreferences("uyanik_yakin", Context.MODE_PRIVATE).edit()
            .putLong("son_kirmizi_zamani", System.currentTimeMillis()).apply()
    }

    override fun notifyLongUnknownCall(minutes: Int) {
        Log.i("Uyanik", "[YER TUTUCU] Rehber disi gorusme $minutes dk'yi gecti; yakina sessiz bilgi gonderilecekti.")
        context.getSharedPreferences("uyanik_yakin", Context.MODE_PRIVATE).edit()
            .putLong("son_uzun_arama_zamani", System.currentTimeMillis()).apply()
    }
}
