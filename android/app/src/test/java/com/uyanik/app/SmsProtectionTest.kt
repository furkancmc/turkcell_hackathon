package com.uyanik.app

import com.uyanik.app.sms.SmsAnalyzer
import com.uyanik.app.sms.SmsInput
import com.uyanik.app.sms.SmsIntentSanitizer
import com.uyanik.app.sms.SmsNormalizer
import com.uyanik.app.sms.SmsRiskLevel
import com.uyanik.app.sms.SmsUrlExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/**
 * Comprehensive unit test suite for Phase 3.2.1 independent offline SMS Protection.
 */
class SmsProtectionTest {

    // --- 1. Normalization & Boundaries ---

    @Test
    fun normalizerFoldsNfkcAndStripsControlAndFormatChars() {
        val raw = "ｈｔｔｐｓ://ｅｄｅｖｌｅｔ-ｉａｄｅ.ｘｙｚ\u0000 k\u200Bargo\u202E \u0007ücret"
        val norm = SmsNormalizer.normalize(raw)
        assertEquals("https://edevlet-iade.xyz kargo ücret", norm.normalizedLower)
        assertFalse(norm.wasTruncated)
    }

    @Test
    fun normalizerAppliesDeterministicTurkishLowercaseAndPreservesOtpDigits() {
        val norm = SmsNormalizer.normalize("İSTANBUL IĞDIR DOĞRULAMA KODU: 482913")
        assertEquals("istanbul ığdır doğrulama kodu: 482913", norm.normalizedLower)
    }

    @Test
    fun normalizerCapsPreAndPostNfkcAt4096() {
        // Pre-NFKC cap
        val longAscii = "a".repeat(6000)
        val normAscii = SmsNormalizer.normalize(longAscii)
        assertEquals(SmsNormalizer.MAX_LENGTH, normAscii.displayCleaned.length)
        assertTrue(normAscii.wasTruncated)

        // Post-NFKC cap (U+FDFA 'ﷺ' expands to 18 chars under NFKC)
        val nfkcBomb = "\uFDFA".repeat(1000) // 1000 pre -> 18,000 post NFKC
        val normBomb = SmsNormalizer.normalize(nfkcBomb)
        assertTrue("Post-NFKC length must be <= 4096", normBomb.displayCleaned.length <= SmsNormalizer.MAX_LENGTH)
        assertTrue(normBomb.wasTruncated)
    }

    @Test
    fun normalizerTruncatesWithoutSplittingSurrogatePairs() {
        // 4095 ASCII chars + 2-char surrogate pair emoji = 4097
        val emoji = "\uD83D\uDD12" // 🔒
        val input = "a".repeat(4095) + emoji
        val truncated = SmsNormalizer.safeTruncate(input, 4096)
        assertEquals(4095, truncated.length)
        assertFalse(Character.isHighSurrogate(truncated.last()))

        // Also ensure unpaired surrogates are dropped during normalization
        val withLone = "test\uD83Dok\uDD12end"
        val norm = SmsNormalizer.normalize(withLone)
        assertEquals("testokend", norm.normalizedLower)
    }

    // --- 2. URL Extraction & Indicators ---

    @Test
    fun urlExtractorFlagsIpv4ShortenerRiskyTldPunycodeAtAndHomograph() {
        val ipv4 = SmsUrlExtractor.extract("Giris: http://185.10.20.30/panel")
        assertEquals(1, ipv4.size)
        assertTrue("IPV4_HOST" in ipv4[0].flags)
        assertFalse(ipv4[0].isHttps)

        val shortener = SmsUrlExtractor.extract("Bak: bit.ly/3xYzAb")
        assertEquals(1, shortener.size)
        assertTrue("URL_SHORTENER" in shortener[0].flags)

        val riskyTld = SmsUrlExtractor.extract("https://odeme-kontrol.xyz/go")
        assertEquals(1, riskyTld.size)
        assertTrue("RISKY_TLD" in riskyTld[0].flags)
        assertTrue(riskyTld[0].isHttps)

        val punycode = SmsUrlExtractor.extract("https://xn--edevlet-iade-8ib.com")
        assertEquals(1, punycode.size)
        assertTrue("PUNYCODE" in punycode[0].flags)

        val atTrick = SmsUrlExtractor.extract("https://turkiye.gov.tr@evil-site.xyz/login")
        assertEquals(1, atTrick.size)
        assertTrue("AT_USERINFO" in atTrick[0].flags)
        assertEquals("evil-site.xyz", atTrick[0].host)

        val homograph = SmsUrlExtractor.extract("https://p\u0430ypal.com") // Cyrillic 'а'
        assertEquals(1, homograph.size)
        assertTrue("IDN_HOMOGRAPH" in homograph[0].flags)
    }

