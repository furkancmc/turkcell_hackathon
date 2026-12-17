/*
 * Copyright 2026 Uyanık Contributors
 *
 * Independent, deterministic, offline Turkish SMS Protection pipeline (Phase 3.2.1).
 *
 * Security & privacy invariants:
 * - Zero dependency on clf4 ONNX model, ClassifierRuntime, or ModelSlot.
 * - Zero android.util.Log imports or calls.
 * - Zero disk/SharedPreferences/network I/O.
 * - Pre- AND post-NFKC 4096-code-unit cap with surrogate-pair-safe truncation.
 * - Strips Unicode Cc (control), Cf (format/zero-width/bidi), and unpaired surrogates.
 * - Deterministic Turkish lowercase (I -> ı, İ -> i) independent of JVM default locale.
 * - Linear, ReDoS-safe token-based URL extraction (no nested quantifiers).
 * - Stateless & thread-safe across concurrent invocations.
 */
package com.uyanik.app.sms

import java.text.Normalizer
import java.util.Locale

data class NormalizedText(
    val displayCleaned: String,
    val normalizedLower: String,
    val wasTruncated: Boolean,
)

object SmsNormalizer {
    const val MAX_LENGTH: Int = 4096
    const val MAX_SENDER_LENGTH: Int = 64

    private val TURKISH_LOCALE: Locale = Locale.forLanguageTag("tr-TR")
    private val MULTI_WHITESPACE = Regex("[ \\t\\r\\n]+")

    /**
     * Truncates [input] to at most [maxLen] UTF-16 code units without splitting a surrogate pair.
     */
    fun safeTruncate(input: String, maxLen: Int = MAX_LENGTH): String {
        if (input.length <= maxLen) return input
        if (maxLen <= 0) return ""
        var end = maxLen
        if (Character.isHighSurrogate(input[end - 1])) {
            end -= 1
        }
        return input.substring(0, end)
    }

    /**
     * Strips Unicode Cc/Cf characters and unpaired UTF-16 surrogates, turning line breaks/tabs
     * into ASCII spaces.
     */
    fun stripUnsafeChars(input: String): String {
        val sb = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val c = input[i]
            when {
                c == '\n' || c == '\r' || c == '\t' -> {
                    sb.append(' ')
                    i++
                }
                Character.isHighSurrogate(c) -> {
                    if (i + 1 < input.length && Character.isLowSurrogate(input[i + 1])) {
                        val cp = Character.toCodePoint(c, input[i + 1])
                        val type = Character.getType(cp)
                        if (type != Character.CONTROL.toInt() && type != Character.FORMAT.toInt()) {
                            sb.append(c)
                            sb.append(input[i + 1])
                        }
                        i += 2
                    } else {
                        // Drop unpaired high surrogate
                        i++
                    }
                }
                Character.isLowSurrogate(c) -> {
                    // Drop unpaired low surrogate
                    i++
                }
                else -> {
                    val type = Character.getType(c)
                    if (type != Character.CONTROL.toInt() && type != Character.FORMAT.toInt()) {
                        sb.append(c)
                    }
                    i++
                }
            }
        }
        return sb.toString()
    }

    /**
     * Deterministic Turkish lowercase conversion safe under non-Turkish JVM locales (e.g. en-US).
     */
    fun toTurkishLower(input: String): String {
        val mapped = StringBuilder(input.length)
        for (c in input) {
            when (c) {
                'İ' -> mapped.append('i')
                'I' -> mapped.append('ı')
                else -> mapped.append(c)
            }
        }
        return mapped.toString().lowercase(TURKISH_LOCALE)
    }

    fun normalize(raw: String?, maxLen: Int = MAX_LENGTH): NormalizedText {
        if (raw.isNullOrEmpty()) {
            return NormalizedText(displayCleaned = "", normalizedLower = "", wasTruncated = false)
        }
        val preTruncated = raw.length > maxLen
        val pre = safeTruncate(raw, maxLen)
        val nfkc = Normalizer.normalize(pre, Normalizer.Form.NFKC)
        val stripped = stripUnsafeChars(nfkc)
        val postTruncated = stripped.length > maxLen
        val post = safeTruncate(stripped, maxLen)
        val collapsedDisplay = MULTI_WHITESPACE.replace(post, " ").trim()
        val lower = toTurkishLower(collapsedDisplay)
        return NormalizedText(
            displayCleaned = collapsedDisplay,
            normalizedLower = lower,
            wasTruncated = preTruncated || postTruncated,
        )
    }
}

