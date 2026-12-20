package com.uyanik.app.ui
import androidx.activity.enableEdgeToEdge

import android.Manifest
import android.app.KeyguardManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.uyanik.app.call.CallTracker
import com.uyanik.app.ml.Alert
import com.uyanik.app.notify.FamilyMessage
import com.uyanik.app.notify.IntentFamilyNotifier
import com.uyanik.app.notify.TrustedContactStore
import com.uyanik.app.safety.CallResultSanitizer

/**
 * Pure lock-screen privacy helper (unit-testable without Android runtime).
 */
object LockScreenGuard {
    /** Scrubs trusted contact name when device is locked so neither UI nor TTS leaks PII. */
    fun visibleRelativeName(rawName: String, isDeviceLocked: Boolean): String =
        if (isDeviceLocked) "" else rawName.trim()

    /** Returns true only when the device is confirmed unlocked. */
    fun canPerformSensitiveAction(isDeviceLocked: Boolean): Boolean = !isDeviceLocked
}

/**
 * Sesli kontrol ekrani (iki mod):
 * - Cagri sonrasi (EXTRA_POST_CALL=true): uzun rehber disi aramadan sonra acilir, "Tanidigimdi, bir daha sorma" sunar.
 * - Elle danisma (EXTRA_POST_CALL=false): kullanici "Biri Aradi / Suphelendim" butonuna basinca acilir.
 */
class QuestionActivity : ComponentActivity() {

