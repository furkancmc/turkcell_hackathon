/*
 * Copyright 2026 Uyanık Contributors
 *
 * Conversation message hierarchy and input-bar composition adapted from Android Compose Samples
 * (Jetchat — https://github.com/android/compose-samples/tree/main/Jetchat, Apache License 2.0).
 */
package com.uyanik.app.ui.prototype

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uyanik.app.ml.ActiveModel
import com.uyanik.app.ml.Alert
import com.uyanik.app.ml.Decision
import com.uyanik.app.ml.LocalAiDiagnosticEvent
import com.uyanik.app.ml.LocalAiDiagnostics
import com.uyanik.app.ml.LocalAiEngine
import com.uyanik.app.ml.ModelIdleCoordinator
import com.uyanik.app.safety.GuidanceKind
import com.uyanik.app.safety.GuidanceOrigin
import com.uyanik.app.safety.RedactedProtectionSummary
import com.uyanik.app.safety.SafetyGuidanceEngine
import com.uyanik.app.safety.SafetyHandoffAction
import com.uyanik.app.safety.StructuredProtectionExplanation
import com.uyanik.app.ui.UyanikColors
import com.uyanik.app.ui.UyanikShapes
import com.uyanik.app.ui.VoiceInputGuard
import com.uyanik.app.url.UrlNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Pure UI-layer input scope guard for Uyanık Asistan text mode.
 * Prevents the phone-call classifier from silently evaluating unsupported URL/SMS strings or
 * low-information short inputs ("alo", "duyamıyorum") and emitting misleading GREEN/RED decisions.
 */
object AssistantInputPolicy {
    sealed interface Decision {
        data object AllowCallClassifier : Decision
        data object Unusable : Decision
        data object TooShort : Decision
        data object UnsupportedUrlOrSms : Decision
    }

    private val URL_REGEX = Regex(
        pattern = "(https?://|www\\.|bit\\.ly|tinyurl|t\\.co|[a-z0-9-]+\\.(xyz|top|cc|info|click|shop|online|link|com\\.tr|gov\\.tr))",
        option = RegexOption.IGNORE_CASE,
    )

    fun evaluate(rawText: String?): Decision {
        if (!VoiceInputGuard.isUsableTranscript(rawText)) return Decision.Unusable
        val trimmed = rawText!!.trim()
        if (URL_REGEX.containsMatchIn(trimmed)) return Decision.UnsupportedUrlOrSms
        val words = trimmed.split(Regex("\\s+")).filter { w -> w.any { it.isLetterOrDigit() } }
        if (words.size < 3) return Decision.TooShort
        return Decision.AllowCallClassifier
    }
}

enum class AssistantVoiceUiState(
    val statusTitle: String,
    val guidance: String,
    val buttonLabel: String,
) {
    IDLE(
        statusTitle = "Sesli Danışma Hazır",
        guidance = "Mikrofona dokunun, yaşadığınız görüşmeyi kendi sözlerinizle anlatın.",
        buttonLabel = "Sesli Anlat",
    ),
    LISTENING(
        statusTitle = "Sizi dinliyorum...",
        guidance = "Rahatça konuşun, sesiniz yalnızca cihaz içinde işlenir.",
        buttonLabel = "Dinleniyor...",
    ),
    PROCESSING(
        statusTitle = "Cihaz içinde inceliyorum...",
        guidance = "Lütfen kısa bir süre bekleyin.",
        buttonLabel = "İnceleniyor...",
    ),
    RETRY(
        statusTitle = "Sesinizi anlayamadım",
        guidance = "Lütfen tekrar deneyin veya aşağıdan yazarak sorun.",
        buttonLabel = "Tekrar Dene",
    ),
}

data class AssistantMessage(
    val id: Int,
    val fromUser: Boolean,
    val text: String,
    val riskTag: String? = null,
    val riskAlert: Alert? = null,
    val origin: GuidanceOrigin = GuidanceOrigin.GENERAL_ASSISTANCE,
    val kind: GuidanceKind = GuidanceKind.EDUCATIONAL_GUIDE,
    val retrySourceText: String? = null,
    val handoffActions: List<SafetyHandoffAction> = emptyList(),
)

/**
 * Pure, deterministic FAQ helper for trusted-family questions (Version 3.5).
 * NEVER reads TrustedContactStore or exposes stored contact names/phone numbers.
 */