/**
 * Sanitizes raw text arriving from untrusted Android ACTION_SEND (text/plain) intents or clipboard.
 */
object SmsIntentSanitizer {
    fun sanitizeSharedText(action: String?, mimeType: String?, extraText: CharSequence?): String? {
        if (action != "android.intent.action.SEND") return null
        if (mimeType == null || !mimeType.startsWith("text/plain", ignoreCase = true)) return null
        if (extraText.isNullOrEmpty()) return null
        return sanitizeRawString(extraText.toString(), SmsNormalizer.MAX_LENGTH)
    }

    fun sanitizeRawString(raw: String?, maxLen: Int = SmsNormalizer.MAX_LENGTH): String? {
        if (raw.isNullOrEmpty()) return null
        val pre = SmsNormalizer.safeTruncate(raw, maxLen)
        val stripped = SmsNormalizer.stripUnsafeChars(pre)
        val post = SmsNormalizer.safeTruncate(stripped, maxLen).trim()
        return post.ifEmpty { null }
    }
}

object SmsUrlExtractor {
    private const val TRAILING_PUNCT = ".,;:!?)\\]\"'>»”’}"
    private const val LEADING_PUNCT = "([\"'<«“‘{"

    private val IPV4_REGEX = Regex("^\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}$")
    private val BARE_DOMAIN_TLD = setOf(
        "com", "net", "org", "gov", "edu", "tr", "info", "biz", "co", "io",
        "xyz", "top", "cc", "click", "online", "shop", "link", "icu", "vip", "ly", "me", "to", "gd", "gy", "at",
    )
    private val URL_SHORTENERS = setOf(
        "bit.ly", "tinyurl.com", "t.co", "cutt.ly", "is.gd", "rb.gy", "shorturl.at", "ow.ly", "tiny.cc",
    )
    private val RISKY_TLDS = setOf(
        "xyz", "top", "cc", "click", "info", "online", "shop", "link", "icu", "vip",
    )
    private val BRAND_TOKENS = listOf(
        "edevlet", "e-devlet", "turkiye-gov", "turkiyegov", "hgs", "ogs", "ptt",
        "kargo", "yurtici", "aras", "mng", "surat",
        "ziraat", "garanti", "isbank", "vakif", "halkbank", "akbank", "yapikredi", "qnb", "denizbank", "banka",
        "turkcell", "vodafone", "turktelekom", "gib", "sgk", "uyap",
    )
    private val OFFICIAL_SUFFIXES = setOf(
        "turkiye.gov.tr", "ptt.gov.tr", "kgm.gov.tr", "gib.gov.tr", "sgk.gov.tr", "uyap.gov.tr",
        "ziraatbank.com.tr", "garantibbva.com.tr", "isbank.com.tr", "vakifbank.com.tr",
        "halkbank.com.tr", "akbank.com", "yapikredi.com.tr", "qnbfinansbank.com", "denizbank.com",
        "turkcell.com.tr", "turktelekom.com.tr", "vodafone.com.tr",
        "yurticikargo.com", "araskargo.com.tr", "mngkargo.com.tr", "suratkargo.com.tr",
    )

    private fun isValidIpv4(host: String): Boolean {
        if (!IPV4_REGEX.matches(host)) return false
        return host.split('.').all { part ->
            val n = part.toIntOrNull()
            n != null && n in 0..255
        }
    }

    private fun isOfficialDomain(host: String): Boolean {
        for (suffix in OFFICIAL_SUFFIXES) {
            if (host == suffix || host.endsWith(".$suffix")) return true
        }
        return false
    }

    private fun isReasonableHost(host: String): Boolean {
        if (host.isEmpty() || host.length > 253) return false
        if (host.startsWith('.') || host.endsWith('.') || host.contains("..")) return false
        val labels = host.split('.')
        if (labels.size < 2) return false
        return labels.all { it.isNotEmpty() && !it.startsWith('-') && !it.endsWith('-') }
    }

