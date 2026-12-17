package com.uyanik.app

import androidx.compose.ui.unit.dp
import com.uyanik.app.ui.prototype.UyanikMaxContentWidth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Version 3.6 responsive layout, offline maturity, memoization, and manifest guard tests.
 */
class Version36ExperienceTest {

    @Test
    fun responsiveMaxContentWidthIs720DpAndAppliedToMainShells() {
        assertEquals(720.dp, UyanikMaxContentWidth)
        val protect = File("src/main/java/com/uyanik/app/ui/prototype/ProtectPrototypeApp.kt").readText()
        val main = File("src/main/java/com/uyanik/app/MainActivity.kt").readText()
        assertTrue(protect.contains("ResponsiveContentContainer("))
        assertTrue(protect.contains("OfflineStatusPill()"))
        assertTrue(main.contains("ResponsiveContentContainer"))
    }

    @Test
    fun sharedHandoffBarMemoizesLessonLookupAndAssistantSupportsIdleRelease() {
        val shared = File("src/main/java/com/uyanik/app/ui/prototype/SharedResultComponents.kt").readText()
        assertTrue("ProtectionHandoffBar must memoize lessonId lookup", shared.contains("remember(unified)"))

        val assistant = File("src/main/java/com/uyanik/app/ui/prototype/AssistantScreen.kt").readText()
        assertTrue("Assistant should allow releasing idle model for low-RAM devices", assistant.contains("releaseIdle()"))
    }

    @Test
    fun manifestDeclaresZeroProhibitedPermissionsAndDisablesBackup() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        val prohibited = listOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_COARSE_LOCATION",
            "android.permission.ACCESS_BACKGROUND_LOCATION",
            "android.permission.READ_SMS",
            "android.permission.RECEIVE_SMS",
            "android.permission.SEND_SMS",
            "android.permission.READ_CALL_LOG",
            "android.permission.MODIFY_PHONE_STATE",
            "BIND_ACCESSIBILITY_SERVICE",
        )
        for (perm in prohibited) {
            assertFalse("Prohibited permission found: $perm", manifest.contains(perm))
        }
        assertTrue(manifest.contains("""android:allowBackup="false""""))
        assertTrue(manifest.contains("""android:permission="android.permission.BIND_SCREENING_SERVICE""""))
    }
}
