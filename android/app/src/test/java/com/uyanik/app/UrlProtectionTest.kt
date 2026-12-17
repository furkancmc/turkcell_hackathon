package com.uyanik.app

import com.uyanik.app.sms.SmsUrlExtractor
import com.uyanik.app.url.DomainAnalyzer
import com.uyanik.app.url.UrlAnalyzer
import com.uyanik.app.url.UrlNormalizer
import com.uyanik.app.url.UrlRiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/**
 * Comprehensive unit test suite for Phase 3.2.2 independent offline URL Protection engine.
 */
class UrlProtectionTest {

    @Test
    fun validHttpAndHttpsUrlsAreAnalyzedCorrectly() {
        val https = UrlAnalyzer.analyze("https://www.turkiye.gov.tr/iletisim")
        assertEquals(UrlRiskLevel.SAFE, https.risk)
        assertTrue(https.isHttps)
        assertEquals("https", https.scheme)
        assertEquals("www.turkiye.gov.tr", https.normalizedHost)
        assertEquals("Bilinen Bir Tehdit Bulunamadı", https.risk.titleTr)

        val http = UrlAnalyzer.analyze("http://example.org/hakkimizda")
        assertEquals(UrlRiskLevel.SAFE, http.risk)
        assertFalse(http.isHttps)
        assertEquals("http", http.scheme)
        assertEquals("example.org", http.normalizedHost)
    }

    @Test
    fun malformedAndEmptyUrlsReturnUnknownNeverSafe() {
        val malformed = listOf(
            null,
            "",
            "   ",
            "http://",
            "https://",
            "http:example.com",
            "not a url at all",
            "https://exa mple.com/login",
            "https://example.com:99999",
            "https://example.com:abc",
            "https://[::1/bad",
            "https://..example.com",
            "https://-bad.com",
            "user@example.com", // ambiguous email without scheme/path
            "mailto:test@example.com",
            "ftp://files.example.com/a.txt",
        )
        for (raw in malformed) {
            val res = UrlAnalyzer.analyze(raw)
            assertEquals("Expected UNKNOWN for '$raw'", UrlRiskLevel.UNKNOWN, res.risk)
            assertTrue("Expected isMalformed=true for '$raw'", res.isMalformed)
        }
    }

    @Test
    fun dangerousSchemesReturnHighRisk() {
        for (raw in listOf("javascript:alert(1)", "data:text/html,<script>alert(1)</script>", "file:///etc/hosts", "intent://scan/#Intent;end")) {
            val res = UrlAnalyzer.analyze(raw)
            assertEquals("Expected HIGH_RISK for '$raw'", UrlRiskLevel.HIGH_RISK, res.risk)
            assertTrue(res.indicators.any { it.code == "DANGEROUS_SCHEME" })
        }
    }

    @Test
    fun unicodeAndPunycodeAndHomographDetection() {
        // Legitimate Turkish Unicode domain -> Punycode normalized, NOT flagged as non-Latin homograph
        val turkish = UrlAnalyzer.analyze("https://türkiye-örnek.com")
        assertTrue(turkish.normalizedHost.startsWith("xn--"))
        assertTrue(turkish.indicators.any { it.code == "PUNYCODE_IDN" })
        assertFalse(turkish.indicators.any { it.code == "HOMOGRAPH_SCRIPT" })

        // Explicit Punycode + Cyrillic homograph: "pаypal.com" (Cyrillic 'а' U+0430)
        val homograph = UrlAnalyzer.analyze("https://p\u0430ypal.com/login")
        assertTrue(homograph.normalizedHost.startsWith("xn--"))
        assertTrue(homograph.indicators.any { it.code == "PUNYCODE_IDN" })
        assertTrue(homograph.indicators.any { it.code == "HOMOGRAPH_SCRIPT" })
        assertEquals(UrlRiskLevel.HIGH_RISK, homograph.risk)
    }

