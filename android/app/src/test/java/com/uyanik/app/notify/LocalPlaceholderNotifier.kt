package com.uyanik.app.notify

/** YALNIZCA TESTLER ICIN: cagrilari bellekte kaydeder, hicbir sey gondermez. Uretimde IntentFamilyNotifier kullanilir. */
class LocalPlaceholderNotifier(private val contactConfigured: Boolean = true) : FamilyNotifier {
    val redAlerts = mutableListOf<Set<String>>()
    val longCalls = mutableListOf<Int>()

    override fun notifyRedAlert(signals: Set<String>): Boolean {
        redAlerts += signals
        return contactConfigured
    }

    override fun notifyLongUnknownCall(minutes: Int): Boolean {
        longCalls += minutes
        return contactConfigured
    }
}