internal fun familyHelpFaqReply(cleaned: String): String? {
    val lower = cleaned.lowercase(java.util.Locale.forLanguageTag("tr-TR"))
    val asksAboutFamily = listOf(
        "güvenilir yakın", "guvenilir yakin", "yakın ekle", "yakin ekle",
        "yakınımı sil", "yakinimi sil", "yakın sil", "yakin sil",
        "ailem", "yardım iste", "yardim iste", "ne paylaşılır", "ne paylasilir",
    ).any { lower.contains(it) }
    if (!asksAboutFamily) return null
    val asksDeleteOrEdit = Regex("\\b(sil|silmek|silebilirim|kaldır|kaldir|düzenle|duzenle|değiştir|degistir|güncelle|guncelle)\\b")
        .containsMatchIn(lower)
    return when {
        lower.contains("paylaş") || lower.contains("paylas") || lower.contains("gönder") || lower.contains("gonder") ->
            "Yardım isteği gönderdiğinizde yalnızca kısa, genel bir yardım metniyle telefonunuzun kendi SMS uygulaması açılır. Ham SMS içeriği, bağlantılar ve konum bilgisi paylaşılmaz; otomatik gönderim yoktur."
        asksDeleteOrEdit ->
            "Kayıtlı yakınınızı düzenlemek veya silmek için alt menüden Aile sekmesini açın. Her iki işlemde de sizden açık onay istenir ve değişiklik yalnızca cihazınızda yapılır."
        lower.contains("ekle") ->
            "Güvenilir yakın eklemek için alt menüden Aile sekmesine dokunun ve 'Yakın Ekle' düğmesini kullanın. Ad ve numara yalnızca telefonunuzda AES-256-GCM ile şifreli saklanır."
        else ->
            "Aile sekmesi, şüphelendiğiniz bir durumda tek onaylı şekilde güvendiğiniz bir yakını aramanızı veya hazır SMS ekranını açmanızı sağlar. Kayıtlı kişi bilgileriniz gizliliğiniz için Asistan ile paylaşılmaz; tüm yönetim Aile sekmesindedir."
    }
}

/**
 * Pure, testable formatting helper for explicit local model availability status.
 */
internal fun modelAvailabilityLabelTr(activeModel: ActiveModel, isDisposed: Boolean): String = when {
    isDisposed -> "Model durumu: Kullanılamıyor"
    activeModel == ActiveModel.NONE -> "Model durumu: Hazır (gerektiğinde yüklenir)"
    activeModel == ActiveModel.ASR -> "Model durumu: Ses tanıma (SEDA) bellekte"
    activeModel == ActiveModel.CLASSIFIER -> "Model durumu: Çağrı modeli (clf4) bellekte"
    else -> "Model durumu: Hazır"
}

/**
 * Calm, trustworthy Uyanık Asistan experience:
 * - Zero robot avatars, zero AI sparkles, zero gradients, zero cloud/network calls.
 * - Explicitly discloses it is NOT a generative LLM; runs only on-device SEDA ASR & clf4 ONNX.
 * - Microphone launches the existing hardened QuestionActivity (single voice/ASR/TTS session path).
 * - Text input reuses LocalAiEngine.shared + VoiceInputGuard + Decision strictly offline on-device.
 * - Private messages remain transient in memory only (never persisted or saved in rememberSaveable).
 */
