package com.uyanik.app.call

import android.net.Uri
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

/**
 * Gelen aramayi ENGELLEMEZ; yalnizca rehberde olup olmadigina bakip yerelde isaretler.
 * READ_CALL_LOG kullanilmaz: numara sadece bu servise verilen Call.Details'ten gelir ve hash'lenir.
 */
class UyanikScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        try {
            if (callDetails.callDirection == Call.Details.DIRECTION_INCOMING) {
                val number = callDetails.handle?.schemeSpecificPart
                if (number.isNullOrBlank() || !isInContacts(number)) {
                    CallTracker(this).markUnknownIncoming(number?.let { CallTracker.hashNumber(this, it) })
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
