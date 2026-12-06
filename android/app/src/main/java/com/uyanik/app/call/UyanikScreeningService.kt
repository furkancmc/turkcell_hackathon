package com.uyanik.app.call

import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService
import androidx.core.content.ContextCompat

/**
 * Gelen aramayi ENGELLEMEZ; yalnizca rehberde ve yerel guvenli listede olup olmadigina bakip isaretler.
 * READ_CALL_LOG kullanilmaz: numara sadece bu servise verilen Call.Details'ten gelir ve tuzlu hash'lenir.
 */
class UyanikScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        try {
            if (callDetails.callDirection == Call.Details.DIRECTION_INCOMING) {
                val number = callDetails.handle?.schemeSpecificPart
                val tracker = CallTracker(this)
                if (number.isNullOrBlank()) {
                    tracker.markUnknownIncoming(null)
                } else if (!isInContacts(number)) {
                    val hash = CallTracker.hashNumber(this, number)
                    if (!tracker.isSafeHash(hash)) {
                        tracker.markUnknownIncoming(hash)
                    }
                }
            }
        } finally {
            respondToCall(callDetails, CallResponse.Builder().build()) // her zaman aramaya izin ver
        }
    }

    private fun isInContacts(number: String): Boolean {
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) return false // izin yoksa guvenli taraf: bilinmeyen say
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)?.use {
            return it.count > 0
        }
        return false
    }
}
