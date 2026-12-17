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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.uyanik.app.ml.Alert
import com.uyanik.app.ml.Decision
import com.uyanik.app.ml.LocalAiEngine
import com.uyanik.app.ui.UyanikColors
import com.uyanik.app.ui.UyanikShapes
import com.uyanik.app.ui.VoiceInputGuard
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
)

/**
 * Calm, trustworthy Uyanık Asistan experience:
 * - Zero robot avatars, zero AI sparkles, zero gradients, zero cloud/network calls.
 * - Microphone launches the existing hardened QuestionActivity (single voice/ASR/TTS session path).
 * - Text input reuses LocalAiEngine.shared + VoiceInputGuard + Decision strictly offline on-device.
 */
@Composable
fun AssistantScreen(
    onLaunchVoiceAssistant: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val scrollState = rememberScrollState()

    var inputText by remember { mutableStateOf("") }
    var voiceUiState by remember { mutableStateOf(AssistantVoiceUiState.IDLE) }
    var isAnalyzingText by remember { mutableStateOf(false) }
    val messages = remember { mutableStateListOf<AssistantMessage>() }
    var nextId by remember { mutableStateOf(1) }

    fun submitLocalText(rawText: String) {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty() || isAnalyzingText) return
        keyboard?.hide()
        messages.add(AssistantMessage(id = nextId++, fromUser = true, text = cleaned))
        inputText = ""

        when (AssistantInputPolicy.evaluate(cleaned)) {
            AssistantInputPolicy.Decision.Unusable -> {
                messages.add(
                    AssistantMessage(
                        id = nextId++,
                        fromUser = false,
                        text = VoiceInputGuard.UNRECOGNIZED_SPEECH_MESSAGE,
                        riskTag = "İNCELEME YAPILAMADI",
                    )
                )
                return
            }
            AssistantInputPolicy.Decision.UnsupportedUrlOrSms -> {
                messages.add(
                    AssistantMessage(
                        id = nextId++,
                        fromUser = false,
                        text = "Bağlantı veya kısa mesaj incelemesi bu sürümde yerel çağrı modeliyle yapılmaz. " +
                            "Tanımadığınız bağlantılara dokunmayın, şifre veya kart bilgisi girmeyin ve emin değilseniz bir yakınınıza danışın.",
                        riskTag = "BAĞLANTI İNCELEMESİ DESTEKLENMİYOR",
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
                    )
                )
                return
            }
            AssistantInputPolicy.Decision.AllowCallClassifier -> Unit
        }

        isAnalyzingText = true
        voiceUiState = AssistantVoiceUiState.PROCESSING
        scope.launch {
            val reply = withContext(Dispatchers.Default) {
                try {
                    val (signals, _) = LocalAiEngine.shared.runClassifier(context, cleaned)
                    val alert = Decision.decide(signals)
                    formatLocalAnalysisReply(alert, signals)
                } catch (_: Exception) {
                    Triple(
                        "YEREL ÖNİZLEME",
                        null,
                        "Bu metin yalnızca cihaz içinde tutulur, internete gönderilmez. " +
                            "Sesli inceleme için yukarıdaki Sesli Anlat düğmesini kullanabilirsiniz.",
                    )
                }
            }
            messages.add(
                AssistantMessage(
                    id = nextId++,
                    fromUser = false,
                    text = reply.third,
                    riskTag = reply.first,
                    riskAlert = reply.second,
                )
            )
            isAnalyzingText = false
            voiceUiState = AssistantVoiceUiState.IDLE
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(UyanikColors.WarmCream),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // 1. Calm Editorial Header
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "ÇEVRİMDIŞI YEREL YARDIMCI",
                    color = UyanikColors.TrustNavy,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                )
                Text(
                    text = "Uyanık Asistan",
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineLarge,
                    color = UyanikColors.DeepInk,
                )
                Text(
                    text = "Aklınıza takılan bir konuda size yardımcı olayım.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = UyanikColors.MutedSlate,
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
                                .heightIn(min = 52.dp),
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
                    Text(
                        text = "GÖRÜŞME İNCELEMESİ",
                        modifier = Modifier.semantics { heading() },
                        color = UyanikColors.MutedSlate,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    )
                    messages.forEach { msg ->
                        AssistantMessageRow(msg)
                    }
                    if (isAnalyzingText) {
                        Text(
                            text = "Cihaz içinde inceliyorum...",
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            style = MaterialTheme.typography.bodyMedium,
                            color = UyanikColors.TrustNavy,
                            fontWeight = FontWeight.SemiBold,
                        )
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
                        onValueChange = { inputText = it },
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
private fun AssistantMessageRow(msg: AssistantMessage) {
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
