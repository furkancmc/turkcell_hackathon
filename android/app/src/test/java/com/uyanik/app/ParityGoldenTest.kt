package com.uyanik.app

import com.uyanik.app.ml.Alert
import com.uyanik.app.ml.Decision
import com.uyanik.app.ml.WordPieceTokenizer
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Kotlin side of the 200-vector Python/Kotlin golden parity harness (`parity_golden_200.json`).
 * Verifies exact token ID equality, Cc/Cf normalization, truncation at MAX_LEN=192,
 * empty/blank guard, and all 64 (2^6) Decision combinations.
 */
class ParityGoldenTest {

    @Test
    fun matchesAll200GoldenVectorsAnd64Decisions() {
        val vocabFile = File("src/main/assets/classifier/vocab.txt")
        assumeTrue("vocab.txt missing (run setup_demo.py --android)", vocabFile.exists())
        val tok = WordPieceTokenizer(WordPieceTokenizer.loadVocab(vocabFile.readLines(Charsets.UTF_8)))

        val raw = javaClass.getResource("/parity_golden_200.json")!!.readText(Charsets.UTF_8)
        val root = JSONObject(raw)
        val maxLen = root.getInt("max_len")
        assertEquals(192, maxLen)
        assertEquals(WordPieceTokenizer.MAX_INPUT_CHARS, root.getInt("max_input_chars"))

        val textVectors = root.getJSONArray("text_vectors")
        assertEquals(200, textVectors.length())
        for (i in 0 until textVectors.length()) {
            val v = textVectors.getJSONObject(i)
            val text = v.getString("text")
            val wantBlank = v.getBoolean("is_blank")
            val idsJson = v.getJSONArray("ids")
            val wantIds = LongArray(idsJson.length()) { idsJson.getLong(it) }

            assertEquals("Blank mismatch on vector #$i", wantBlank, WordPieceTokenizer.isEffectivelyBlank(text))
            val gotIds = tok.encode(text)
            assertArrayEquals("Token ID mismatch on vector #$i", wantIds, gotIds)
        }

        val decisionVectors = root.getJSONArray("decision_vectors")
        assertEquals(64, decisionVectors.length())
        for (i in 0 until decisionVectors.length()) {
            val d = decisionVectors.getJSONObject(i)
            val sigArr = d.getJSONArray("signals")
            val sigs = (0 until sigArr.length()).map { sigArr.getString(it) }.toSet()
            val expected = when (d.getString("decision")) {
                "yesil" -> Alert.GREEN
                "sari" -> Alert.YELLOW
                "kirmizi" -> Alert.RED
                else -> error("Unknown decision")
            }
            assertEquals("Decision mismatch for $sigs", expected, Decision.decide(sigs))
        }
    }
}
