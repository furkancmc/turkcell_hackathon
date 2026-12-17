/*
 * Copyright 2026 Uyanık Contributors
 *
 * Multi-indicator deterministic URL risk scorer (Phase 3.2.2).
 * Does not rely on a single moderate indicator to escalate to HIGH_RISK
 * (except explicitly dangerous non-web schemes like javascript:/data:).
 * Zero network access, zero android.util.Log calls, stateless & thread-safe.
 */
package com.uyanik.app.url

import java.util.Locale

object UrlRiskScorer {
    private const val LIMITATIONS_TR =
        "Bu inceleme tamamen cihaz içinde, bağlantıyı açmadan ve internete göndermeden yapılır. " +
            "Canlı sayfa içeriği veya yönlendirme zincirleri kontrol edilmez. " +
            "Bağlantının https:// ile başlaması ya da 'bilinen tehdit yok' sonucu sitenin kesinlikle güvenilir olduğu anlamına gelmez."

    private val CREDENTIAL_KEYWORDS = listOf(
        "login", "signin", "sign-in", "giris", "sifre", "password", "passwd",
        "verify", "dogrula", "onay", "account", "hesap", "otp", "reset", "auth", "security", "guvenlik",
    )

    private val BANKING_PAYMENT_KEYWORDS = listOf(
        "banka", "bank", "kart", "card", "cvv", "iban", "odeme", "payment",
        "checkout", "fatura", "borc", "icra", "iade", "refund", "wallet", "cuzdan", "hgs", "kargo", "vergi",
    )

    private val SUSPICIOUS_EXTENSIONS = listOf(
        ".apk", ".exe", ".scr", ".bat", ".cmd", ".msi", ".zip", ".rar", ".7z", ".iso", ".dmg", ".js", ".vbs", ".jar",
    )

