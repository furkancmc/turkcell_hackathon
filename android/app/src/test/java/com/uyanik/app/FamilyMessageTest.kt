package com.uyanik.app

import com.uyanik.app.notify.FamilyMessage
import com.uyanik.app.notify.LocalPlaceholderNotifier
import com.uyanik.app.notify.SmsIntentSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FamilyMessageTest {

    // --- numara bicimleme: hedef E.164 (+90XXXXXXXXXX) ---

    @Test
    fun yaygin_turk_cep_yazimlari_ayni_bicime_iner() {
        val beklenen = "+905321234567"
        for (girdi in listOf(
            "0532 123 45 67",
            "05321234567",
            "5321234567",
            "+90 (532) 123-45-67",
            "+905321234567",
            "905321234567",
            "00905321234567",
            "  0532-123-45-67  ",
        )) {
            assertEquals("girdi: '$girdi'", beklenen, FamilyMessage.normalizePhone(girdi))
        }
    }

    @Test
    fun sabit_hat_da_kabul_edilir() {
        assertEquals("+902121234567", FamilyMessage.normalizePhone("0212 123 45 67"))
    }

    @Test
    fun gecersiz_numaralar_null_doner() {
        for (girdi in listOf("", "   ", "abc", "123", "0532 123", "+1 415 555 0100", "053212345678")) {
            assertNull("girdi: '$girdi'", FamilyMessage.normalizePhone(girdi))
        }
    }

    // --- intent tarifi ---

    @Test
    fun kirmizi_uyari_smsto_intenti_olusur() {
        val spec = FamilyMessage.smsSpec("0532 123 45 67", FamilyMessage.redAlertBody(setOf("para_altin_talebi", "resmi_kimlik_iddiasi")))
        requireNotNull(spec)
        assertEquals(SmsIntentSpec.ACTION_SENDTO, spec.action)
        assertEquals("smsto:+905321234567", spec.uri)
        // sinyaller sabit sirayla (resmi kimlik once) ve en fazla iki tane
        assertEquals(
            "Uyanık: Şüpheli bir arama aldım (resmi kimlik iddiası + para/altın talebi). Lütfen beni hemen ara.",
            spec.body,
        )
    }

    @Test
    fun gecersiz_numarada_intent_olusmaz() {
        assertNull(FamilyMessage.smsSpec("", FamilyMessage.redAlertBody(emptySet())))
    }

    @Test
    fun mesaj_govdeleri_kisa_ve_sinyalsiz_durumda_parantezsiz() {
        assertEquals("Uyanık: Şüpheli bir arama aldım. Lütfen beni hemen ara.", FamilyMessage.redAlertBody(emptySet()))
        val uc = FamilyMessage.redAlertBody(setOf("tehdit_aciliyet", "sifre_bilgi_talebi", "gizlilik_telkini"))
        assertTrue(uc.length <= 160) // tek SMS
        assertEquals(
            "Uyanık: Tanımadığım bir numarayla 6 dakikadır konuşuyorum. Lütfen beni ara.",
            FamilyMessage.longCallBody(6),
        )
    }

    // --- test sahtesi ---

    @Test
    fun yer_tutucu_yalnizca_kaydeder() {
        val n = LocalPlaceholderNotifier(contactConfigured = false)
        assertFalse(n.notifyRedAlert(setOf("para_altin_talebi")))
        n.notifyLongUnknownCall(6)
        assertEquals(listOf(setOf("para_altin_talebi")), n.redAlerts)
        assertEquals(listOf(6), n.longCalls)
    }
}
