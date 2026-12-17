/*
 * Copyright 2026 Uyanık Contributors
 *
 * Safe, linear, offline URL normalizer (Phase 3.2.2).
 * Preserves original input for explainability without silently converting
 * ambiguous, dangerous-scheme, or malformed inputs into trusted URLs.
 * Zero android.util.Log calls, zero network I/O, no ReDoS-prone regexes.
 */
package com.uyanik.app.url

import java.io.ByteArrayOutputStream
import java.net.IDN
import java.text.Normalizer
import java.util.Locale

object UrlNormalizer {
    const val MAX_URL_LENGTH: Int = 2048
    const val LONG_URL_THRESHOLD: Int = 200

    val DANGEROUS_SCHEMES: Set<String> = setOf(
        "javascript", "data", "vbscript", "file", "blob", "intent", "content", "about",
    )

    private val SCHEME_PREFIX_REGEX = Regex("^([a-zA-Z][a-zA-Z0-9+.-]{0,20}):(.*)$")

    fun safeTruncate(input: String, maxLen: Int = MAX_URL_LENGTH): String {
        if (input.length <= maxLen) return input
        if (maxLen <= 0) return ""
        var end = maxLen
        if (Character.isHighSurrogate(input[end - 1])) {
            end -= 1
        }
        return input.substring(0, end)
    }

    private fun stripControlChars(input: String): Pair<String, Boolean> {
        val sb = StringBuilder(input.length)
        var removed = false
        var i = 0
        while (i < input.length) {
            val c = input[i]
            when {
                c == '\n' || c == '\r' || c == '\t' -> {
                    removed = true
                    i++
                }
                Character.isHighSurrogate(c) -> {
                    if (i + 1 < input.length && Character.isLowSurrogate(input[i + 1])) {
                        val cp = Character.toCodePoint(c, input[i + 1])
                        val type = Character.getType(cp)
                        if (type == Character.CONTROL.toInt() || type == Character.FORMAT.toInt()) {
                            removed = true
                        } else {
                            sb.append(c).append(input[i + 1])
                        }
                        i += 2
                    } else {
                        removed = true
                        i++
                    }
                }
                Character.isLowSurrogate(c) -> {
                    removed = true
                    i++
                }
                else -> {
                    val type = Character.getType(c)
                    if (type == Character.CONTROL.toInt() || type == Character.FORMAT.toInt()) {
                        removed = true
                    } else {
                        sb.append(c)
                    }
                    i++
                }
            }
        }
        return sb.toString() to removed
    }

    private data class DecodeResult(
        val decoded: String,
        val hasEncoded: Boolean,
        val hasDoubleEncoded: Boolean,
        val hasMalformed: Boolean,
    )

    /**
     * Single-pass safe UTF-8 percent decoder; never throws on malformed sequences.
     */
    private fun safePercentDecode(input: String): DecodeResult {
        if (!input.contains('%')) {
            return DecodeResult(input, hasEncoded = false, hasDoubleEncoded = false, hasMalformed = false)
        }
        val out = ByteArrayOutputStream(input.length)
        var hasEncoded = false
        var hasDouble = false
        var hasMalformed = false
        var i = 0
        while (i < input.length) {
            val c = input[i]
            if (c == '%') {
                if (i + 2 < input.length) {
                    val hi = Character.digit(input[i + 1], 16)
                    val lo = Character.digit(input[i + 2], 16)
                    if (hi != -1 && lo != -1) {
                        val b = (hi shl 4) or lo
                        out.write(b)
                        hasEncoded = true
                        if (b == '%'.code) {
                            hasDouble = true
                        }
                        i += 3
                        continue
                    }
                }
                hasMalformed = true
                out.write('%'.code)
                i++
            } else {
                val bytes = c.toString().toByteArray(Charsets.UTF_8)
                out.write(bytes)
                i++
            }
        }
        return DecodeResult(
            decoded = out.toString(Charsets.UTF_8.name()),
            hasEncoded = hasEncoded,
            hasDoubleEncoded = hasDouble,
            hasMalformed = hasMalformed,
        )
    }

    private fun isAsciiValidHost(host: String): Boolean {
        if (host.isEmpty() || host.length > 253) return false
        if (host.startsWith('.') || host.endsWith('.') || host.contains("..")) return false
        if (host.any { it.isWhitespace() }) return false
        val labels = host.split('.')
        if (labels.size < 2) {
            // Allow single-token decimal/hex IPv4 obfuscation to be caught by DomainAnalyzer
            return host.all { it.isDigit() } || (host.startsWith("0x") && host.length > 2 && host.substring(2).all { it in "0123456789abcdef" })
        }
        return labels.all { lbl ->
            lbl.isNotEmpty() && lbl.length <= 63 &&
                !lbl.startsWith('-') && !lbl.endsWith('-') &&
                lbl.all { it in 'a'..'z' || it in '0'..'9' || it == '-' }
        }
    }

