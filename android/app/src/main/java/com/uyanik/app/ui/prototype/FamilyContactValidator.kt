package com.uyanik.app.ui.prototype

import com.uyanik.app.notify.FamilyMessage
import com.uyanik.app.notify.TrustedContact

/**
 * Pure, unit-testable helper for masking phone numbers and validating trusted-contact forms.
 * Extracted from FamilyScreen.kt (Version 4.1 — WS4). Never logs names or phone numbers.
 */
object FamilyContactValidator {
    data class ValidationResult(
        val isValid: Boolean,
        val normalizedPhone: String? = null,
        val errorMessage: String? = null,
    )

    /** Masks middle digits of a normalized Turkish E.164 number (+90 532 ••• 45 67) to limit exposure. */
    fun maskPhoneNumber(rawPhone: String): String {
        val norm = FamilyMessage.normalizePhone(rawPhone) ?: return "••••••••••"
        val area = norm.substring(3, 6)
        val last4a = norm.substring(9, 11)
        val last4b = norm.substring(11, 13)
        return "+90 $area ••• $last4a $last4b"
    }

    fun validate(
        rawName: String,
        rawPhone: String,
        existingContact: TrustedContact?,
        isEditing: Boolean,
    ): ValidationResult {
        val cleanName = rawName.trim()
        if (cleanName.isEmpty()) {
            return ValidationResult(false, errorMessage = "Lütfen yakınınızın adını ve soyadını yazın.")
        }
        val normalized = FamilyMessage.normalizePhone(rawPhone)
            ?: return ValidationResult(
                false,
                errorMessage = "Geçerli bir Türkiye telefon numarası girin (ör. 05XX XXX XX XX).",
            )
        val existingNorm = existingContact?.takeIf { it.isConfigured }?.let {
            FamilyMessage.normalizePhone(it.phone)
        }
        if (!isEditing && existingNorm != null && existingNorm == normalized) {
            return ValidationResult(
                false,
                errorMessage = "Bu telefon numarası zaten güvenilir yakın olarak kayıtlı.",
            )
        }
        return ValidationResult(true, normalizedPhone = normalized)
    }
}