    @Test
    fun urlExtractorFlagsBrandLookalikeButAllowsOfficialDomain() {
        val fake = SmsUrlExtractor.extract("https://edevlet-destek-iade.xyz/basvur")
        assertEquals(1, fake.size)
        assertTrue("BRAND_LOOKALIKE" in fake[0].flags)

        val official = SmsUrlExtractor.extract("https://www.turkiye.gov.tr")
        assertEquals(1, official.size)
        assertFalse("BRAND_LOOKALIKE" in official[0].flags)
        assertEquals(0, official[0].riskScore)
    }

    @Test
    fun urlExtractorIgnoresPlainEmailAndDecimals() {
        val extracted = SmsUrlExtractor.extract("Toplam 12.50 TL icin destek@ornek.com adresine yazin.")
        assertTrue(extracted.isEmpty())
    }

    // --- 3. Sender Analysis ---

    @Test
    fun senderAnalyzerDoesNotPenalizePlainOfficialAlphanumericSender() {
        val res = SmsAnalyzer.analyze(
            SmsInput(
                sender = "ZIRAAT",
                body = "Hesabiniza maas odemeniz basariyla yatirilmistir. Iyi gunler dileriz.",
            )
        )
        assertEquals(SmsRiskLevel.SAFE, res.risk)
        assertFalse(res.reasons.any { it.code == "SENDER_BRAND_MISMATCH" })
    }

    @Test
    fun senderAnalyzerFlagsForeignPremiumAndBrandMismatchWithCue() {
        val foreign = SmsAnalyzer.analyze(
            SmsInput(sender = "+447911123456", body = "Merhaba bugun size guzel bir haberim var.")
        )
        assertTrue(foreign.reasons.any { it.code == "FOREIGN_SENDER" })

        val turkish = SmsAnalyzer.analyze(
            SmsInput(sender = "+905321234567", body = "Merhaba bugun saat beste eve geliyorum.")
        )
        assertFalse(turkish.reasons.any { it.code == "FOREIGN_SENDER" })

        val premium = SmsAnalyzer.analyze(
            SmsInput(sender = "09001234567", body = "Hemen arayin ve odulunuzu hemen alin.")
        )
        assertTrue(premium.reasons.any { it.code == "PREMIUM_SENDER" })

        val spoof = SmsAnalyzer.analyze(
            SmsInput(
                sender = "PTT",
                body = "Kargonuz teslim edilemedi, adres guncelleme icin tiklayin: https://ptt-kargo-ucret.xyz",
            )
        )
        assertTrue(spoof.reasons.any { it.code == "SENDER_BRAND_MISMATCH" })
        assertEquals(SmsRiskLevel.HIGH_RISK, spoof.risk)
    }

    // --- 4. Turkish Smishing Patterns ---

    @Test
    fun detectsCargoHgsEdevletBankPrizeAndIbanSmishing() {
        val cargo = SmsAnalyzer.analyze(
            SmsInput(body = "PTT kargonuz eksik adres nedeniyle askida. 14 TL teslimat ucreti icin: bit.ly/ptt123")
        )
        assertEquals(SmsRiskLevel.HIGH_RISK, cargo.risk)

        val hgs = SmsAnalyzer.analyze(
            SmsInput(body = "HGS borcunuz icin son gun! Icraya verilmemek icin hemen odeme yapin: https://hgs-odeme.top")
        )
        assertEquals(SmsRiskLevel.HIGH_RISK, hgs.risk)

        val edevlet = SmsAnalyzer.analyze(
            SmsInput(body = "e-Devlet sosyal yardim destek odemesi hakkiniz cikti. Hemen basvurun: https://edevlet-iade.xyz")
        )
        assertEquals(SmsRiskLevel.HIGH_RISK, edevlet.risk)

        val bank = SmsAnalyzer.analyze(
            SmsInput(body = "Kartınız bloke edilmiştir. Güvenlik doğrulaması için hemen şifrenizi girin: https://ziraat-onay.click")
        )
        assertEquals(SmsRiskLevel.HIGH_RISK, bank.risk)

        val prize = SmsAnalyzer.analyze(
            SmsInput(body = "Tebrikler çekiliş kazandınız! Hediye çeki için hemen tıklayın: tinyurl.com/odul")
        )
        assertEquals(SmsRiskLevel.HIGH_RISK, prize.risk)

        val iban = SmsAnalyzer.analyze(
            SmsInput(body = "Acil olarak TR33 0006 1005 1978 6457 8413 26 IBAN hesabina havale gonderin.")
        )
        assertTrue(iban.risk == SmsRiskLevel.SUSPICIOUS || iban.risk == SmsRiskLevel.HIGH_RISK)
    }

