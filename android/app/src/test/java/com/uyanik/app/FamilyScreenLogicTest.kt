package com.uyanik.app

import com.uyanik.app.notify.TrustedContact
import com.uyanik.app.ui.prototype.FamilyContactValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for Phase 3.1 Family screen validation and phone-masking logic.
 * Uses strictly synthetic test contacts only.
 */
class FamilyScreenLogicTest {

    @Test
    fun maskPhoneNumberHidesMiddleDigitsWhileKeepingLastFour() {
        assertEquals("+90 532 ••• 00 01", FamilyContactValidator.maskPhoneNumber("0532 100 00 01"))
        assertEquals("+90 532 ••• 00 01", FamilyContactValidator.maskPhoneNumber("+905321000001"))
        assertEquals("••••••••••", FamilyContactValidator.maskPhoneNumber("invalid"))
    }

    @Test
    fun blankNameAndInvalidOrPremiumPhonesAreRejectedWithTurkishMessages() {
        val blankName = FamilyContactValidator.validate("   ", "0532 100 00 01", null, isEditing = false)
        assertFalse(blankName.isValid)
        assertNotNull(blankName.errorMessage)

        val premium = FamilyContactValidator.validate("Ayşe Yılmaz", "0900 100 00 01", null, isEditing = false)
        assertFalse(premium.isValid)
        assertNotNull(premium.errorMessage)

        val foreign = FamilyContactValidator.validate("Ayşe Yılmaz", "+1 415 555 0100", null, isEditing = false)
        assertFalse(foreign.isValid)
        assertNotNull(foreign.errorMessage)
    }

    @Test
    fun duplicateContactIsBlockedOnAddButAllowedOnEdit() {
        val existing = TrustedContact("Ayşe Yılmaz", "+905321000001")

        val dupAdd = FamilyContactValidator.validate("Yeni Ad", "0532 100 00 01", existing, isEditing = false)
        assertFalse("Duplicate phone must be rejected when adding", dupAdd.isValid)
        assertTrue(dupAdd.errorMessage!!.contains("zaten"))

        val validEdit = FamilyContactValidator.validate("Ayşe Yılmaz Güncel", "0532 100 00 01", existing, isEditing = true)
        assertTrue("Editing existing contact with same phone must succeed", validEdit.isValid)
        assertEquals("+905321000001", validEdit.normalizedPhone)
        assertNull(validEdit.errorMessage)
    }

    @Test
    fun validNewContactNormalizesToE164() {
        val res = FamilyContactValidator.validate("  Ayşe Yılmaz  ", "0532 100 00 01", null, isEditing = false)
        assertTrue(res.isValid)
        assertEquals("+905321000001", res.normalizedPhone)
        assertNull(res.errorMessage)
    }
}
