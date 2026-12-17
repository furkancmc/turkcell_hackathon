package com.uyanik.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Automated manifest regression guard enforcing mandatory privacy and least-privilege invariants.
 */
class ManifestSecurityTest {
    private val manifestFile = File("src/main/AndroidManifest.xml")

    private fun parseManifest(): Element {
        assertTrue("AndroidManifest.xml not found at ${manifestFile.absolutePath}", manifestFile.exists())
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(manifestFile)
        doc.documentElement.normalize()
        return doc.documentElement
    }

    @Test
    fun prohibitedPermissionsAreAbsent() {
        val root = parseManifest()
        val nodes = root.getElementsByTagName("uses-permission")
        val perms = (0 until nodes.length).map {
            (nodes.item(it) as Element).getAttribute("android:name")
        }.toSet()

        val prohibited = listOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.READ_SMS",
            "android.permission.RECEIVE_SMS",
            "android.permission.SEND_SMS",
            "android.permission.READ_CALL_LOG",
            "android.permission.WRITE_CALL_LOG",
            "android.permission.BIND_ACCESSIBILITY_SERVICE",
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
        )
        for (p in prohibited) {
            assertFalse("Prohibited permission found in AndroidManifest.xml: $p", p in perms)
        }
    }

    @Test
    fun backupAndDataExtractionHardeningConfigured() {
        val root = parseManifest()
        val app = root.getElementsByTagName("application").item(0) as Element
        assertEquals("false", app.getAttribute("android:allowBackup"))
        assertEquals("@xml/data_extraction_rules", app.getAttribute("android:dataExtractionRules"))
        assertEquals("@xml/backup_rules", app.getAttribute("android:fullBackupContent"))
    }

    @Test
    fun sensitiveComponentsAreNotExportedOrProperlyProtected() {
        val root = parseManifest()
        val activities = root.getElementsByTagName("activity")
        var foundQuestion = false
        for (i in 0 until activities.length) {
            val el = activities.item(i) as Element
            if (el.getAttribute("android:name") == ".ui.QuestionActivity") {
                foundQuestion = true
                assertEquals("false", el.getAttribute("android:exported"))
            }
        }
        assertTrue("QuestionActivity declaration missing", foundQuestion)

        val receivers = root.getElementsByTagName("receiver")
        var foundGuard = false
        for (i in 0 until receivers.length) {
            val el = receivers.item(i) as Element
            if (el.getAttribute("android:name") == ".call.OngoingCallGuardReceiver") {
                foundGuard = true
                assertEquals("false", el.getAttribute("android:exported"))
            }
        }
        assertTrue("OngoingCallGuardReceiver declaration missing", foundGuard)

        val services = root.getElementsByTagName("service")
        var foundScreening = false
        for (i in 0 until services.length) {
            val el = services.item(i) as Element
            if (el.getAttribute("android:name") == ".call.UyanikScreeningService") {
                foundScreening = true
                assertEquals("true", el.getAttribute("android:exported"))
                assertEquals("android.permission.BIND_SCREENING_SERVICE", el.getAttribute("android:permission"))
                val actions = el.getElementsByTagName("action")
                val hasAction = (0 until actions.length).any { idx ->
                    (actions.item(idx) as Element).getAttribute("android:name") == "android.telecom.CallScreeningService"
                }
                assertTrue("UyanikScreeningService must declare android.telecom.CallScreeningService action", hasAction)
            }
        }
        assertTrue("UyanikScreeningService declaration missing", foundScreening)
    }
}