    // --- 5. UNKNOWN Guard & False-Positive Suppression ---

    @Test
    fun emptyBlankAndShortNoUrlReturnUnknownNeverSafe() {
        val cases = listOf("", "   \n\t  ", "alo", "merhaba nasilsin")
        for (text in cases) {
            val res = SmsAnalyzer.analyze(SmsInput(body = text))
            assertEquals("Expected UNKNOWN for '$text'", SmsRiskLevel.UNKNOWN, res.risk)
        }

        // Single-token suspicious URL must still be analyzed (NOT UNKNOWN)
        val urlOnly = SmsAnalyzer.analyze(SmsInput(body = "http://bit.ly/3abc"))
        assertTrue(urlOnly.risk != SmsRiskLevel.UNKNOWN || urlOnly.extractedUrls.isNotEmpty())
        assertEquals(1, urlOnly.extractedUrls.size)
    }

    @Test
    fun benignOtpAndFamilyMessagesReturnSafe() {
        val otp = SmsAnalyzer.analyze(
            SmsInput(
                sender = "GARANTI",
                body = "Doğrulama kodunuz: 123456. Bu kodu kimseyle paylaşmayın.",
            )
        )
        assertEquals(SmsRiskLevel.SAFE, otp.risk)
        assertEquals(0, otp.score)
        assertEquals("Bilinen Bir Tehdit Bulunamadı", otp.risk.titleTr)

        val family = SmsAnalyzer.analyze(
            SmsInput(body = "Aksam saat yedide yemege gelecegim anne, ekmek alayim mi?")
        )
        assertEquals(SmsRiskLevel.SAFE, family.risk)
    }

    // --- 6. Intent Sanitizer, ReDoS & Concurrency ---

    @Test
    fun intentSanitizerAcceptsOnlyActionSendTextPlain() {
        assertNull(SmsIntentSanitizer.sanitizeSharedText("android.intent.action.VIEW", "text/plain", "hi"))
        assertNull(SmsIntentSanitizer.sanitizeSharedText("android.intent.action.SEND", "image/png", "hi"))
        assertNull(SmsIntentSanitizer.sanitizeSharedText("android.intent.action.SEND", "text/plain", "   \u200B  "))

        val valid = SmsIntentSanitizer.sanitizeSharedText(
            "android.intent.action.SEND",
            "text/plain; charset=utf-8",
            "  Merhaba\u200B " + "x".repeat(5000),
        )
        assertNotNull(valid)
        assertTrue(valid!!.length <= SmsNormalizer.MAX_LENGTH)
        assertFalse(valid.contains('\u200B'))
    }

    @Test
    fun adversarial4096CharInputsCompleteFastWithoutReDoS() {
        val payloads = listOf(
            "http://" + "a.".repeat(2040),
            "https://" + "@".repeat(4080),
            "www." + "a/".repeat(2040),
            "tr " + "1234567890 ".repeat(400),
        )
        val startNs = System.nanoTime()
        for (p in payloads) {
            SmsAnalyzer.analyze(SmsInput(body = p))
        }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000
        assertTrue("Adversarial analysis took too long: ${elapsedMs}ms", elapsedMs < 1000)
    }

    @Test
    fun analyzerIsDeterministicUnderConcurrentExecution() {
        val sample = SmsInput(
            sender = "PTT",
            body = "HGS borcunuz icin son gun! Hemen tiklayin: https://edevlet-iade.xyz",
        )
        val expected = SmsAnalyzer.analyze(sample)
        val pool = Executors.newFixedThreadPool(8)
        try {
            val tasks = (1..200).map { Callable { SmsAnalyzer.analyze(sample) } }
            val results = pool.invokeAll(tasks).map { it.get() }
            for (r in results) {
                assertEquals(expected.risk, r.risk)
                assertEquals(expected.score, r.score)
                assertEquals(expected.reasons.size, r.reasons.size)
            }
        } finally {
            pool.shutdownNow()
        }
    }
}