    @Test
    fun ipBasedHostsIpv4Ipv6DecimalHex() {
        val ipv4 = UrlAnalyzer.analyze("http://185.10.20.30/panel")
        assertTrue(ipv4.indicators.any { it.code == "IP_HOST" })
        assertEquals(UrlRiskLevel.SUSPICIOUS, ipv4.risk) // single indicator stays SUSPICIOUS

        val ipv4Login = UrlAnalyzer.analyze("http://185.10.20.30/login/banka")
        assertEquals(UrlRiskLevel.HIGH_RISK, ipv4Login.risk)

        val ipv6 = UrlAnalyzer.analyze("http://[2001:db8::1]:8080/giris")
        assertTrue(ipv6.indicators.any { it.code == "IP_HOST" })
        assertTrue(ipv6.indicators.any { it.code == "NON_STANDARD_PORT" })
        assertEquals(UrlRiskLevel.HIGH_RISK, ipv6.risk)

        val decIp = UrlAnalyzer.analyze("http://2130706433/login")
        assertTrue(decIp.indicators.any { it.code == "IP_HOST" })

        val hexIp = UrlAnalyzer.analyze("http://0x7f000001/login")
        assertTrue(hexIp.indicators.any { it.code == "IP_HOST" })

        val octalIp = UrlAnalyzer.analyze("http://0177.0.0.1/login")
        assertTrue(octalIp.indicators.any { it.code == "IP_HOST" })

        val mixedIp = UrlAnalyzer.analyze("http://0x7f.1/login")
        assertTrue(mixedIp.indicators.any { it.code == "IP_HOST" })
    }

    @Test
    fun urlShortenerIsSuspiciousWithHiddenDestination() {
        val short = UrlAnalyzer.analyze("https://bit.ly/3xYzAb")
        assertEquals(UrlRiskLevel.SUSPICIOUS, short.risk)
        assertTrue(short.indicators.any { it.code == "URL_SHORTENER" })
        assertTrue(short.isHttps)
    }

    @Test
    fun suspiciousSubdomainsAndExcessiveDepth() {
        val sub = UrlAnalyzer.analyze("https://ziraat.com.tr.evil-domain.com/giris")
        assertTrue(sub.indicators.any { it.code == "SUSPICIOUS_SUBDOMAIN" })
        assertTrue(sub.indicators.any { it.code == "CREDENTIAL_LURE" })
        assertEquals(UrlRiskLevel.HIGH_RISK, sub.risk)

        val deep = UrlAnalyzer.analyze("https://a.b.c.d.example.org/login")
        assertTrue(deep.indicators.any { it.code == "EXCESSIVE_SUBDOMAINS" })
        assertTrue(deep.indicators.any { it.code == "CREDENTIAL_LURE" })
    }

    @Test
    fun bankingPaymentAndCredentialLuresAndExtensions() {
        val bank = UrlAnalyzer.analyze("https://edevlet-iade-kontrol.xyz/odeme/giris")
        assertTrue(bank.indicators.any { it.code == "BRAND_IMPERSONATION" })
        assertTrue(bank.indicators.any { it.code == "RISKY_TLD" })
        assertTrue(bank.indicators.any { it.code == "BANKING_PAYMENT_LURE" })
        assertTrue(bank.indicators.any { it.code == "CREDENTIAL_LURE" })
        assertEquals(UrlRiskLevel.HIGH_RISK, bank.risk)

        val apk = UrlAnalyzer.analyze("https://kargo-takip.top/uygulama.apk")
        assertTrue(apk.indicators.any { it.code == "SUSPICIOUS_EXTENSION" })
        assertEquals(UrlRiskLevel.HIGH_RISK, apk.risk)

        val pathBrand = UrlAnalyzer.analyze("https://random-host.net/halkbank/sifre")
        assertTrue(pathBrand.indicators.any { it.code == "MISLEADING_PATH" })
        // Brand in path (20) + banking keyword (20) + credential lure (20) = 60 -> HIGH_RISK
        assertEquals(UrlRiskLevel.HIGH_RISK, pathBrand.risk)
    }

