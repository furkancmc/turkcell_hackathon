/*
 * Copyright 2026 Uyanık Contributors
 *
 * Offline domain-level phishing indicator analyzer (Phase 3.2.2).
 * Does NOT penalize unfamiliar domains merely because they are unknown.
 * Zero network access, zero android.util.Log calls, stateless & thread-safe.
 */
package com.uyanik.app.url

import java.util.Locale

data class DomainAnalysis(
    val isOfficialDomain: Boolean,
    val indicators: List<UrlIndicator>,
)

object DomainAnalyzer {
    private val IPV4_REGEX = Regex("^\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}$")
    private val IPV4_PART_MIXED_REGEX = Regex("^(0x[0-9a-f]+|0[0-7]+|\\d+)$")

    private val TWO_PART_TR_SUFFIXES = setOf(
        "com.tr", "gov.tr", "org.tr", "net.tr", "edu.tr", "gen.tr", "biz.tr", "bel.tr", "pol.tr", "k12.tr", "av.tr",
    )

    val URL_SHORTENERS: Set<String> = setOf(
        "bit.ly", "tinyurl.com", "t.co", "cutt.ly", "is.gd", "rb.gy", "shorturl.at",
        "ow.ly", "tiny.cc", "buff.ly", "rebrand.ly", "goo.gl", "s.id", "v.gd",
    )

    val RISKY_TLDS: Set<String> = setOf(
        "xyz", "top", "cc", "click", "info", "online", "shop", "link", "icu", "vip",
        "tk", "ml", "ga", "cf", "gq", "work", "zip", "mov",
    )

    val OFFICIAL_SUFFIXES: Set<String> = setOf(
        "turkiye.gov.tr", "ptt.gov.tr", "kgm.gov.tr", "gib.gov.tr", "sgk.gov.tr", "uyap.gov.tr", "egm.gov.tr",
        "ziraatbank.com.tr", "garantibbva.com.tr", "isbank.com.tr", "vakifbank.com.tr",
        "halkbank.com.tr", "akbank.com", "yapikredi.com.tr", "qnbfinansbank.com", "qnb.com.tr",
        "denizbank.com", "teb.com.tr", "ing.com.tr", "enpara.com", "kuveytturk.com.tr",
        "turkcell.com.tr", "turktelekom.com.tr", "vodafone.com.tr",
        "yurticikargo.com", "araskargo.com.tr", "mngkargo.com.tr", "suratkargo.com.tr",
        "google.com", "apple.com", "microsoft.com", "whatsapp.com", "instagram.com", "paypal.com", "amazon.com", "amazon.com.tr",
    )

    val BRAND_TOKENS: List<String> = listOf(
        "edevlet", "e-devlet", "turkiye-gov", "turkiyegov", "hgs", "ogs", "ptt",
        "kargo", "yurtici", "araskargo", "mngkargo", "suratkargo",
        "ziraat", "garanti", "isbank", "vakifbank", "halkbank", "akbank", "yapikredi", "denizbank", "enpara",
        "turkcell", "vodafone", "turktelekom", "gib", "sgk", "uyap",
        "paypal", "apple", "microsoft", "whatsapp", "instagram", "amazon", "netflix",
    )

    private val TURKISH_LATIN_EXTRAS = setOf('ç', 'ğ', 'ı', 'İ', 'ö', 'ş', 'ü')

    fun isOfficialDomain(hostNoWww: String): Boolean {
        for (suffix in OFFICIAL_SUFFIXES) {
            if (hostNoWww == suffix || hostNoWww.endsWith(".$suffix")) return true
        }
        return false
    }

    private fun isStandardIpv4(host: String): Boolean {
        if (!IPV4_REGEX.matches(host)) return false
        return host.split('.').all { it.toIntOrNull()?.let { n -> n in 0..255 } == true }
    }

    private fun isObfuscatedIp(host: String): Boolean {
        val parts = host.split('.')
        if (parts.isEmpty() || parts.size > 4) return false
        return parts.all { IPV4_PART_MIXED_REGEX.matches(it) }
    }

    private fun hasNonLatinHomographChars(unicodeHost: String): Boolean {
        for (c in unicodeHost) {
            if (c.code <= 127) continue
            if (c.lowercaseChar() in TURKISH_LATIN_EXTRAS) continue
            val block = Character.UnicodeBlock.of(c)
            if (block != Character.UnicodeBlock.BASIC_LATIN &&
                block != Character.UnicodeBlock.LATIN_1_SUPPLEMENT &&
                block != Character.UnicodeBlock.LATIN_EXTENDED_A
            ) {
                return true
            }
        }
        return false
    }

    private fun registrableDomainAndSubdomain(hostNoWww: String): Pair<String, String> {
        val labels = hostNoWww.split('.')
        if (labels.size <= 2) return hostNoWww to ""
        val lastTwo = "${labels[labels.size - 2]}.${labels.last()}"
        val regCount = if (lastTwo in TWO_PART_TR_SUFFIXES && labels.size >= 3) 3 else 2
        val reg = labels.takeLast(regCount).joinToString(".")
        val sub = labels.dropLast(regCount).joinToString(".")
        return reg to sub
    }

