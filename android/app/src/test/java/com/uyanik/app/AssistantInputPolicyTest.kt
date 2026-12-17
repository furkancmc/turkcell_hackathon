package com.uyanik.app

import com.uyanik.app.ui.prototype.AssistantInputPolicy
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests verifying that AssistantInputPolicy prevents unsupported URL/SMS inputs and
 * low-information short inputs ("alo", "duyamıyorum") from invoking the phone-call classifier.
 */
class AssistantInputPolicyTest {

    @Test
    fun blankAndPunctuationInputsAreRejectedAsUnusable() {
        assertEquals(AssistantInputPolicy.Decision.Unusable, AssistantInputPolicy.evaluate(""))
        assertEquals(AssistantInputPolicy.Decision.Unusable, AssistantInputPolicy.evaluate("   \t\n "))
        assertEquals(AssistantInputPolicy.Decision.Unusable, AssistantInputPolicy.evaluate("...?!"))
    }

    @Test
    fun shortLowInfoInputsDoNotReachCallClassifier() {
        assertEquals(AssistantInputPolicy.Decision.TooShort, AssistantInputPolicy.evaluate("alo"))
        assertEquals(AssistantInputPolicy.Decision.TooShort, AssistantInputPolicy.evaluate("duyamıyorum"))
        assertEquals(AssistantInputPolicy.Decision.TooShort, AssistantInputPolicy.evaluate("merhaba kimsiniz"))
    }

    @Test
    fun smsOrUrlInputsAreBlockedFromCallClassifier() {
        assertEquals(
            AssistantInputPolicy.Decision.UnsupportedUrlOrSms,
            AssistantInputPolicy.evaluate("Kargonuz teslim edilemedi http://bit.ly/3xFake"),
        )
        assertEquals(
            AssistantInputPolicy.Decision.UnsupportedUrlOrSms,
            AssistantInputPolicy.evaluate("HGS borcunuz için https://hgs-odeme.xyz adresine girin"),
        )
    }

    @Test
    fun validTurkishCallNarrativesPassThroughToCallClassifier() {
        assertEquals(
            AssistantInputPolicy.Decision.AllowCallClassifier,
            AssistantInputPolicy.evaluate("Benden para istediler."),
        )
        assertEquals(
            AssistantInputPolicy.Decision.AllowCallClassifier,
            AssistantInputPolicy.evaluate("Kendini savcı olarak tanıttı ve kimseye söyleme dedi."),
        )
    }
}