    @Test
    fun obfuscationAtUserInfoPortsTrailingDotControlCharsAndEncoding() {
        val at = UrlAnalyzer.analyze("https://turkiye.gov.tr@evil-site.xyz/giris")
        assertTrue(at.indicators.any { it.code == "AT_USERINFO" })
        assertEquals("evil-site.xyz", at.normalizedHost)
        assertEquals(UrlRiskLevel.HIGH_RISK, at.risk)

        val port = UrlAnalyzer.analyze("https://example.org:8443/login")
        assertTrue(port.indicators.any { it.code == "NON_STANDARD_PORT" })
        assertEquals(UrlRiskLevel.SUSPICIOUS, port.risk)

        val stdPort = UrlAnalyzer.analyze("https://example.org:443/")
        assertFalse(stdPort.indicators.any { it.code == "NON_STANDARD_PORT" })

        val dot = UrlAnalyzer.analyze("https://EXAMPLE.ORG./")
        assertEquals("example.org", dot.normalizedHost)
        assertTrue(dot.indicators.any { it.code == "TRAILING_DOT" })

        val ctrl = UrlAnalyzer.analyze("https://example.org/\u200Blogin")
        assertTrue(ctrl.indicators.any { it.code == "CONTROL_CHARS" })
        assertTrue(ctrl.indicators.any { it.code == "CREDENTIAL_LURE" })

        val dbl = UrlAnalyzer.analyze("https://example.org/%252e%252e/giris")
        assertTrue(dbl.indicators.any { it.code == "DOUBLE_ENCODING" })

        val encLure = UrlAnalyzer.analyze("https://example.org/%6c%6f%67%69%6e/%6f%64%65%6d%65")
        assertTrue(encLure.indicators.any { it.code == "CREDENTIAL_LURE" })
        assertTrue(encLure.indicators.any { it.code == "BANKING_PAYMENT_LURE" })

        val badEnc = UrlAnalyzer.analyze("https://example.org/%ZZtest")
        assertTrue(badEnc.indicators.any { it.code == "MALFORMED_ENCODING" })
    }

    @Test
    fun excessiveLengthAndSurrogateSafeTruncation() {
        val longUrl = "https://example.org/" + "a".repeat(300)
        val res = UrlAnalyzer.analyze(longUrl)
        assertTrue(res.indicators.any { it.code == "EXCESSIVE_LENGTH" })
        assertFalse(res.wasTruncated)

        val huge = "https://example.org/" + "x".repeat(3000)
        val resHuge = UrlAnalyzer.analyze(huge)
        assertTrue(resHuge.wasTruncated)
        assertTrue(resHuge.indicators.any { it.code == "EXCESSIVE_LENGTH" })

        val emoji = "\uD83D\uDD12"
        val edge = "a".repeat(2047) + emoji
        val trunc = UrlNormalizer.safeTruncate(edge, 2048)
        assertEquals(2047, trunc.length)
        assertFalse(Character.isHighSurrogate(trunc.last()))
    }

    @Test
    fun unknownCleanDomainsAndOfficialDomainsAvoidFalsePositives() {
        // Unfamiliar clean domain -> NOT flagged just because it's unfamiliar
        val unfamiliar = UrlAnalyzer.analyze("https://mahallefirini-ankara.com/ekmek")
        assertEquals(UrlRiskLevel.SAFE, unfamiliar.risk)
        assertEquals(0, unfamiliar.score)

        // Standalone .xyz without other lures -> stays SAFE (15 < 25)
        val plainXyz = UrlAnalyzer.analyze("https://kisiselblog.xyz/merhaba")
        assertEquals(UrlRiskLevel.SAFE, plainXyz.risk)
        assertEquals(15, plainXyz.score)

        // Official bank login/payment page -> NOT penalized for login/odeme keywords
        val officialBank = UrlAnalyzer.analyze("https://sube.ziraatbank.com.tr/giris/odeme")
        assertEquals(UrlRiskLevel.SAFE, officialBank.risk)
        assertEquals(0, officialBank.score)
        assertTrue(DomainAnalyzer.isOfficialDomain("sube.ziraatbank.com.tr"))
    }

    @Test
    fun riskScoreBoundariesAndMultiIndicatorRule() {
        // 0 -> SAFE
        assertEquals(UrlRiskLevel.SAFE, UrlAnalyzer.analyze("https://example.org").risk)
        // 25 (single shortener) -> SUSPICIOUS
        assertEquals(UrlRiskLevel.SUSPICIOUS, UrlAnalyzer.analyze("https://bit.ly/abc").risk)
        // 40 (homograph alone? No, homograph also triggers PUNYCODE_IDN 20 -> 60 HIGH_RISK)
        assertEquals(UrlRiskLevel.HIGH_RISK, UrlAnalyzer.analyze("https://p\u0430ypal.com").risk)
        // 35 (IPv4 alone) -> SUSPICIOUS (not HIGH_RISK)
        assertEquals(UrlRiskLevel.SUSPICIOUS, UrlAnalyzer.analyze("http://192.0.2.1/").risk)
        // 35 + 20 = 55 (IPv4 + non-standard port, 2 indicators) -> HIGH_RISK
        assertEquals(UrlRiskLevel.HIGH_RISK, UrlAnalyzer.analyze("http://192.0.2.1:8080/").risk)
    }