    fun analyze(url: NormalizedUrl): DomainAnalysis {
        val host = url.normalizedHost.lowercase(Locale.ROOT)
        val hostNoWww = host.removePrefix("www.")
        val official = isOfficialDomain(hostNoWww)
        val indicators = mutableListOf<UrlIndicator>()

        // 1. IP-based host (IPv4, IPv6, decimal/hex obfuscated IP)
        val isIpv6 = host.startsWith('[') && host.endsWith(']')
        if (isStandardIpv4(host) || isIpv6 || isObfuscatedIp(host)) {
            indicators.add(
                UrlIndicator(
                    code = "IP_HOST",
                    title = "Alan adı yerine doğrudan IP adresi kullanılıyor",
                    detail = "Resmi kurumlar ve bankalar kullanıcılarını doğrudan IP adresine yönlendirmez.",
                    weight = 35,
                )
            )
            return DomainAnalysis(isOfficialDomain = false, indicators = indicators)
        }

        // 2. URL shortener
        if (hostNoWww in URL_SHORTENERS) {
            indicators.add(
                UrlIndicator(
                    code = "URL_SHORTENER",
                    title = "Kısaltılmış bağlantı (hedef adres gizli)",
                    detail = "Kısaltılmış bağlantılar gerçek site adresini gizler. Çevrimdışı incelemede yönlendirilen son adres görülemez.",
                    weight = 25,
                )
            )
        }

        // 3. Punycode / IDN
        if (host.split('.').any { it.startsWith("xn--") }) {
            indicators.add(
                UrlIndicator(
                    code = "PUNYCODE_IDN",
                    title = "Uluslararası kodlanmış (Punycode / xn--) alan adı",
                    detail = "Bu alan adı özel karakterler içeriyor; benzer görünümlü harflerle taklit amaçlı kullanılabilir (görünen biçim: ${url.unicodeHost}).",
                    weight = 20,
                )
            )
        }

        // 4. Homograph / non-Latin lookalike script (e.g., Cyrillic/Greek mixed into host)
        if (hasNonLatinHomographChars(url.unicodeHost)) {
            indicators.add(
                UrlIndicator(
                    code = "HOMOGRAPH_SCRIPT",
                    title = "Benzer görünümlü yabancı alfabe karakterleri",
                    detail = "Alan adında Latin/Türkçe alfabesi dışından (ör. Kiril veya Yunan) harfler bulunuyor. Bu, site taklidi için yaygın bir yöntemdir.",
                    weight = 40,
                )
            )
        }

        if (!official) {
            val (registrable, subdomain) = registrableDomainAndSubdomain(hostNoWww)

            // 5. Suspicious subdomain carrying brand/institution or deceptive TLD (e.g. ziraat.com.tr.evil.com)
            val subHasBrand = subdomain.isNotEmpty() && BRAND_TOKENS.any { subdomain.contains(it) }
            val regHasBrand = BRAND_TOKENS.any { registrable.contains(it) }
            if (subHasBrand) {
                indicators.add(
                    UrlIndicator(
                        code = "SUSPICIOUS_SUBDOMAIN",
                        title = "Alt alan adında kurum adı taklidi",
                        detail = "Gerçek alan adı '$registrable' olmasına rağmen ön kısmında ('$subdomain') bilinen bir kurum adı geçiyor.",
                        weight = 35,
                    )
                )
            } else if (regHasBrand) {
                // 6. Brand impersonation inside registrable domain
                indicators.add(
                    UrlIndicator(
                        code = "BRAND_IMPERSONATION",
                        title = "Bilinen bir kurumu taklit ediyor olabilir",
                        detail = "Alan adı ('$registrable') bilinen bir kurum veya banka adına benziyor ancak resmi alan adı listesinde değil.",
                        weight = 35,
                    )
                )
            }

            // 7. Excessive subdomain depth
            val subLabels = if (subdomain.isEmpty()) 0 else subdomain.split('.').size
            if (subLabels >= 3) {
                indicators.add(
                    UrlIndicator(
                        code = "EXCESSIVE_SUBDOMAINS",
                        title = "Aşırı uzun alt alan adı zinciri",
                        detail = "Alan adında $subLabels katmanlı alt alan adı var; bu yöntem gerçek site adını gizlemek için kullanılır.",
                        weight = 15,
                    )
                )
            }

            // 8. Risky TLD (moderate weight so unfamiliar .xyz alone is NOT flagged as SUSPICIOUS)
            val tld = hostNoWww.substringAfterLast('.')
            if (tld in RISKY_TLDS) {
                indicators.add(
                    UrlIndicator(
                        code = "RISKY_TLD",
                        title = "Alışılmadık / sık kötüye kullanılan alan adı uzantısı (.$tld)",
                        detail = "Bu uzantı oltalama kampanyalarında sık görülür; tek başına kesin kanıt değildir ancak diğer belirtilerle birlikte risklidir.",
                        weight = 15,
                    )
                )
            }
        }

        return DomainAnalysis(isOfficialDomain = official, indicators = indicators)
    }
}
