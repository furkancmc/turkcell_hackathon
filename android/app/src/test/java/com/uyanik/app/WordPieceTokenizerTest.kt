package com.uyanik.app

import com.uyanik.app.ml.WordPieceTokenizer
import org.json.JSONArray
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Python referansindan (HF BertTokenizer ile 6/6 dogrulanmis) uretilen fixture ile birebir karsilastirir.
 * Vocab: app/src/main/assets/classifier/vocab.txt (android/fetch_assets.py indirir); yoksa test atlanir.
 */
class WordPieceTokenizerTest {
    @Test fun lowercaseTurkish() = assertEquals("ışık istanbul", WordPieceTokenizer.lowerTr("IŞIK  İstanbul"))

    @Test fun basicTokenizeSplitsPunctuation() =
        assertEquals(listOf("merhaba", ",", "ben", "!"), WordPieceTokenizer.basicTokenize("merhaba, ben !"))

    @Test fun matchesPythonReference() {
        val vocabFile = File("src/main/assets/classifier/vocab.txt")
        assumeTrue("vocab.txt yok (fetch_assets.py calistirin)", vocabFile.exists())
        val tok = WordPieceTokenizer(WordPieceTokenizer.loadVocab(vocabFile.readLines(Charsets.UTF_8)))
        val arr = JSONArray(javaClass.getResource("/wordpiece_fixture.json")!!.readText(Charsets.UTF_8))
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val want = LongArray(o.getJSONArray("ids").length()) { o.getJSONArray("ids").getLong(it) }
            assertArrayEquals(o.getString("metin"), want, tok.encode(o.getString("metin")))
        }
    }
}