    private fun foldLower(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input) {
            when (c) {
                'İ' -> sb.append('i')
                'I' -> sb.append('i')
                'ç', 'Ç' -> sb.append('c')
                'ğ', 'Ğ' -> sb.append('g')
                'ı' -> sb.append('i')
                'ö', 'Ö' -> sb.append('o')
                'ş', 'Ş' -> sb.append('s')
                'ü', 'Ü' -> sb.append('u')
                else -> sb.append(c.lowercaseChar())
            }
        }
        return sb.toString()
    }

    private fun recommendedActionsFor(risk: UrlRiskLevel): List<String> = when (risk) {
        UrlRiskLevel.HIGH_RISK -> listOf(
            "Bu bağlantıyı kesinlikle açmayın.",
            "Şifre, kart bilgisi, T.C. kimlik numarası veya onay kodu paylaşmayın.",
            "İlgili kuruma ulaşmak için bağlantıyı değil, resmi uygulamasını veya bildiğiniz resmi adresini kendiniz yazarak açın.",
            "Şüphe duyuyorsanız Ailem sekmesinden güvendiğiniz bir yakınınıza danışın.",
        )
        UrlRiskLevel.SUSPICIOUS -> listOf(
            "Bağlantıyı açmadan önce adresin resmi olup olmadığını iki kez kontrol edin.",
            "Kısaltılmış veya tanımadığınız adreslerde şifre ve kart bilgisi girmeyin.",
            "Emin olamıyorsanız kurumu resmi telefon numarasından arayın.",
        )
        UrlRiskLevel.SAFE -> listOf(
            "Bilinen bir belirti görülmedi; yine de adresin yazımını kontrol edin.",
            "Tanımadığınız bir sitede hassas bilgi veya tek kullanımlık onay kodu paylaşmayın.",
        )
        UrlRiskLevel.UNKNOWN -> listOf(
            "Bağlantının başından sonuna eksiksiz kopyalandığından emin olun ve tekrar deneyin.",
            "Güvenilirliğinden emin olmadığınız bozuk bağlantıları açmayın.",
        )
    }

    fun score(url: NormalizedUrl, domain: DomainAnalysis): UrlAnalysisResult {
        val isHttps = url.scheme.equals("https", ignoreCase = true)

        // Dangerous non-web schemes (javascript:, data:, file:, intent:, etc.)
        if (url.scheme in UrlNormalizer.DANGEROUS_SCHEMES) {
            val ind = UrlIndicator(
                code = "DANGEROUS_SCHEME",
                title = "Tehlikeli veya web dışı bağlantı türü (${url.scheme}:)",
                detail = "Bu tür bağlantılar tarayıcıda kod çalıştırabilir veya cihazdaki başka bir uygulamayı tetikleyebilir.",
                weight = 70,
            )
            return UrlAnalysisResult(
                originalUrl = url.originalInput,
                normalizedHost = "",
                unicodeHost = "",
                scheme = url.scheme.ifEmpty { "(belirtilmemiş)" },
                isHttps = false,
                risk = UrlRiskLevel.HIGH_RISK,
                score = 70,
                riskBandLabel = UrlRiskLevel.HIGH_RISK.bandLabelTr,
                indicators = listOf(ind),
                explanations = listOf("${ind.title}: ${ind.detail}"),
                confidenceLimitations = LIMITATIONS_TR,
                recommendedActions = recommendedActionsFor(UrlRiskLevel.HIGH_RISK),
                wasTruncated = url.wasTruncated,
                isMalformed = true,
            )
        }

        // Malformed or empty URL -> UNKNOWN (never SAFE)
        if (url.isMalformed) {
            val ind = UrlIndicator(
                code = "MALFORMED_URL",
                title = "Bağlantı çözümlenemedi",
                detail = url.malformedReason ?: "Girilen metin geçerli bir internet adresi biçiminde değil.",
                weight = 0,
            )
            return UrlAnalysisResult(
                originalUrl = url.originalInput,
                normalizedHost = "",
                unicodeHost = "",
                scheme = url.scheme.ifEmpty { "(belirtilmemiş)" },
                isHttps = false,
                risk = UrlRiskLevel.UNKNOWN,
                score = 0,
                riskBandLabel = UrlRiskLevel.UNKNOWN.bandLabelTr,
                indicators = listOf(ind),
                explanations = listOf("${ind.title}: ${ind.detail}"),
                confidenceLimitations = LIMITATIONS_TR,
                recommendedActions = recommendedActionsFor(UrlRiskLevel.UNKNOWN),
                wasTruncated = url.wasTruncated,
                isMalformed = true,
            )
        }

        val indicators = mutableListOf<UrlIndicator>()
        indicators.addAll(domain.indicators)

        // URL-level obfuscation & structural checks
        if (url.hasUserInfo) {
            indicators.add(
                UrlIndicator(
                    code = "AT_USERINFO",
                    title = "Adres gizleme (@) işareti bulundu",
                    detail = "Tarayıcılar '@' işaretinden önceki kısmı yok sayar; gerçekte gidilecek alan adı '${url.normalizedHost}'.",
                    weight = 35,
                )
            )
        }

        if (url.port != null) {
            val isStandard = (url.port == 80 && url.scheme == "http") || (url.port == 443 && url.scheme == "https")
            if (!isStandard) {
                indicators.add(
                    UrlIndicator(
                        code = "NON_STANDARD_PORT",
                        title = "Standart dışı port numarası (:${url.port})",
                        detail = "Normal web siteleri standart bağlantı noktalarını (80/443) kullanır; alışılmadık portlar sahte sayfalarda sık görülür.",
                        weight = 20,
                    )
                )
            }
        }

        if (url.hasTrailingDot) {
            indicators.add(
                UrlIndicator(
                    code = "TRAILING_DOT",
                    title = "Alan adının sonunda ekstra nokta var",
                    detail = "Alan adı sonundaki nokta bazı filtreleri atlatmak için kullanılabilir.",
                    weight = 10,
                )
            )
        }

        if (url.hasControlChars) {
            indicators.add(
                UrlIndicator(
                    code = "CONTROL_CHARS",
                    title = "Gizli kontrol veya sıfır genişlikli karakterler",
                    detail = "Bağlantı içinde gözle görünmeyen gizli karakterler temizlendi; bunlar incelemeyi şaşırtmak için kullanılır.",
                    weight = 20,
                )
            )
        }

        if (url.hasDoubleEncoding) {
            indicators.add(
                UrlIndicator(
                    code = "DOUBLE_ENCODING",
                    title = "Çift kodlanmış (%25) karakterler",
                    detail = "Bağlantı yolu birden fazla kez kodlanmış; bu, zararlı kelimeleri gizleme tekniğidir.",
                    weight = 20,
                )
            )
        } else if (url.hasMalformedEncoding) {
            indicators.add(
                UrlIndicator(
                    code = "MALFORMED_ENCODING",
                    title = "Bozuk yüzde kodlaması (%)",
                    detail = "Bağlantıda hatalı biçimlendirilmiş '%' karakterleri bulunuyor.",
                    weight = 10,
                )
            )
        }

        if (url.originalInput.length > UrlNormalizer.LONG_URL_THRESHOLD) {
            indicators.add(
                UrlIndicator(
                    code = "EXCESSIVE_LENGTH",
                    title = "Aşırı uzun bağlantı (${url.originalInput.length} karakter)",
                    detail = "Çok uzun bağlantılar gerçek alan adını ve yönlendirme parametrelerini gizlemek için kullanılabilir.",
                    weight = if (url.wasTruncated) 25 else 15,
                )
            )
        }

        // Path / query lures (applied ONLY to non-official domains to avoid FPs on real login/payment pages)
        if (!domain.isOfficialDomain && url.decodedPathAndQuery.isNotEmpty()) {
            val foldedTail = foldLower(url.decodedPathAndQuery)
            val lowerPath = url.path.lowercase(Locale.ROOT)

            if (CREDENTIAL_KEYWORDS.any { foldedTail.contains(it) }) {
                indicators.add(
                    UrlIndicator(
                        code = "CREDENTIAL_LURE",
                        title = "Giriş / şifre / doğrulama ifadesi içeriyor",
                        detail = "Resmi olmayan bu bağlantının yolunda giriş veya doğrulama (login/giris/sifre/onay) kelimeleri geçiyor.",
                        weight = 20,
                    )
                )
            }

            if (BANKING_PAYMENT_KEYWORDS.any { foldedTail.contains(it) }) {
                indicators.add(
                    UrlIndicator(
                        code = "BANKING_PAYMENT_LURE",
                        title = "Bankacılık / ödeme ifadesi içeriyor",
                        detail = "Resmi olmayan bu bağlantının yolunda banka, kart, ödeme, kargo veya iade kelimeleri geçiyor.",
                        weight = 20,
                    )
                )
            }

            val badExt = SUSPICIOUS_EXTENSIONS.firstOrNull { lowerPath.endsWith(it) }
            if (badExt != null) {
                indicators.add(
                    UrlIndicator(
                        code = "SUSPICIOUS_EXTENSION",
                        title = "Riskli dosya uzantısı ($badExt)",
                        detail = "Bu bağlantı doğrudan uygulama veya arşiv dosyası ($badExt) indirmeye yönlendirebilir.",
                        weight = 30,
                    )
                )
            }

            val hasBrandInPath = DomainAnalyzer.BRAND_TOKENS.any { foldedTail.contains(it) }
            val alreadyHasBrand = indicators.any { it.code == "BRAND_IMPERSONATION" || it.code == "SUSPICIOUS_SUBDOMAIN" }
            if (hasBrandInPath && !alreadyHasBrand) {
                indicators.add(
                    UrlIndicator(
                        code = "MISLEADING_PATH",
                        title = "Bağlantı yolunda bilinen kurum adı geçiyor",
                        detail = "Resmi olmayan bir alan adının devamında bilinen bir kurum adı yer alıyor.",
                        weight = 20,
                    )
                )
            }
        }

        val rawScore = indicators.sumOf { it.weight }.coerceIn(0, 100)
        val maxSingle = indicators.maxOfOrNull { it.weight } ?: 0

        // Multi-indicator rule: do not escalate to HIGH_RISK from a single indicator (unless >= 50, e.g., dangerous scheme)
        val risk = when {
            rawScore >= 50 && (indicators.size >= 2 || maxSingle >= 50) -> UrlRiskLevel.HIGH_RISK
            rawScore >= 25 -> UrlRiskLevel.SUSPICIOUS
            else -> UrlRiskLevel.SAFE
        }

        val finalIndicators = if (indicators.isEmpty()) {
            listOf(
                UrlIndicator(
                    code = "NO_KNOWN_INDICATOR",
                    title = "Bilinen bir risk belirtisi bulunamadı",
                    detail = if (domain.isOfficialDomain) {
                        "Alan adı bilinen resmi alan adları listesiyle eşleşiyor."
                    } else {
                        "Alan adında veya bağlantı yolunda yaygın oltalama belirtisi saptanmadı; ancak tanımadığınız sitelerde dikkatli olun."
                    },
                    weight = 0,
                )
            )
        } else {
            indicators
        }

        return UrlAnalysisResult(
            originalUrl = url.originalInput,
            normalizedHost = url.normalizedHost,
            unicodeHost = url.unicodeHost,
            scheme = url.scheme.ifEmpty { "(belirtilmemiş)" },
            isHttps = isHttps,
            risk = risk,
            score = rawScore,
            riskBandLabel = risk.bandLabelTr,
            indicators = finalIndicators,
            explanations = finalIndicators.map { "${it.title}: ${it.detail}" },
            confidenceLimitations = LIMITATIONS_TR,
            recommendedActions = recommendedActionsFor(risk),
            wasTruncated = url.wasTruncated,
            isMalformed = false,
        )
    }
}
