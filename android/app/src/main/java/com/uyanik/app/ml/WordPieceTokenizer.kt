package com.uyanik.app.ml

import java.util.Locale

/**
 * classifier/wordpiece_ref.py'nin Kotlin karsiligi (HF BertTokenizer ile birebir dogrulanmis algoritma).
 * Model "uncased" ve tokenizer do_lower_case=false: kucultmeyi BIZ yapariz (Turkce kural: I->ı, İ->i).
 *
 * Parity invariants (Phase 1):
 * - Caps raw input at [MAX_INPUT_CHARS] (4096) before regex/tokenization to prevent DoS.
 * - Strips Unicode Cc (CONTROL) and Cf (FORMAT) characters (except \t, \n, \r) matching
 *   `classifier/wordpiece_ref.py:basic_tokenize`, preventing zero-width character evasion.
 */
class WordPieceTokenizer(private val vocab: Map<String, Int>, private val maxLen: Int = 192) {
    private val cls = vocab.getValue("[CLS]")
    private val sep = vocab.getValue("[SEP]")
    private val unk = vocab.getValue("[UNK]")

    fun encode(text: String): LongArray {
        val ids = ArrayList<Int>()
        for (w in basicTokenize(lowerTr(text))) ids.addAll(wordPiece(w))
        val body = if (ids.size > maxLen - 2) ids.subList(0, maxLen - 2) else ids
        return (listOf(cls) + body + listOf(sep)).map { it.toLong() }.toLongArray()
    }

    private fun wordPiece(word: String): List<Int> {
        if (word.length > 100) return listOf(unk)
        val out = ArrayList<Int>()
        var start = 0
        while (start < word.length) {
            var end = word.length
            var found: Int? = null
            while (start < end) {
                val sub = (if (start > 0) "##" else "") + word.substring(start, end)
                val id = vocab[sub]
                if (id != null) { found = id; break }
                end--
            }
            if (found == null) return listOf(unk)
            out.add(found)
            start = end
        }
        return out
    }

    companion object {
        const val MAX_INPUT_CHARS = 4096

        fun isControlOrFormat(c: Char): Boolean {
            if (c == '\t' || c == '\n' || c == '\r') return false
            val t = Character.getType(c).toByte()
            return t == Character.CONTROL || t == Character.FORMAT
        }

        fun lowerTr(s: String): String {
            val capped = if (s.length > MAX_INPUT_CHARS) s.substring(0, MAX_INPUT_CHARS) else s
            return capped.replace("I", "ı").replace("İ", "i").lowercase(Locale.ROOT)
                .trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")
        }

        fun isEffectivelyBlank(s: String): Boolean = basicTokenize(lowerTr(s)).isEmpty()

        fun isPunct(c: Char): Boolean {
            val cp = c.code
            if (cp in 33..47 || cp in 58..64 || cp in 91..96 || cp in 123..126) return true
            return when (Character.getType(c).toByte()) {
                Character.CONNECTOR_PUNCTUATION, Character.DASH_PUNCTUATION, Character.START_PUNCTUATION,
                Character.END_PUNCTUATION, Character.INITIAL_QUOTE_PUNCTUATION,
                Character.FINAL_QUOTE_PUNCTUATION, Character.OTHER_PUNCTUATION -> true
                else -> false
            }
        }

        fun basicTokenize(text: String): List<String> {
            val out = ArrayList<String>()
            val cur = StringBuilder()
            fun flush() { if (cur.isNotEmpty()) { out.add(cur.toString()); cur.setLength(0) } }
            for (c in text) {
                when {
                    c.isWhitespace() || isControlOrFormat(c) -> flush()
                    isPunct(c) -> { flush(); out.add(c.toString()) }
                    else -> cur.append(c)
                }
            }
            flush()
            return out
        }

        fun loadVocab(lines: List<String>): Map<String, Int> =
            HashMap<String, Int>(lines.size * 2).also { m -> lines.forEachIndexed { i, l -> m[l] = i } }
    }
}