    /**
     * Linear, ReDoS-safe extraction of URL-like tokens from [cleanedText] (already NFKC + Cc/Cf stripped).
     */
    fun extract(cleanedText: String): List<ExtractedUrl> {
        if (cleanedText.isBlank()) return emptyList()
        val results = mutableListOf<ExtractedUrl>()
        val seen = mutableSetOf<String>()

        for (rawToken in cleanedText.split(' ')) {
            if (rawToken.length < 4 || rawToken.length > 512) continue
            val token = rawToken.trimStart { it in LEADING_PUNCT }.trimEnd { it in TRAILING_PUNCT }
            if (token.length < 4) continue

            val lower = token.lowercase(Locale.ROOT)
            val hasHttp = lower.startsWith("http://")
            val hasHttps = lower.startsWith("https://")
            val hasWww = lower.startsWith("www.")

            val withoutScheme = when {
                hasHttp -> token.substring(7)
                hasHttps -> token.substring(8)
                else -> token
            }
            if (withoutScheme.isEmpty()) continue

            val authorityEnd = withoutScheme.indexOfAny(charArrayOf('/', '?', '#'))
            val authority = if (authorityEnd == -1) withoutScheme else withoutScheme.substring(0, authorityEnd)
            if (authority.isEmpty()) continue

            val hasAtTrick = authority.contains('@')
            // Avoid treating plain email addresses (no scheme, no www, single @, no path) as URLs
            if (!hasHttp && !hasHttps && !hasWww && hasAtTrick && authorityEnd == -1) {
                continue
            }

            val hostPort = if (hasAtTrick) authority.substringAfterLast('@') else authority
            val hostRaw = hostPort.substringBefore(':').trimEnd('.')
            val host = hostRaw.lowercase(Locale.ROOT)

            if (!isReasonableHost(host)) continue

            val tld = host.substringAfterLast('.')
            if (!hasHttp && !hasHttps && !hasWww) {
                if (tld !in BARE_DOMAIN_TLD && !isValidIpv4(host)) continue
                // Skip simple numeric decimals like "12.50"
                if (host.all { it.isDigit() || it == '.' } && !isValidIpv4(host)) continue
            }

            val dedupKey = "$host|$token"
            if (!seen.add(dedupKey)) continue

            val flags = mutableListOf<String>()
            var risk = 0

            if (isValidIpv4(host)) {
                flags.add("IPV4_HOST")
                risk += 35
            }
            if (hasAtTrick) {
                flags.add("AT_USERINFO")
                risk += 35
            }
            if (host.split('.').any { it.startsWith("xn--") }) {
                flags.add("PUNYCODE")
                risk += 30
            }
            if (host.any { it.code > 127 }) {
                flags.add("IDN_HOMOGRAPH")
                risk += 25
            }
            val hostNoWww = host.removePrefix("www.")
            if (hostNoWww in URL_SHORTENERS) {
                flags.add("URL_SHORTENER")
                risk += 20
            }
            if (tld in RISKY_TLDS) {
                flags.add("RISKY_TLD")
                risk += 20
            }
            val normalizedHostForBrand = SmsNormalizer.toTurkishLower(hostNoWww)
            if (!isOfficialDomain(hostNoWww) && BRAND_TOKENS.any { normalizedHostForBrand.contains(it) }) {
                flags.add("BRAND_LOOKALIKE")
                risk += 35
            }
            if (flags.isEmpty() && !isOfficialDomain(hostNoWww)) {
                flags.add("EXTERNAL_LINK")
                risk += 5
            }

            results.add(
                ExtractedUrl(
                    raw = token,
                    host = hostNoWww,
                    isHttps = hasHttps,
                    flags = flags,
                    riskScore = risk.coerceAtMost(55),
                )
            )
            if (results.size >= 10) break
        }
        return results
    }
}

object SmsSenderAnalyzer {
    private val BRAND_KEYWORDS = listOf(
        "ziraat", "garanti", "isbank", "işbank", "vakif", "vakıf", "halkbank", "akbank",
        "yapikredi", "ptt", "kargo", "yurtici", "yurtiçi", "aras", "mng",
        "edevlet", "e-devlet", "hgs", "gib", "sgk", "turkcell", "vodafone", "turktelekom", "türktelekom",
    )

