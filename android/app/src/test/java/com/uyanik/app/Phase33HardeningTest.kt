package com.uyanik.app

import com.uyanik.app.protection.IndicatorKind
import com.uyanik.app.ui.prototype.PrototypeSecurityState
import com.uyanik.app.ui.prototype.toTurkishUpper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Regression tests guarding all Phase 3.3 hardening fixes (DEF-3.3-01 through DEF-3.3-07).
 */
class Phase33HardeningTest {

    @Test
    fun turkishUppercaseIsDeterministicUnderEnUsLocale() {
        assertEquals("TEKNİK BELİRTİ", IndicatorKind.TECHNICAL.labelTr.toTurkishUpper())
        assertEquals("SEZGİSEL UYARI", IndicatorKind.HEURISTIC.labelTr.toTurkishUpper())
        assertEquals("DOĞRULANAMADI", IndicatorKind.UNVERIFIED.labelTr.toTurkishUpper())
        assertEquals("İNTERNET GÜVENLİĞİ", "İnternet Güvenliği".toTurkishUpper())
        assertEquals("TELEFON DOLANDIRICILIĞI", "Telefon Dolandırıcılığı".toTurkishUpper())
    }

    @Test
    fun notAnalyzedCopyMentionsAllThreeChannels() {
        val text = PrototypeSecurityState.NOT_ANALYZED.supportingText.lowercase()
        assertTrue(text.contains("görüşme"))
        assertTrue(text.contains("mesaj"))
        assertTrue(text.contains("bağlantı"))
    }

    @Test
    fun backHandlersAndNoLocaleFreeUppercaseInPrototypeUi() {
        val mainActivity = File("src/main/java/com/uyanik/app/MainActivity.kt").readText()
        assertTrue("MainActivity must register BackHandler", mainActivity.contains("BackHandler("))

        val protectApp = File("src/main/java/com/uyanik/app/ui/prototype/ProtectPrototypeApp.kt").readText()
        assertTrue("ProtectPrototypeApp must register BackHandler", protectApp.contains("BackHandler("))
        assertTrue("Temizle touch target must enforce 48.dp minimum", protectApp.contains("minWidth = 48.dp, minHeight = 48.dp"))

        val academy = File("src/main/java/com/uyanik/app/ui/prototype/AcademyScreen.kt").readText()
        assertTrue("AcademyScreen must register BackHandler", academy.contains("BackHandler"))

        val settings = File("src/main/java/com/uyanik/app/ui/prototype/SettingsPrivacyScreen.kt").readText()
        assertFalse("Old localRefresh > 0 safe-hash button bug must stay removed", settings.contains("localRefresh > 0"))

        val assistant = File("src/main/java/com/uyanik/app/ui/prototype/AssistantScreen.kt").readText()
        assertTrue("AssistantScreen should guide URL/SMS users to Mesaj Kontrolü", assistant.contains("Mesaj Kontrolü"))
        assertTrue("AssistantScreen should guide URL/SMS users to Bağlantı Kontrolü", assistant.contains("Bağlantı Kontrolü"))

        val uiDir = File("src/main/java/com/uyanik/app/ui/prototype")
        for (f in uiDir.listFiles().orEmpty().filter { it.extension == "kt" }) {
            val code = f.readLines().filterNot { it.trimStart().startsWith("*") || it.trimStart().startsWith("//") }.joinToString("\n")
            assertFalse("Locale-free .uppercase() found in ${f.name}", code.contains(".uppercase()"))
            assertFalse("android.util.Log import found in ${f.name}", code.contains("import android.util.Log"))
        }
    }

    @Test
    fun noEmojiIconsInPrototypeUi() {
        val uiDir = File("src/main/java/com/uyanik/app/ui/prototype")
        for (f in uiDir.listFiles().orEmpty().filter { it.extension == "kt" }) {
            val text = f.readText()
            var i = 0
            while (i < text.length) {
                val cp = text.codePointAt(i)
                assertFalse(
                    "Emoji codepoint U+${cp.toString(16).uppercase()} found in ${f.name}",
                    cp in 0x1F300..0x1FAFF,
                )
                i += Character.charCount(cp)
            }
        }
    }
}