@Composable
fun AssistantScreen(
    onLaunchVoiceAssistant: () -> Unit,
    contextSummary: RedactedProtectionSummary? = null,
    contextNonce: Int = 0,
    onClearContext: (() -> Unit)? = null,
    onHandoffAction: ((SafetyHandoffAction) -> Unit)? = null,
    onAnalysisComplete: ((Alert, Set<String>) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val scrollState = rememberScrollState()

    var inputText by remember { mutableStateOf("") }
    var voiceUiState by remember { mutableStateOf(AssistantVoiceUiState.IDLE) }
    var isAnalyzingText by remember { mutableStateOf(false) }
    var isPreparingFirstRunModel by remember { mutableStateOf(false) }
    var isReleasingModel by remember { mutableStateOf(false) }
    var currentActiveModel by remember { mutableStateOf(LocalAiEngine.shared.activeModel) }
    var modelStatusText by remember {
        mutableStateOf(
            modelAvailabilityLabelTr(
                LocalAiEngine.shared.activeModel,
                LocalAiEngine.shared.isDisposed,
            )
        )
    }
    LaunchedEffect(Unit) {
        currentActiveModel = LocalAiEngine.shared.activeModel
        modelStatusText = modelAvailabilityLabelTr(currentActiveModel, LocalAiEngine.shared.isDisposed)
    }
    val messages = remember { mutableStateListOf<AssistantMessage>() }
    var nextId by remember { mutableIntStateOf(1) }

    LaunchedEffect(contextNonce) {
        if (contextNonce > 0 && contextSummary != null) {
            scrollState.animateScrollTo(0)
        }
    }

    fun submitLocalText(rawText: String, addUserBubble: Boolean = true) {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty() || isAnalyzingText) return
        keyboard?.hide()
        if (addUserBubble) {
            messages.add(AssistantMessage(id = nextId++, fromUser = true, text = cleaned))
            inputText = ""
        }

        val familyFaq = familyHelpFaqReply(cleaned)
        if (familyFaq != null) {
            messages.add(
                AssistantMessage(
                    id = nextId++,
                    fromUser = false,
                    text = familyFaq,
                    riskTag = "AİLE VE GİZLİLİK REHBERİ",
                    origin = GuidanceOrigin.GENERAL_ASSISTANCE,
                    kind = GuidanceKind.EDUCATIONAL_GUIDE,
                )
            )
            return
        }

        when (AssistantInputPolicy.evaluate(cleaned)) {
            AssistantInputPolicy.Decision.Unusable -> {
                messages.add(
                    AssistantMessage(
                        id = nextId++,
                        fromUser = false,
                        text = VoiceInputGuard.UNRECOGNIZED_SPEECH_MESSAGE,
                        riskTag = "İNCELEME YAPILAMADI",
                        origin = GuidanceOrigin.GENERAL_ASSISTANCE,
                        kind = GuidanceKind.UNVERIFIED,
                    )
                )
                return
            }
            AssistantInputPolicy.Decision.UnsupportedUrlOrSms -> {
                messages.add(
                    AssistantMessage(
                        id = nextId++,
                        fromUser = false,
                        text = "Bağlantı veya kısa mesaj incelemesi çağrı modeliyle yapılmaz. " +
                            "Lütfen Koruma sekmesindeki 'Mesaj Kontrolü' veya 'Bağlantı Kontrolü' ekranlarını kullanın. " +
                            "Tanımadığınız bağlantılara dokunmayın, şifre veya kart bilgisi girmeyin ve emin değilseniz bir yakınınıza danışın.",
                        riskTag = "KORUMA SEKMESİNDEN İNCELEYİN",
                        origin = GuidanceOrigin.GENERAL_ASSISTANCE,
                        kind = GuidanceKind.EDUCATIONAL_GUIDE,
                        handoffActions = listOf(
                            SafetyHandoffAction.OpenSmsCheck,
                            SafetyHandoffAction.OpenUrlCheck,
                        ),
                    )
                )
                return
            }
            AssistantInputPolicy.Decision.TooShort -> {
                messages.add(
                    AssistantMessage(
                        id = nextId++,
                        fromUser = false,
                        text = "Güvenilir bir inceleme için biraz daha bilgi gerekiyor. " +
                            "Lütfen arayan kişinin size ne söylediğini 1–2 kısa cümleyle yazın veya Sesli Anlat düğmesini kullanın.",
                        riskTag = "DAHA FAZLA BİLGİ GEREKLİ",
                        origin = GuidanceOrigin.GENERAL_ASSISTANCE,
                        kind = GuidanceKind.UNVERIFIED,
                    )
                )
                return
            }
            AssistantInputPolicy.Decision.AllowCallClassifier -> Unit
        }

        isAnalyzingText = true
        isPreparingFirstRunModel = !java.io.File(context.noBackupFilesDir, "ml_cache/model.onnx").exists()
        voiceUiState = AssistantVoiceUiState.PROCESSING
        ModelIdleCoordinator.shared.notifyActive()
        scope.launch {
            val t0 = System.currentTimeMillis()
            val outcome = withContext(Dispatchers.Default) {
                try {
                    val (signals, _) = LocalAiEngine.shared.runClassifier(context, cleaned)
                    val alert = Decision.decide(signals)
                    val formatted = formatLocalAnalysisReply(alert, signals)
                    LocalAiDiagnostics.record(
                        event = LocalAiDiagnosticEvent.CLASSIFIER_RUN_SUCCESS,
                        model = ActiveModel.CLASSIFIER,
                        durationMs = System.currentTimeMillis() - t0,
                    )
                    AssistantMessage(
                        id = 0,
                        fromUser = false,
                        text = formatted.third,
                        riskTag = formatted.first,
                        riskAlert = formatted.second,
                        origin = GuidanceOrigin.CALL_PROTECTION,
                        kind = GuidanceKind.MODEL_CLASSIFIER,
                    ) to (alert to signals)
                } catch (_: Exception) {
                    LocalAiDiagnostics.record(
                        event = LocalAiDiagnosticEvent.CLASSIFIER_RUN_FAILURE,
                        model = LocalAiEngine.shared.activeModel,
                        durationMs = System.currentTimeMillis() - t0,
                    )
                    // Honest inference failure: never emit misleading preview/safe verdict.
                    AssistantMessage(
                        id = 0,
                        fromUser = false,
                        text = "Yerel sınıflandırma modeli şu anda çalıştırılamadı. " +
                            "Bu durum metnin güvenli veya riskli olduğu anlamına gelmez. " +
                            "Lütfen tekrar deneyin ya da Koruma sekmesindeki araçları kullanın.",
                        riskTag = "İNCELEME TAMAMLANAMADI",
                        riskAlert = null,
                        origin = GuidanceOrigin.CALL_PROTECTION,
                        kind = GuidanceKind.UNVERIFIED,
                        retrySourceText = cleaned,
                    ) to null
                }
            }
            val msg = outcome.first.copy(id = nextId++)
            messages.add(msg)
            outcome.second?.let { (alert, signals) ->
                onAnalysisComplete?.invoke(alert, signals)
            }
            currentActiveModel = LocalAiEngine.shared.activeModel
            modelStatusText = modelAvailabilityLabelTr(
                currentActiveModel,
                LocalAiEngine.shared.isDisposed,
            )
            isPreparingFirstRunModel = false
            isAnalyzingText = false
            voiceUiState = AssistantVoiceUiState.IDLE
            ModelIdleCoordinator.shared.scheduleIdleRelease()
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(UyanikColors.WarmCream)
            .imePadding(),
    ) {
        UyanikCockpitHeader("UYANIK ASİSTAN")
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column {
                    Text(
                        text = "Aklınıza takılan bir konuda size yardımcı olayım.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = UyanikColors.MutedSlate,
                )
                Text(
                    text = "Bu yardımcı üretken bir sohbet botu değildir; yalnızca cihaz içi ses tanıma (SEDA) ve çağrı sınıflandırma (clf4) modellerini çalıştırır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = UyanikColors.MutedSlate,
                )
            }

            // 1b. Structured Redacted Protection Explanation (when routed from Protect)
            if (contextSummary != null) {
                val explanation = remember(contextSummary) {
                    SafetyGuidanceEngine.buildStructuredExplanation(contextSummary)
                }
                StructuredProtectionExplanationCard(
                    explanation = explanation,
                    onClose = onClearContext,
                    onHandoff = onHandoffAction,
                )
            }

            // 2. Voice Interaction Panel (Connected to existing QuestionActivity)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                        stateDescription = voiceUiState.statusTitle
                    },
                shape = UyanikShapes.large,
                color = UyanikColors.CardWhite,
                border = BorderStroke(1.dp, UyanikColors.CardBorder),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = voiceUiState.statusTitle,
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleLarge,
                        color = UyanikColors.DeepInk,
                    )
                    Text(
                        text = voiceUiState.guidance,
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.MutedSlate,
                    )
                    Text(
                        text = modelStatusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = UyanikColors.TrustNavy,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (currentActiveModel != ActiveModel.NONE && !isAnalyzingText && !isReleasingModel) {
                        TextButton(
                            shape = UyanikShapes.medium,
                            onClick = {
                                isReleasingModel = true
                                ModelIdleCoordinator.shared.cancelPending()
                                scope.launch {
                                    val prev = currentActiveModel
                                    LocalAiEngine.shared.releaseIdle()
                                    LocalAiDiagnostics.record(
                                        event = LocalAiDiagnosticEvent.MANUAL_RELEASE,
                                        model = prev,
                                    )
                                    currentActiveModel = LocalAiEngine.shared.activeModel
                                    modelStatusText = modelAvailabilityLabelTr(
                                        currentActiveModel,
                                        LocalAiEngine.shared.isDisposed,
                                    )
                                    isReleasingModel = false
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = "Bellekteki Modeli Serbest Bırak",
                                color = UyanikColors.MutedSlate,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Button(
                        onClick = { onLaunchVoiceAssistant() },
                        enabled = !isAnalyzingText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .semantics {
                                contentDescription = "Sesli incelemeyi başlat. Mikrofon yalnızca cihaz içinde çalışır."
                            },
                        shape = UyanikShapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = UyanikColors.TrustNavy,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(
                            imageVector = UyanikIcons.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.size(10.dp))
                        Text(
                            text = voiceUiState.buttonLabel,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (voiceUiState == AssistantVoiceUiState.RETRY) {
                        OutlinedButton(
                            onClick = { onLaunchVoiceAssistant() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp),
                            shape = UyanikShapes.medium,
                        ) {
                            Text("Tekrar Dene", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 3. Suggested Quick-Start Questions (Visible before or alongside conversation)
            if (messages.isEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "HIZLI BAŞLANGIÇ SORULARI",
                        modifier = Modifier.semantics { heading() },
                        color = UyanikColors.MutedSlate,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    )
                    Surface(
                        shape = UyanikShapes.large,
                        color = UyanikColors.CardWhite,
                        border = BorderStroke(1.dp, UyanikColors.CardBorder),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ASSISTANT_SUGGESTED_QUESTIONS.forEachIndexed { idx, prompt ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .background(UyanikColors.CardWhite, UyanikShapes.medium)
                                        .stripe(if (idx % 2 == 0) UyanikColors.TrustNavy else UyanikColors.BrandAmber, 3)
                                        .clickable(enabled = !isAnalyzingText) {
                                            submitLocalText(prompt)
                                        }
                                        .semantics {
                                            role = Role.Button
                                            contentDescription = "Hızlı soru gönder: $prompt"
                                        }
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = prompt,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 12.dp),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = UyanikColors.DeepInk,
                                    )
                                    Icon(
                                        imageVector = UyanikIcons.ChevronRight,
                                        contentDescription = null,
                                        tint = UyanikColors.MutedSlate,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                if (idx < ASSISTANT_SUGGESTED_QUESTIONS.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = UyanikColors.CardBorder,
                                        modifier = Modifier.padding(horizontal = 18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // 4. Scrollable Local Conversation Area (Jetchat-inspired message hierarchy)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "GÖRÜŞME İNCELEMESİ",
                            modifier = Modifier.semantics { heading() },
                            color = UyanikColors.MutedSlate,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        )
                        TextButton(
                            shape = UyanikShapes.medium,
                            onClick = { messages.clear() },
                            enabled = !isAnalyzingText,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = "Temizle",
                                color = UyanikColors.TrustNavy,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    messages.forEach { msg ->
                        AssistantMessageRow(
                            msg = msg,
                            onRetry = { retryText -> submitLocalText(retryText, addUserBubble = false) },
                            onHandoff = onHandoffAction,
                        )
                    }
                    if (isAnalyzingText) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { liveRegion = LiveRegionMode.Polite },
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (isPreparingFirstRunModel) {
                                    "Yerel model ilk kez hazırlanıyor, lütfen bekleyin..."
                                } else {
                                    "Cihaz içinde inceliyorum..."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = UyanikColors.TrustNavy,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (isPreparingFirstRunModel) {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = UyanikColors.TrustNavy,
                                    trackColor = UyanikColors.TrustNavySoft,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
        }

        // 5. Clean Accessible Text Input Bar (Bottom-docked above navigation bar)
        Surface(
            color = UyanikColors.CardWhite,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                HorizontalDivider(thickness = 1.dp, color = UyanikColors.CardBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = UrlNormalizer.safeTruncate(it, 2048) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp),
                        placeholder = {
                            Text(
                                text = "Yaşadığınızı kısaca yazın...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = UyanikColors.MutedSlate,
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyLarge,
                        singleLine = false,
                        maxLines = 3,
                        shape = UyanikShapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = UyanikColors.TrustNavy,
                            unfocusedBorderColor = UyanikColors.CardBorder,
                            focusedContainerColor = UyanikColors.WarmCream,
                            unfocusedContainerColor = UyanikColors.WarmCream,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submitLocalText(inputText) }),
                    )
                    Button(
                        onClick = { submitLocalText(inputText) },
                        enabled = inputText.isNotBlank() && !isAnalyzingText,
                        modifier = Modifier
                            .heightIn(min = 56.dp)
                            .semantics { contentDescription = "Yazılan metni cihaz içinde incele" },
                        shape = UyanikShapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = UyanikColors.TrustNavy,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(
                            imageVector = UyanikIcons.Send,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StructuredProtectionExplanationCard(
    explanation: StructuredProtectionExplanation,
    onClose: (() -> Unit)?,
    onHandoff: ((SafetyHandoffAction) -> Unit)?,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = UyanikShapes.large,
        color = UyanikColors.TrustNavySoft,
        border = BorderStroke(1.dp, UyanikColors.TrustNavy.copy(alpha = 0.28f)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "KORUMA SONUCU AÇIKLAMASI",
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                    color = UyanikColors.TrustNavy,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                )
                if (onClose != null) {
                    TextButton(
                        shape = UyanikShapes.medium,
                        onClick = onClose,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Kapat", color = UyanikColors.TrustNavy, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text(
                text = "Yalnızca özet risk bilgisi aktarıldı; ham mesaj metni veya tam bağlantı paylaşılmadı.",
                style = MaterialTheme.typography.bodySmall,
                color = UyanikColors.MutedSlate,
            )
            GuidanceOriginAndKindRow(origin = explanation.origin, kind = explanation.kind)
            Text(
                text = explanation.headlineTr,
                style = MaterialTheme.typography.titleLarge,
                color = UyanikColors.DeepInk,
                fontWeight = FontWeight.Bold,
            )
            if (explanation.summary.safeHostOnly != null) {
                Text(
                    text = "Alan adı (yalnızca özet): ${explanation.summary.safeHostOnly}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UyanikColors.TrustNavy,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text = "Bu sonuç ne anlama gelir?",
                style = MaterialTheme.typography.labelLarge,
                color = UyanikColors.DeepInk,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = explanation.whatItMeansTr,
                style = MaterialTheme.typography.bodyMedium,
                color = UyanikColors.DeepInk,
            )
            if (explanation.indicatorExplanationsTr.isNotEmpty()) {
                Text(
                    text = "Katkı sağlayan işaretler:",
                    style = MaterialTheme.typography.labelLarge,
                    color = UyanikColors.DeepInk,
                    fontWeight = FontWeight.Bold,
                )
                explanation.indicatorExplanationsTr.forEach { line ->
                    Text(
                        text = "• $line",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.DeepInk,
                    )
                }
            }
            Text(
                text = "Bu inceleme neyi gösterir?",
                style = MaterialTheme.typography.labelLarge,
                color = UyanikColors.DeepInk,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = explanation.whatItEstablishesTr,
                style = MaterialTheme.typography.bodyMedium,
                color = UyanikColors.MutedSlate,
            )
            Text(
                text = "Neyi kanıtlamaz?",
                style = MaterialTheme.typography.labelLarge,
                color = UyanikColors.DeepInk,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = explanation.whatItDoesNotEstablishTr,
                style = MaterialTheme.typography.bodyMedium,
                color = UyanikColors.MutedSlate,
            )
            if (explanation.whyUnknownTr != null) {
                Text(
                    text = "Neden değerlendirilemedi?",
                    style = MaterialTheme.typography.labelLarge,
                    color = UyanikColors.CautionAmberDark,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = explanation.whyUnknownTr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = UyanikColors.DeepInk,
                )
            }
            Text(
                text = "Şimdi ne yapabilirsiniz?",
                style = MaterialTheme.typography.labelLarge,
                color = UyanikColors.DeepInk,
                fontWeight = FontWeight.Bold,
            )
            explanation.nextStepsTr.forEach { step ->
                Text(
                    text = "• $step",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UyanikColors.DeepInk,
                )
            }
            if (onHandoff != null) {
                val lessonId = explanation.recommendedLessonId
                if (lessonId != null) {
                    OutlinedButton(
                        onClick = { onHandoff(SafetyHandoffAction.OpenAcademyLesson(lessonId)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = UyanikShapes.medium,
                    ) {
                        Text("İlgili Kısa Eğitimi Aç", fontWeight = FontWeight.SemiBold)
                    }
                }
                OutlinedButton(
                    onClick = {
                        onHandoff(
                            SafetyHandoffAction.OpenFamilyHelp(
                                category = explanation.summary.category,
                                source = explanation.summary.source,
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = UyanikShapes.medium,
                ) {
                    Text("Yakınımdan Yardım İste", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun AssistantMessageRow(
    msg: AssistantMessage,
    onRetry: (String) -> Unit,
    onHandoff: ((SafetyHandoffAction) -> Unit)?,
) {
    val bg = when {
        msg.fromUser -> UyanikColors.TrustNavy
        msg.riskAlert == Alert.RED -> UyanikColors.DangerRedSoft
        msg.riskAlert == Alert.YELLOW -> UyanikColors.CautionAmberSoft
        msg.riskAlert == Alert.GREEN -> UyanikColors.SafeGreenSoft
        else -> UyanikColors.CardWhite
    }
    val border = when {
        msg.fromUser -> UyanikColors.TrustNavy
        msg.riskAlert == Alert.RED -> UyanikColors.DangerRedBorder
        msg.riskAlert == Alert.YELLOW -> UyanikColors.CautionAmberBorder
        msg.riskAlert == Alert.GREEN -> UyanikColors.SafeGreenBorder
        else -> UyanikColors.CardBorder
    }
    val textColor = if (msg.fromUser) Color.White else UyanikColors.DeepInk
    val tagColor = when (msg.riskAlert) {
        Alert.RED -> UyanikColors.DangerRed
        Alert.YELLOW -> UyanikColors.CautionAmberDark
        Alert.GREEN -> UyanikColors.SafeGreen
        null -> UyanikColors.TrustNavy
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .semantics(mergeDescendants = true) {
                    if (!msg.fromUser) liveRegion = LiveRegionMode.Polite
                },
            shape = UyanikShapes.medium,
            color = bg,
            border = BorderStroke(1.dp, border),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!msg.fromUser) {
                    GuidanceOriginAndKindRow(origin = msg.origin, kind = msg.kind)
                }
                Text(
                    text = if (msg.fromUser) "SİZ" else (msg.riskTag ?: "UYANIK ASİSTAN"),
                    color = if (msg.fromUser) Color.White.copy(alpha = 0.8f) else tagColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                )
                Text(
                    text = msg.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = textColor,
                )
                if (!msg.fromUser && msg.retrySourceText != null) {
                    OutlinedButton(
                        onClick = { onRetry(msg.retrySourceText) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = UyanikShapes.medium,
                    ) {
                        Text("Tekrar Dene", fontWeight = FontWeight.Bold)
                    }
                }
                if (!msg.fromUser && msg.handoffActions.isNotEmpty() && onHandoff != null) {
                    msg.handoffActions.forEach { action ->
                        OutlinedButton(
                            onClick = { onHandoff(action) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = UyanikShapes.medium,
                        ) {
                            Text(handoffLabelTr(action), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (!msg.fromUser) {
                    Text(
                        text = "Cihaz içi yerel inceleme • İnternet kullanılmadı",
                        color = UyanikColors.MutedSlate,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

private fun formatLocalAnalysisReply(
    alert: Alert,
    signals: Set<String>,
): Triple<String, Alert, String> {
    val details = if (signals.isNotEmpty()) {
        "\n\nFark edilen işaretler:\n" + signals.joinToString("\n") { s ->
            "• " + (Decision.DESCRIPTIONS[s] ?: s)
        }
    } else {
        ""
    }
    return when (alert) {
        Alert.RED -> Triple(
            "YÜKSEK RİSK — DİKKAT",
            Alert.RED,
            "Bu ifadelerde ciddi dolandırıcılık belirtileri var. Para, altın veya şifre paylaşmayın; telefonu kapatıp güvendiğiniz bir yakınınızı arayın.$details",
        )
        Alert.YELLOW -> Triple(
            "DİKKATLİ OLUN",
            Alert.YELLOW,
            "Bu ifadelerde şüpheli işaretler görüldü. Emin olmadan kişisel bilgi veya şifre paylaşmayın; bir yakınınıza danışın.$details",
        )
        Alert.GREEN -> Triple(
            "BİLİNEN TEHDİT BULUNAMADI",
            Alert.GREEN,
            "Yazdığınız metinde bilinen bir dolandırıcılık işareti görülmedi. Yine de para, altın veya şifre isteyenlere karşı dikkatli olun.",
        )
    }
}
