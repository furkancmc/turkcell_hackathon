package com.uyanik.app

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.uyanik.app.sms.SmsIntentSanitizer
import com.uyanik.app.ui.QuestionActivity
import com.uyanik.app.ui.UyanikTheme
import com.uyanik.app.ui.prototype.ProtectPrototypeScreen
import com.uyanik.app.ui.prototype.SettingsPrivacyScreen

/**
 * Uyanık V2 single-activity host for the unified "Sakin Güven" 4-tab personal security platform
 * (Koruma, Asistan, Aile, Akademi) and redesigned Settings & KVKK Privacy screen.
 */
class MainActivity : ComponentActivity() {
    private var refresh by mutableIntStateOf(0)
    private var sharedSmsText by mutableStateOf<String?>(null)
    private var sharedSmsNonce by mutableIntStateOf(0)

    private fun consumeShareIntent(incoming: Intent?) {
        if (incoming == null) return
        val sanitized = SmsIntentSanitizer.sanitizeSharedText(
            action = incoming.action,
            mimeType = incoming.type,
            extraText = incoming.getCharSequenceExtra(Intent.EXTRA_TEXT),
        )
        if (sanitized != null) {
            sharedSmsText = sanitized
            sharedSmsNonce++
            // Clear consumed extra so config changes / re-inspection do not replay stale text
            incoming.removeExtra(Intent.EXTRA_TEXT)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeShareIntent(intent)
    }

    private val perms = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refresh++ }
    private val role = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { refresh++ }

    private fun requiredPermissions(): Array<String> {
        val list = mutableListOf(
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.RECORD_AUDIO,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        return list.toTypedArray()
    }

    private fun hasAllPermissions(): Boolean = requiredPermissions().all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        consumeShareIntent(intent)
        setContent {
            UyanikTheme {
                var showSettings by remember { mutableStateOf(false) }
                LaunchedEffect(sharedSmsNonce) {
                    if (sharedSmsNonce > 0 && !sharedSmsText.isNullOrEmpty()) {
                        showSettings = false
                    }
                }
                if (!showSettings) {
                    ProtectPrototypeScreen(
                        onOpenSettings = { showSettings = true },
                        onLaunchVoiceAssistant = {
                            startActivity(
                                Intent(this@MainActivity, QuestionActivity::class.java)
                                    .putExtra(QuestionActivity.EXTRA_POST_CALL, false)
                            )
                        },
                        sharedSmsText = sharedSmsText,
                        sharedSmsNonce = sharedSmsNonce,
                    )
                } else {
                    val hasRole = remember(refresh) {
                        getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
                    }
                    val hasPerms = remember(refresh) { hasAllPermissions() }
                    SettingsPrivacyScreen(
                        hasPermissions = hasPerms,
                        hasCallScreeningRole = hasRole,
                        onRequestPermissions = { perms.launch(requiredPermissions()) },
                        onRequestCallScreeningRole = {
                            role.launch(
                                getSystemService(RoleManager::class.java)
                                    .createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
                            )
                        },
                        onBack = { showSettings = false },
                        onStateMutated = { refresh++ },
                    )
                }
            }
        }
    }
}