    private lateinit var vm: QuestionViewModel
    private var isLocked by mutableStateOf(false)

    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startFlow() else vm.onPermissionDenied()
    }

    private fun refreshLockState(): Boolean {
        val km = getSystemService(KeyguardManager::class.java)
        val locked = km?.isKeyguardLocked == true
        isLocked = locked
        return locked
    }

    /**
     * SEC-H4: Fail-closed keyguard gate for sensitive actions (whitelist mutation, dialing, SMS).
     * If device is locked, requests unlock and re-checks `!isKeyguardLocked` before running [action].
     */
    private fun runAfterUnlock(action: () -> Unit) {
        val km = getSystemService(KeyguardManager::class.java)
        if (km == null || !km.isKeyguardLocked) {
            isLocked = false
            action()
            return
        }
        km.requestDismissKeyguard(
            this,
            object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    // Fail-closed re-check
                    if (!refreshLockState()) {
                        action()
                    }
                }

                override fun onDismissCancelled() {
                    refreshLockState()
                }

                override fun onDismissError() {
                    refreshLockState()
                }
            },
        )
    }

    private fun startFlow(forceRestart: Boolean = false) {
        vm.start(
            relativeNameForTts = {
                val trusted = TrustedContactStore(this).load()
                LockScreenGuard.visibleRelativeName(trusted.name, refreshLockState())
            },
            forceRestart = forceRestart,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = androidx.activity.SystemBarStyle.dark(0xFF163A7A.toInt()))
        vm = ViewModelProvider(this)[QuestionViewModel::class.java]
        refreshLockState()
        vm.configure(intent.getBooleanExtra(EXTRA_POST_CALL, false))

        val tracker = CallTracker(this)
        val notifier = IntentFamilyNotifier(this)

        setContent {
            UyanikTheme {
                val trusted = TrustedContactStore(this).load()
                val normalizedPhone = FamilyMessage.normalizePhone(trusted.phone)
                val safeRelativeName = LockScreenGuard.visibleRelativeName(trusted.name, isLocked)

                // SEC-H3: Always validate & normalize phone before ACTION_DIAL and catch ActivityNotFoundException
                val callAction: (() -> Unit)? = if (normalizedPhone != null) {
                    {
                        runAfterUnlock {
                            val verified = FamilyMessage.normalizePhone(TrustedContactStore(this).load().phone)
                            if (verified != null) {
                                try {
                                    startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(verified))))
                                } catch (_: ActivityNotFoundException) {
                                    Toast.makeText(this, "Arama uygulaması bulunamadı.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                } else {
                    null
                }

                val canMessage = normalizedPhone != null
                val markSafeAction: (() -> Unit)? = if (vm.isPostCall && tracker.lastNumberHash != null) {
                    {
                        // SEC-H4: Whitelist mutation cannot execute while device is locked
                        runAfterUnlock {
                            vm.cancelActiveFlow()
                            tracker.markLastCallerSafe()
                            finish()
                        }
                    }
                } else {
                    null
                }

                when (val p = vm.phase) {
                    QuestionViewModel.Phase.Asking -> QuestionFlowScreen(
                        stepIndex = 0,
                        question = vm.activeQuestion,
                        heard = "",
                        onMarkSafeCaller = markSafeAction,
                    )
                    QuestionViewModel.Phase.Listening -> QuestionFlowScreen(
                        stepIndex = 1,
                        question = vm.activeQuestion,
                        heard = vm.heard,
                        onFinishListening = { vm.finishListening() },
                        onRepeatQuestion = {
                            vm.repeatQuestion {
                                LockScreenGuard.visibleRelativeName(
                                    TrustedContactStore(this).load().name,
                                    refreshLockState(),
                                )
                            }
                        },
                        onMarkSafeCaller = markSafeAction,
                    )
                    QuestionViewModel.Phase.Analyzing -> QuestionFlowScreen(
                        stepIndex = 2,
                        question = vm.activeQuestion,
                        heard = vm.heard,
                    )
                    is QuestionViewModel.Phase.Done -> {
                        LaunchedEffect(p) {
                            setResult(RESULT_OK, buildRedactedResultIntent(p.alert, p.signals))
                        }
                        AlertScreen(
                            alert = p.alert,
                            signals = p.signals,
                            relativeName = safeRelativeName,
                            onCallRelative = callAction,
                            onMessageRelative = if (canMessage) {
                                {
                                    runAfterUnlock {
                                        if (!notifier.notifyRedAlert(p.signals)) {
                                            Toast.makeText(this, "Mesaj uygulaması açılamadı.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            } else {
                                null
                            },
                            onClose = {
                                setResult(RESULT_OK, buildRedactedResultIntent(p.alert, p.signals))
                                finish()
                            },
                            onReplay = {
                                val name = LockScreenGuard.visibleRelativeName(
                                    TrustedContactStore(this).load().name,
                                    refreshLockState(),
                                )
                                vm.replayAlert(p.alert, p.signals, name)
                            },
                        )
                    }
                    is QuestionViewModel.Phase.Unrecognized -> StatusScreen(
                        title = "İnceleme Yapılamadı",
                        subtitle = p.message,
                        badgeSymbol = "?",
                        onRetry = { startFlow(forceRestart = true) },
                        onClose = {
                            setResult(RESULT_OK, buildRedactedResultIntent(null, emptySet()))
                            finish()
                        },
                    )
                    is QuestionViewModel.Phase.Failed -> StatusScreen(
                        title = "Bir sorun oldu",
                        subtitle = p.message,
                        badgeSymbol = "!",
                        onRetry = { startFlow(forceRestart = true) },
                        onClose = {
                            setResult(RESULT_OK, buildRedactedResultIntent(null, emptySet()))
                            finish()
                        },
                    )
                }
            }
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startFlow()
        } else {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshLockState()
    }

    /** Handles singleTop re-delivery (e.g. a new post-call full-screen notification arriving). */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        refreshLockState()
        val postCall = intent.getBooleanExtra(EXTRA_POST_CALL, false)
        vm.configure(postCall, forceRestart = true)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startFlow(forceRestart = true)
        }
    }

    companion object {
        const val EXTRA_POST_CALL = "extra_post_call"
        const val EXTRA_RESULT_ALERT = "extra_result_alert"
        const val EXTRA_RESULT_SIGNALS = "extra_result_signals"
        const val QUESTION = "Arayan kendini polis, savcı ya da banka görevlisi olarak tanıttı mı? " +
            "Sizden para, altın ya da bilgi istedi mi?"
        const val MANUAL_QUESTION = "Size ne söylediler? Polis, savcı ya da banka gibi mi konuştular, " +
            "para veya şifre istediler mi? Rahatça anlatın, dinliyorum."

        /**
         * Builds a strictly redacted ActivityResult Intent containing ONLY sanitized [Alert]
         * and allowlisted [com.uyanik.app.ml.Decision.SIGNALS] codes.
         * Never includes raw transcripts, contact names, phone numbers, or sensitive identifiers.
         */
        fun buildRedactedResultIntent(alert: Alert?, signals: Set<String>): Intent {
            val sanitized = CallResultSanitizer.sanitize(alert?.name, signals)
            return Intent().apply {
                sanitized.alert?.let { putExtra(EXTRA_RESULT_ALERT, it.name) }
                putStringArrayListExtra(EXTRA_RESULT_SIGNALS, ArrayList(sanitized.signals))
            }
        }
    }
}
