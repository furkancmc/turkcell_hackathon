package com.uyanik.app

import com.uyanik.app.bench.BenchUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class BenchUtilTest {
    @Test
    fun medyan_ve_p95() {
        val x = (1..20).map { it.toDouble() }
        assertEquals(10.5, BenchUtil.median(x), 1e-9)
        assertEquals(19.05, BenchUtil.percentile(x, 0.95), 1e-9)
        assertTrue(BenchUtil.median(emptyList()).isNaN())
    }

    private fun wav(samples: ShortArray, rate: Int = 16000, channels: Int = 1): ByteArray {
        val data = samples.size * 2
        val b = ByteBuffer.allocate(44 + data).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()).putInt(36 + data).put("WAVE".toByteArray())
        b.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(channels.toShort()).putInt(rate)
            .putInt(rate * channels * 2).putShort((channels * 2).toShort()).putShort(16)
        b.put("data".toByteArray()).putInt(data)
        samples.forEach { b.putShort(it) }
        return b.array()
    }

    @Test
    fun pcm16_mono_wav_okunur() {
        val (s, rate) = BenchUtil.parseWavPcm16Mono(wav(shortArrayOf(0, 16384, -32768)))
        assertEquals(16000, rate)
        assertEquals(3, s.size)
        assertEquals(0.5f, s[1], 1e-6f)
        assertEquals(-1f, s[2], 1e-6f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun stereo_reddedilir() {
        BenchUtil.parseWavPcm16Mono(wav(shortArrayOf(0, 0), channels = 2))
    }
}