    fun analyze(
        rawSender: String,
        hasSuspiciousUrl: Boolean,
        hasSmishingCue: Boolean,
    ): List<SmsReason> {
        val norm = SmsNormalizer.normalize(rawSender, SmsNormalizer.MAX_SENDER_LENGTH).normalizedLower
        if (norm.isBlank()) return emptyList()

        val reasons = mutableListOf<SmsReason>()
        val compact = norm.replace(" ", "").replace("-", "")

        if ((compact.startsWith("+") && !compact.startsWith("+90")) ||
            (compact.startsWith("00") && !compact.startsWith("0090"))
        ) {
            reasons.add(
                SmsReason(
                    code = "FOREIGN_SENDER",
                    title = "Yurt dışı kaynaklı gönderen numarası",
                    detail = "Mesaj +90 dışındaki bir ülke kodundan görünüyor.",
                    weight = 15,
                )
            )
        }

        val digitsOnly = compact.filter { it.isDigit() }
        if (digitsOnly.startsWith("0900") || digitsOnly.startsWith("0888")) {
            reasons.add(
                SmsReason(
                    code = "PREMIUM_SENDER",
                    title = "Ücretli özel hat numarası",
                    detail = "0900/0888 ile başlayan numaralar yüksek ücretli olabilir.",
                    weight = 25,
                )
            )
        }

        val isAlphanumeric = norm.any { it.isLetter() }
        if (isAlphanumeric && BRAND_KEYWORDS.any { norm.contains(it) } && (hasSuspiciousUrl || hasSmishingCue)) {
            reasons.add(
                SmsReason(
                    code = "SENDER_BRAND_MISMATCH",
                    title = "Kurum adı taklidi olasılığı",
                    detail = "Gönderen bilinen bir kurum adına benziyor ancak mesajda şüpheli bağlantı veya baskı ifadeleri var. Kurum başlıkları tek başına kesin kanıt değildir.",
                    weight = 20,
                )
            )
        }

        return reasons
    }
}

data class ContentAnalysis(
    val reasons: List<SmsReason>,
    val isBenignOtp: Boolean,
)

object SmsContentAnalyzer {
    private val OTP_CODE_REGEX = Regex("\\b\\d{4,8}\\b")
    private val IBAN_REGEX = Regex("\\btr\\s*\\d{2}[\\s\\d]{16,30}\\b")