    @Test
    fun threadSafetyAndDeterminism() {
        val sample = "https://ziraat-onay.xyz:8443/giris/odeme?ref=%252f"
        val expected = UrlAnalyzer.analyze(sample)
        val pool = Executors.newFixedThreadPool(8)
        try {
            val tasks = (1..200).map { Callable { UrlAnalyzer.analyze(sample) } }
            val results = pool.invokeAll(tasks).map { it.get() }
            for (r in results) {
                assertEquals(expected.risk, r.risk)
                assertEquals(expected.score, r.score)
                assertEquals(expected.indicators.size, r.indicators.size)
            }
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun smsIntegrationCompatibilityWithExtractedUrl() {
        val extracted = SmsUrlExtractor.extract("Kargonuz askida: https://ptt-kargo-ucret.xyz/odeme")
        assertEquals(1, extracted.size)
        val urlRes = UrlAnalyzer.analyzeExtracted(extracted[0])
        assertEquals(UrlRiskLevel.HIGH_RISK, urlRes.risk)
        assertEquals("ptt-kargo-ucret.xyz", urlRes.normalizedHost)
    }

    @Test
    fun noAutomaticUrlOpeningOrLoggingOrClf4CouplingInSource() {
        val urlDir = File("src/main/java/com/uyanik/app/url")
        val screenFile = File("src/main/java/com/uyanik/app/ui/prototype/UrlProtectionScreen.kt")
        val files = (urlDir.listFiles()?.toList().orEmpty()) + screenFile
        val forbidden = listOf(
            "import android.util.Log",
            "ACTION_VIEW",
            "WebView",
            "ClassifierRuntime",
            "ModelSlot",
            "SignalClassifier",
            "HttpURLConnection",
            "OkHttpClient",
            "URLConnection",
        )
        for (f in files) {
            assertTrue("Missing file ${f.path}", f.exists())
            val codeLines = f.readLines().filterNot { it.trimStart().startsWith("*") || it.trimStart().startsWith("//") }
            val code = codeLines.joinToString("\n")
            for (tok in forbidden) {
                assertFalse("Forbidden token '$tok' found in ${f.name}", code.contains(tok))
            }
        }
    }

    @Test
    fun phase322ClosureEdgeCases() {
        // 1. Malformed URL uses explicit "(belirtilmemiş)" scheme label instead of blank
        val malformed = UrlAnalyzer.analyze("not-a-valid-url")
        assertEquals(UrlRiskLevel.UNKNOWN, malformed.risk)
        assertEquals("(belirtilmemiş)", malformed.scheme)

        // 2. Case-insensitive dangerous scheme
        val mixedJs = UrlAnalyzer.analyze("JaVaScRiPt:alert(1)")
        assertEquals(UrlRiskLevel.HIGH_RISK, mixedJs.risk)
        assertTrue(mixedJs.indicators.any { it.code == "DANGEROUS_SCHEME" })

        // 3. Protocol-relative URL -> UNKNOWN (empty authority)
        val protoRel = UrlAnalyzer.analyze("//evil.xyz/login")
        assertEquals(UrlRiskLevel.UNKNOWN, protoRel.risk)

        // 4. Fragment lure inspection
        val frag = UrlAnalyzer.analyze("https://example.org/#login/odeme")
        assertTrue(frag.indicators.any { it.code == "CREDENTIAL_LURE" })
        assertTrue(frag.indicators.any { it.code == "BANKING_PAYMENT_LURE" })

        // 5. Null byte injection stripped and flagged
        val nul = UrlAnalyzer.analyze("https://example.org/\u0000login")
        assertTrue(nul.indicators.any { it.code == "CONTROL_CHARS" })
        assertTrue(nul.indicators.any { it.code == "CREDENTIAL_LURE" })

        // 6. Invalid/unusual Punycode label handled safely without crash or false homograph
        val badPuny = UrlAnalyzer.analyze("https://xn---invalid.com")
        assertFalse(badPuny.indicators.any { it.code == "HOMOGRAPH_SCRIPT" })
    }
}
