package com.uyanik.app.notify

import android.content.Context

/** Guvenilir yakin bilgilerini YALNIZCA cihaz icinde (SharedPreferences) saklar. */
data class TrustedContact(val name: String, val phone: String) {
    val isConfigured: Boolean get() = name.isNotBlank() && phone.isNotBlank()
}

class TrustedContactStore(context: Context) {
    private val p = context.applicationContext.getSharedPreferences("uyanik_yakin", Context.MODE_PRIVATE)

    fun load(): TrustedContact = TrustedContact(
        name = p.getString("yakin_ad", "") ?: "",
        phone = p.getString("yakin_tel", "") ?: "",
    )

    fun save(name: String, phone: String) {
        p.edit()
            .putString("yakin_ad", name.trim())
            .putString("yakin_tel", phone.trim())
            .apply()
    }
}