    /**
     * Folds Turkish diacritics to ASCII so both UTF-8/UCS-2 SMS and GSM-7 SMS
     * (which frequently drop ç/ğ/ı/ö/ş/ü) are matched consistently.
     */
    private fun foldTurkish(lower: String): String {
        val sb = StringBuilder(lower.length)
        for (c in lower) {
            when (c) {
                'ç' -> sb.append('c')
                'ğ' -> sb.append('g')
                'ı' -> sb.append('i')
                'ö' -> sb.append('o')
                'ş' -> sb.append('s')
                'ü' -> sb.append('u')
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    private fun containsAny(text: String, terms: List<String>): Boolean = terms.any { text.contains(it) }

    fun analyze(lower: String): ContentAnalysis {
        val folded = foldTurkish(lower)
        val reasons = mutableListOf<SmsReason>()

        // 1. Cargo / Delivery
        val cargoCore = containsAny(folded, listOf("kargo", "kargonuz", "teslimat", "paketiniz", "ptt"))
        val cargoHook = containsAny(folded, listOf("ucret", "odeme", "gumruk", "adres", "guncelle", "askida", "iade", "teslim edilemedi"))
        if (cargoCore && cargoHook) {
            reasons.add(
                SmsReason(
                    code = "CARGO_FEE",
                    title = "Kargo / teslimat ücreti veya adres talebi",
                    detail = "Sahte kargo mesajları sıkça küçük bir ücret veya adres güncellemesi için sahte sayfalara yönlendirir.",
                    weight = 20,
                )
            )
        }

        // 2. HGS / OGS / Legal / Tax
        val hgsCore = containsAny(folded, listOf("hgs", "ogs")) &&
            containsAny(folded, listOf("borc", "borcu", "ceza", "odeme", "icra", "son gun", "ihlal"))
        val legalCore = containsAny(
            folded,
            listOf("icra takibi", "icra dosyasi", "haciz", "hakkinizda dava", "uzlasma dosyasi", "vergi iadesi", "ceza tutanagi"),
        )
        if (hgsCore || legalCore) {
            reasons.add(
                SmsReason(
                    code = "HGS_LEGAL",
                    title = "HGS, icra veya resmi işlem baskısı",
                    detail = "Borç, icra veya dava ifadeleri kullanıcıyı panikletip hızlı ödeme yaptırmak için kullanılır.",
                    weight = 25,
                )
            )
        }

        // 3. e-Devlet / Social Aid / Refund
        if (containsAny(folded, listOf("e-devlet", "edevlet", "sosyal yardim", "destek odemesi", "iade tutari", "aidat iadesi", "para iadesi"))) {
            reasons.add(
                SmsReason(
                    code = "EDEVLET_AID",
                    title = "Devlet desteği veya iade vaadi",
                    detail = "Resmi başvurular yalnızca turkiye.gov.tr veya resmi e-Devlet uygulamasından yapılır.",
                    weight = 25,
                )
            )
        }

        // 4. Bank / Card block / Suspicious transaction
        if (containsAny(folded, listOf("kartiniz bloke", "hesabiniz askiya", "supheli islem", "guvenlik dogrulamasi", "limit artirimi", "kartiniz kapatil"))) {
            reasons.add(
                SmsReason(
                    code = "BANK_BLOCK",
                    title = "Banka hesabı veya kart bloke uyarısı",
                    detail = "Bankalar SMS bağlantısı üzerinden kart bilgisi veya şifre yenileme istemez.",
                    weight = 25,
                )
            )
        }

        // 5. Prize / Giveaway
        if (containsAny(folded, listOf("tebrikler", "kazandiniz", "cekilis", "hediye ceki", "buyuk odul"))) {
            reasons.add(
                SmsReason(
                    code = "PRIZE_SCAM",
                    title = "Ödül veya çekiliş vaadi",
                    detail = "Beklenmedik ödül ve hediye mesajları yaygın bir oltalama yöntemidir.",
                    weight = 20,
                )
            )
        }

        // 6. Credential / OTP theft request
        val asksSecret = containsAny(
            folded,
            listOf("sifreniz", "pin kodu", "cvv", "kart numarasi", "kodu paylas", "kodunu paylas", "kodunu gonder", "kodunuzu girin", "sifreyi girin"),
        )
        if (asksSecret) {
            reasons.add(
                SmsReason(
                    code = "CREDENTIAL_ASK",
                    title = "Şifre, kart veya onay kodu talebi",
                    detail = "Hiçbir kurum SMS üzerinden şifre, CVV veya tek kullanımlık onay kodunuzu istemez.",
                    weight = 25,
                )
            )
        }

        // 7. Urgency / Pressure
        if (containsAny(folded, listOf("acil", "hemen", "derhal", "son gun", "son sans", "24 saat", "kapatilacaktir", "iptal edilecektir", "beklemeden"))) {
            reasons.add(
                SmsReason(
                    code = "URGENCY",
                    title = "Aciliyet veya zaman baskısı",
                    detail = "Dolandırıcılar düşünmenize fırsat vermemek için 'acil' ve 'son gün' gibi ifadeler kullanır.",
                    weight = 15,
                )
            )
        }

        // 8. IBAN / Payment transfer
        val hasIbanPattern = IBAN_REGEX.containsMatchIn(folded)
        val hasIbanWord = folded.contains("iban") && containsAny(folded, listOf("gonder", "havale", "eft", "yatir", "odeme", "hesaba"))
        if (hasIbanPattern || hasIbanWord) {
            reasons.add(
                SmsReason(
                    code = "IBAN_PAYMENT",
                    title = "IBAN veya para transferi talebi",
                    detail = "Mesajda para gönderme ya da IBAN paylaşımı bulunuyor.",
                    weight = 25,
                )
            )
        }

        // Benign informational OTP self-protection marker (for FP suppression)
        val isOtpPhrase = containsAny(folded, listOf("dogrulama kodu", "onay kodu", "tek kullanimlik"))
        val hasCodeDigits = OTP_CODE_REGEX.containsMatchIn(folded)
        val hasSelfProtect = containsAny(folded, listOf("kimseyle paylasmayin", "paylasmayiniz", "siz baslatmadiysaniz"))
        val isBenignOtp = isOtpPhrase && hasCodeDigits && (hasSelfProtect || !asksSecret)

        return ContentAnalysis(reasons = reasons, isBenignOtp = isBenignOtp)
    }
}

object SmsAnalyzer {
    private const val LIMITATIONS_TR =
        "Bu inceleme tamamen cihaz içinde, bilinen dolandırıcılık işaretlerine göre yapılır. " +
            "Yeni yöntemler her zaman yakalanamayabilir; bu nedenle 'bilinen tehdit yok' sonucu mesajın kesinlikle güvenli olduğu anlamına gelmez."

    private val WORD_REGEX = Regex("[\\p{L}\\p{N}]{2,}")

    private val PRESSURE_CODES = setOf(
        "HGS_LEGAL", "EDEVLET_AID", "PRIZE_SCAM", "URGENCY", "IBAN_PAYMENT", "CARGO_FEE", "CREDENTIAL_ASK", "BANK_BLOCK",
    )

    private fun urlFlagReason(url: ExtractedUrl): SmsReason? {
        val label = when {
            "AT_USERINFO" in url.flags -> "Bağlantıda adres gizleme (@) işareti var"
            "IPV4_HOST" in url.flags -> "Bağlantı alan adı yerine doğrudan IP adresi kullanıyor"
            "BRAND_LOOKALIKE" in url.flags -> "Bağlantı bilinen bir kurumu taklit ediyor olabilir"
            "PUNYCODE" in url.flags -> "Bağlantıda gizlenmiş uluslararası karakter (xn--) var"
            "IDN_HOMOGRAPH" in url.flags -> "Bağlantıda benzer görünümlü yabancı karakterler var"
            "URL_SHORTENER" in url.flags -> "Kısaltılmış bağlantı kullanılmış"
            "RISKY_TLD" in url.flags -> "Bağlantı riskli/alışılmadık bir uzantı kullanıyor"
            else -> return null
        }
        return SmsReason(
            code = "URL_INDICATOR",
            title = label,
            detail = "İncelenen alan adı: ${url.host}. Bağlantının https:// ile başlaması güvenli olduğu anlamına gelmez.",
            weight = url.riskScore,
        )
    }

    private fun recommendedActionsFor(risk: SmsRiskLevel, hasUrls: Boolean): List<String> = when (risk) {
        SmsRiskLevel.HIGH_RISK -> buildList {
            if (hasUrls) add("Mesajdaki bağlantıya kesinlikle tıklamayın.")
            add("Şifre, kart bilgisi veya onay kodu paylaşmayın; para göndermeyin.")
            add("Emin olmak için mesajdaki numarayı değil, kurumun resmi numarasını kendiniz arayın.")
            add("İsterseniz Ailem sekmesinden güvendiğiniz bir yakınınıza danışın.")
        }
        SmsRiskLevel.SUSPICIOUS -> buildList {
            if (hasUrls) add("Bağlantıya tıklamadan önce adresin resmi olup olmadığını kontrol edin.")
            add("Acele etmeyin; kurumla resmi uygulaması veya resmi numarası üzerinden iletişime geçin.")
            add("Kişisel bilgi veya tek kullanımlık kod paylaşmayın.")
        }
        SmsRiskLevel.SAFE -> buildList {
            add("Bilinen bir belirti görülmedi; yine de göndereni tanımıyorsanız temkinli olun.")
            add("Tek kullanımlık onay kodlarını kimseyle paylaşmayın.")
        }
        SmsRiskLevel.UNKNOWN -> listOf(
            "Gelen SMS'in tamamını (varsa gönderen ve bağlantı dahil) yapıştırıp tekrar inceleyin.",
            "Şüphe duyuyorsanız bir yakınınıza sorun.",
        )
    }

    /**
     * Pure, stateless, thread-safe analysis of [input].
     */
    fun analyze(input: SmsInput): SmsAnalysisResult {
        val norm = SmsNormalizer.normalize(input.body, SmsNormalizer.MAX_LENGTH)
        if (norm.normalizedLower.isBlank()) {
            return SmsAnalysisResult(
                risk = SmsRiskLevel.UNKNOWN,
                score = 0,
                confidenceLabel = "Yetersiz metin",
                reasons = listOf(
                    SmsReason(
                        code = "EMPTY_INPUT",
                        title = "İncelenecek mesaj metni boş",
                        detail = "Lütfen şüpheli mesajı yazın veya yapıştırın.",
                        weight = 0,
                    )
                ),
                extractedUrls = emptyList(),
                recommendedActions = recommendedActionsFor(SmsRiskLevel.UNKNOWN, hasUrls = false),
                limitations = LIMITATIONS_TR,
                wasTruncated = norm.wasTruncated,
            )
        }

        val urls = SmsUrlExtractor.extract(norm.displayCleaned)
        val meaningfulWords = WORD_REGEX.findAll(norm.normalizedLower).count()

        if (meaningfulWords < 3 && urls.isEmpty()) {
            return SmsAnalysisResult(
                risk = SmsRiskLevel.UNKNOWN,
                score = 0,
                confidenceLabel = "Yetersiz metin",
                reasons = listOf(
                    SmsReason(
                        code = "TOO_SHORT",
                        title = "Mesaj sağlıklı inceleme için çok kısa",
                        detail = "En az birkaç kelimeden oluşan tam mesajı veya varsa bağlantıyı ekleyin.",
                        weight = 0,
                    )
                ),
                extractedUrls = emptyList(),
                recommendedActions = recommendedActionsFor(SmsRiskLevel.UNKNOWN, hasUrls = false),
                limitations = LIMITATIONS_TR,
                wasTruncated = norm.wasTruncated,
            )
        }

        val content = SmsContentAnalyzer.analyze(norm.normalizedLower)
        val hasSuspiciousUrl = urls.any { it.riskScore >= 15 }
        val hasPressureCue = content.reasons.any { it.code in PRESSURE_CODES }

        // False-positive suppression for benign informational OTP messages
        if (urls.isEmpty() && content.isBenignOtp && !hasPressureCue) {
            return SmsAnalysisResult(
                risk = SmsRiskLevel.SAFE,
                score = 0,
                confidenceLabel = "Düşük belirti — bilinen tehdit yok",
                reasons = listOf(
                    SmsReason(
                        code = "BENIGN_OTP",
                        title = "Standart doğrulama kodu mesajına benziyor",
                        detail = "Mesajda bağlantı veya baskı ifadesi görülmedi. Yine de bu kodu kimseyle paylaşmayın.",
                        weight = 0,
                    )
                ),
                extractedUrls = emptyList(),
                recommendedActions = recommendedActionsFor(SmsRiskLevel.SAFE, hasUrls = false),
                limitations = LIMITATIONS_TR,
                wasTruncated = norm.wasTruncated,
            )
        }

        val senderReasons = SmsSenderAnalyzer.analyze(
            rawSender = input.sender,
            hasSuspiciousUrl = hasSuspiciousUrl,
            hasSmishingCue = content.reasons.isNotEmpty(),
        )

        val urlReasons = urls.mapNotNull { urlFlagReason(it) }
        val maxUrlScore = (urls.maxOfOrNull { it.riskScore } ?: 0).coerceAtMost(55)
        val contentScore = content.reasons.sumOf { it.weight }
        val senderScore = senderReasons.sumOf { it.weight }
        val urlLureSynergy = if (hasSuspiciousUrl && content.reasons.isNotEmpty()) 15 else 0

        val totalScore = (maxUrlScore + contentScore + senderScore + urlLureSynergy).coerceIn(0, 100)

        val risk = when {
            totalScore >= 50 -> SmsRiskLevel.HIGH_RISK
            totalScore >= 25 -> SmsRiskLevel.SUSPICIOUS
            else -> SmsRiskLevel.SAFE
        }
        val confidenceLabel = when (risk) {
            SmsRiskLevel.HIGH_RISK -> "Yüksek belirti"
            SmsRiskLevel.SUSPICIOUS -> "Orta belirti"
            SmsRiskLevel.SAFE -> "Düşük belirti — bilinen tehdit yok"
            SmsRiskLevel.UNKNOWN -> "Yetersiz metin"
        }

        val allReasons = buildList {
            addAll(urlReasons)
            addAll(content.reasons)
            addAll(senderReasons)
            if (isEmpty()) {
                add(
                    SmsReason(
                        code = "NO_KNOWN_INDICATOR",
                        title = "Bilinen bir dolandırıcılık belirtisi bulunamadı",
                        detail = "Mesajda yaygın oltalama ifadeleri veya şüpheli bağlantı işaretleri saptanmadı.",
                        weight = 0,
                    )
                )
            }
        }

        return SmsAnalysisResult(
            risk = risk,
            score = totalScore,
            confidenceLabel = confidenceLabel,
            reasons = allReasons,
            extractedUrls = urls,
            recommendedActions = recommendedActionsFor(risk, hasUrls = urls.isNotEmpty()),
            limitations = LIMITATIONS_TR,
            wasTruncated = norm.wasTruncated,
        )
    }
}