    private fun malformed(
        original: String,
        cleaned: String = "",
        scheme: String = "",
        hasExplicitScheme: Boolean = false,
        hasControlChars: Boolean = false,
        wasTruncated: Boolean = false,
        reason: String,
    ) = NormalizedUrl(
        originalInput = original,
        cleanedInput = cleaned,
        scheme = scheme,
        hasExplicitScheme = hasExplicitScheme,
        hasUserInfo = false,
        rawHost = "",
        normalizedHost = "",
        unicodeHost = "",
        hasTrailingDot = false,
        port = null,
        path = "",
        decodedPathAndQuery = "",
        hasEncodedChars = false,
        hasDoubleEncoding = false,
        hasMalformedEncoding = false,
        hasControlChars = hasControlChars,
        wasTruncated = wasTruncated,
        isMalformed = true,
        malformedReason = reason,
    )

    fun normalize(raw: String?): NormalizedUrl {
        val original = raw ?: ""
        if (original.isBlank()) {
            return malformed(original, reason = "Bağlantı metni boş.")
        }

        val preTruncated = original.length > MAX_URL_LENGTH
        val pre = safeTruncate(original.trim(), MAX_URL_LENGTH)
        val nfkc = Normalizer.normalize(pre, Normalizer.Form.NFKC)
        val (stripped, hadControl) = stripControlChars(nfkc)
        val postTruncated = stripped.length > MAX_URL_LENGTH
        val cleaned = safeTruncate(stripped, MAX_URL_LENGTH).trim()
        val wasTruncated = preTruncated || postTruncated

        if (cleaned.isEmpty()) {
            return malformed(original, hasControlChars = hadControl, wasTruncated = wasTruncated, reason = "Bağlantı yalnızca kontrol karakterleri içeriyor.")
        }

        // Detect scheme (only when followed by :// or known dangerous scheme or before first / ? #)
        var scheme = ""
        var hasExplicitScheme = false
        var remainder = cleaned

        val schemeMatch = SCHEME_PREFIX_REGEX.matchEntire(cleaned)
        if (schemeMatch != null) {
            val candidateScheme = schemeMatch.groupValues[1].lowercase(Locale.ROOT)
            val afterColon = schemeMatch.groupValues[2]
            if (candidateScheme in DANGEROUS_SCHEMES) {
                return malformed(
                    original = original,
                    cleaned = cleaned,
                    scheme = candidateScheme,
                    hasExplicitScheme = true,
                    hasControlChars = hadControl,
                    wasTruncated = wasTruncated,
                    reason = "Desteklenmeyen veya tehlikeli bağlantı şeması ($candidateScheme:).",
                )
            }
            if (afterColon.startsWith("//")) {
                scheme = candidateScheme
                hasExplicitScheme = true
                remainder = afterColon.substring(2)
            } else if (candidateScheme == "http" || candidateScheme == "https") {
                return malformed(
                    original = original,
                    cleaned = cleaned,
                    scheme = candidateScheme,
                    hasExplicitScheme = true,
                    hasControlChars = hadControl,
                    wasTruncated = wasTruncated,
                    reason = "Şema sonrasında '//' eksik.",
                )
            } else if (afterColon.isNotEmpty() && !afterColon[0].isDigit()) {
                // Unknown non-port scheme like mailto: or tel: or ftp:
                return malformed(
                    original = original,
                    cleaned = cleaned,
                    scheme = candidateScheme,
                    hasExplicitScheme = true,
                    hasControlChars = hadControl,
                    wasTruncated = wasTruncated,
                    reason = "Web bağlantısı olmayan şema ($candidateScheme:).",
                )
            }
        }

        if (hasExplicitScheme && scheme != "http" && scheme != "https") {
            return malformed(
                original = original,
                cleaned = cleaned,
                scheme = scheme,
                hasExplicitScheme = true,
                hasControlChars = hadControl,
                wasTruncated = wasTruncated,
                reason = "Yalnızca http:// ve https:// web bağlantıları desteklenir ($scheme).",
            )
        }

        if (remainder.isEmpty()) {
            return malformed(original, cleaned, scheme, hasExplicitScheme, hadControl, wasTruncated, "Alan adı eksik.")
        }

        // Split authority from path/query/fragment (handle backslashes as obfuscated separators cautiously)
        val normalizedRemainder = remainder.replace('\\', '/')
        val authEnd = normalizedRemainder.indexOfAny(charArrayOf('/', '?', '#'))
        val authority = if (authEnd == -1) normalizedRemainder else normalizedRemainder.substring(0, authEnd)
        val tail = if (authEnd == -1) "" else normalizedRemainder.substring(authEnd)

        if (authority.isEmpty()) {
            return malformed(original, cleaned, scheme, hasExplicitScheme, hadControl, wasTruncated, "Alan adı eksik.")
        }
        if (authority.any { it.isWhitespace() }) {
            return malformed(original, cleaned, scheme, hasExplicitScheme, hadControl, wasTruncated, "Alan adında boşluk karakteri olamaz.")
        }

        val hasUserInfo = authority.contains('@')
        // Without explicit scheme and without path/query, a plain user@domain.com is ambiguous (likely email)
        if (!hasExplicitScheme && hasUserInfo && authEnd == -1 && !authority.lowercase(Locale.ROOT).startsWith("www.")) {
            return malformed(original, cleaned, scheme, false, hadControl, wasTruncated, "Bu metin e-posta adresine benziyor; web bağlantısı değil.")
        }

        val hostPort = if (hasUserInfo) authority.substringAfterLast('@') else authority
        if (hostPort.isEmpty()) {
            return malformed(original, cleaned, scheme, hasExplicitScheme, hadControl, wasTruncated, "Alan adı eksik.")
        }

        // Extract host and optional port (supporting IPv6 brackets)
        val rawHost: String
        var port: Int? = null
        if (hostPort.startsWith('[')) {
            val closeIdx = hostPort.indexOf(']')
            if (closeIdx == -1) {
                return malformed(original, cleaned, scheme, hasExplicitScheme, hadControl, wasTruncated, "Geçersiz IPv6 adresi (kapanmamış köşeli parantez).")
            }
            rawHost = hostPort.substring(0, closeIdx + 1)
            val afterBracket = hostPort.substring(closeIdx + 1)
            if (afterBracket.isNotEmpty()) {
                if (!afterBracket.startsWith(':')) {
                    return malformed(original, cleaned, scheme, hasExplicitScheme, hadControl, wasTruncated, "IPv6 adresi sonrası geçersiz karakter.")
                }
                val parsedPort = afterBracket.substring(1).toIntOrNull()
                if (parsedPort == null || parsedPort !in 1..65535) {
                    return malformed(original, cleaned, scheme, hasExplicitScheme, hadControl, wasTruncated, "Geçersiz port numarası.")
                }
                port = parsedPort
            }
        } else {
            val colonIdx = hostPort.lastIndexOf(':')
            if (colonIdx != -1) {
                rawHost = hostPort.substring(0, colonIdx)
                val portStr = hostPort.substring(colonIdx + 1)
                val parsedPort = portStr.toIntOrNull()
                if (parsedPort == null || parsedPort !in 1..65535) {
                    return malformed(original, cleaned, scheme, hasExplicitScheme, hadControl, wasTruncated, "Geçersiz port numarası.")
                }
                port = parsedPort
            } else {
                rawHost = hostPort
            }
        }

        if (rawHost.isEmpty()) {
            return malformed(original, cleaned, scheme, hasExplicitScheme, hadControl, wasTruncated, "Alan adı eksik.")
        }

        val hasTrailingDot = rawHost.endsWith('.')
        val hostNoTrailingDot = rawHost.trimEnd('.')
        if (hostNoTrailingDot.isEmpty()) {
            return malformed(original, cleaned, scheme, hasExplicitScheme, hadControl, wasTruncated, "Geçersiz alan adı.")
        }

        // Convert to ASCII (Punycode) and Unicode forms safely
        val isIpv6 = hostNoTrailingDot.startsWith('[') && hostNoTrailingDot.endsWith(']')
        val normalizedHost: String
        val unicodeHost: String
        if (isIpv6) {
            normalizedHost = hostNoTrailingDot.lowercase(Locale.ROOT)
            unicodeHost = normalizedHost
        } else {
            val ascii = runCatching { IDN.toASCII(hostNoTrailingDot, IDN.ALLOW_UNASSIGNED) }.getOrNull()
            if (ascii == null) {
                return malformed(original, cleaned, scheme, hasExplicitScheme, hadControl, wasTruncated, "Geçersiz uluslararası alan adı (IDN).")
            }
            normalizedHost = ascii.lowercase(Locale.ROOT)
            unicodeHost = runCatching { IDN.toUnicode(normalizedHost) }.getOrDefault(hostNoTrailingDot.lowercase(Locale.ROOT))
            if (!isAsciiValidHost(normalizedHost)) {
                return malformed(original, cleaned, scheme, hasExplicitScheme, hadControl, wasTruncated, "Geçersiz alan adı biçimi.")
            }
        }

        val pathEnd = tail.indexOfAny(charArrayOf('?', '#'))
        val path = if (pathEnd == -1) tail else tail.substring(0, pathEnd)
        val decodeRes = safePercentDecode(tail)

        return NormalizedUrl(
            originalInput = original,
            cleanedInput = cleaned,
            scheme = scheme,
            hasExplicitScheme = hasExplicitScheme,
            hasUserInfo = hasUserInfo,
            rawHost = rawHost,
            normalizedHost = normalizedHost,
            unicodeHost = unicodeHost,
            hasTrailingDot = hasTrailingDot,
            port = port,
            path = path,
            decodedPathAndQuery = decodeRes.decoded,
            hasEncodedChars = decodeRes.hasEncoded,
            hasDoubleEncoding = decodeRes.hasDoubleEncoded,
            hasMalformedEncoding = decodeRes.hasMalformed,
            hasControlChars = hadControl,
            wasTruncated = wasTruncated,
            isMalformed = false,
        )
    }
}
