package com.uyanik.app.bench

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Yalnizca debug: cihaz ici olcum yardimcilari (saf Kotlin, BenchUtilTest ile test edilir). */
object BenchUtil {
    /** Dogrusal ara degerlemeli yuzdelik (q: 0..1). Bos listede NaN. */
    fun percentile(values: List<Double>, q: Double): Double {
        if (values.isEmpty()) return Double.NaN
        val s = values.sorted()
        val pos = q * (s.size - 1)
        val lo = pos.toInt()
        val hi = minOf(lo + 1, s.size - 1)
        return s[lo] + (s[hi] - s[lo]) * (pos - lo)
    }

    fun median(values: List<Double>): Double = percentile(values, 0.5)

    fun round(x: Double, digits: Int = 2): Double {
        if (x.isNaN()) return x
        var f = 1.0
        repeat(digits) { f *= 10 }
        return Math.round(x * f) / f
    }

    /**
     * 16 bit PCM, mono WAV'i -1..1 ornek dizisine cevirir.
     * @return (ornekler, ornekleme hizi); desteklenmeyen bicimde IllegalArgumentException.
     */
    fun parseWavPcm16Mono(bytes: ByteArray): Pair<FloatArray, Int> {
        val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        require(bytes.size >= 12 && String(bytes, 0, 4) == "RIFF" && String(bytes, 8, 4) == "WAVE") { "WAV degil" }
        var pos = 12
        var channels = 0
        var rate = 0
        var bits = 0
        while (pos + 8 <= bytes.size) {
            val id = String(bytes, pos, 4)
            val size = b.getInt(pos + 4)
            val body = pos + 8
            if (id == "fmt ") {
                require(b.getShort(body).toInt() == 1) { "yalnizca PCM desteklenir" }
                channels = b.getShort(body + 2).toInt()
                rate = b.getInt(body + 4)
                bits = b.getShort(body + 14).toInt()
            } else if (id == "data") {
                require(channels == 1 && bits == 16) { "mono 16 bit gerekli (kanal=$channels, bit=$bits)" }
                val n = minOf(size, bytes.size - body) / 2
                return FloatArray(n) { b.getShort(body + it * 2) / 32768f } to rate
            }
            pos = body + size + (size and 1)
        }
        throw IllegalArgumentException("data bolumu yok")
    }
}
