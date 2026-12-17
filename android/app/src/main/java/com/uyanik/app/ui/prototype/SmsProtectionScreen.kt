/*
 * Copyright 2026 Uyanık Contributors
 *
 * Phase 3.2.1 SMS Protection screen in the unified "Sakin Güven" editorial design system.
 *
 * Privacy & security invariants:
 * - Zero-permission: clipboard is read ONLY on explicit tap of "Panodan Yapıştır".
 * - External ACTION_SEND shares ONLY pre-fill the input field (never auto-scored or auto-opened)
 *   and show an explicit provenance banner.
 * - Uses in-memory `remember` (NOT `rememberSaveable`) so raw SMS text is never serialized to disk.
 * - Extracted URLs are rendered strictly as NON-CLICKABLE plain text with an explicit HTTPS caveat.
 * - Zero android.util.Log calls.
 */
package com.uyanik.app.ui.prototype

import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uyanik.app.protection.ProtectionProvenance
import com.uyanik.app.protection.UnifiedProtectionMapper
import com.uyanik.app.safety.SafetyHandoffAction
import com.uyanik.app.sms.ExtractedUrl
import com.uyanik.app.sms.SmsAnalysisResult
import com.uyanik.app.sms.SmsAnalyzer
import com.uyanik.app.sms.SmsInput
import com.uyanik.app.sms.SmsIntentSanitizer
import com.uyanik.app.sms.SmsNormalizer
import com.uyanik.app.sms.SmsRiskLevel
import com.uyanik.app.ui.UyanikColors
import com.uyanik.app.ui.UyanikShapes
import com.uyanik.app.ui.UyanikSpacing

@Composable
fun SmsProtectionScreen(
    sharedSmsText: String? = null,
    sharedSmsNonce: Int = 0,
    onBack: () -> Unit,
    onInspectUrl: ((ExtractedUrl, ProtectionProvenance) -> Unit)? = null,
    onAnalysisComplete: ((SmsAnalysisResult, ProtectionProvenance) -> Unit)? = null,
    onHandoff: ((SafetyHandoffAction) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current

    // Transient in-memory state only (never rememberSaveable for raw SMS content)
    var senderText by remember { mutableStateOf("") }
    var bodyText by remember { mutableStateOf("") }
    var fromExternalShare by remember { mutableStateOf(false) }
    var activeProvenance by remember { mutableStateOf(ProtectionProvenance.MANUAL_INPUT) }
    var pasteNotice by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<SmsAnalysisResult?>(null) }

    // Pre-fill ONLY when a new ACTION_SEND share arrives; never auto-score or auto-open URLs.
    LaunchedEffect(sharedSmsNonce) {
        if (sharedSmsNonce > 0 && !sharedSmsText.isNullOrEmpty()) {
            senderText = ""
            bodyText = SmsIntentSanitizer.sanitizeRawString(sharedSmsText, SmsNormalizer.MAX_LENGTH) ?: ""
            fromExternalShare = true
            activeProvenance = ProtectionProvenance.EXTERNAL_SHARE
            pasteNotice = null
            result = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(UyanikColors.WarmCream)
            .padding(horizontal = UyanikSpacing.xl, vertical = UyanikSpacing.lg)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(UyanikSpacing.xl),
    ) {
        // Back navigation row
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(onClick = onBack)
                .semantics {
                    role = Role.Button
                    contentDescription = "Koruma ekranına dön"
                }
                .padding(vertical = 6.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = UyanikIcons.ArrowBack,
                contentDescription = null,
                tint = UyanikColors.TrustNavy,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = "Koruma Ekranına Dön",
                color = UyanikColors.TrustNavy,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }

        // Header
        Column(verticalArrangement = Arrangement.spacedBy(UyanikSpacing.sm)) {
            Text(
                text = "UYANIK · MESAJ KORUMASI",
                color = UyanikColors.TrustNavy,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
            )
            Text(
                text = "Bir Mesaj Geldi",
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineLarge,
                color = UyanikColors.DeepInk,
            )
            Text(
                text = "Şüphelendiğiniz SMS'i buraya yapıştırın. Mesajınız yalnızca cihaz içinde incelenir, kaydedilmez ve internete gönderilmez.",
                style = MaterialTheme.typography.bodyLarge,
                color = UyanikColors.MutedSlate,
            )
        }

        // Provenance banner when text came from external ACTION_SEND share (GLM recommendation)
        if (fromExternalShare) {
            Surface(
                shape = UyanikShapes.medium,
                color = UyanikColors.CautionAmberSoft,
                border = BorderStroke(1.dp, UyanikColors.CautionAmberBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(UyanikSpacing.lg),
                    horizontalArrangement = Arrangement.spacedBy(UyanikSpacing.md),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = UyanikIcons.Info,
                        contentDescription = null,
                        tint = UyanikColors.CautionAmberDark,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "Bu metin başka bir uygulamadan paylaşıldı. İncelemeden önce doğru mesaj olduğunu kontrol edin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.DeepInk,
                    )
                }
            }
        }

        // Input Surface
        Surface(
            shape = UyanikShapes.large,
            color = UyanikColors.CardWhite,
            border = BorderStroke(1.dp, UyanikColors.CardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(UyanikSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(UyanikSpacing.lg),
            ) {
                OutlinedTextField(
                    value = senderText,
                    onValueChange = { next ->
                        senderText = SmsNormalizer.safeTruncate(next, SmsNormalizer.MAX_SENDER_LENGTH)
                    },
                    label = { Text("Gönderen (İsteğe Bağlı)") },
                    placeholder = { Text("Örn. PTT veya +90...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = UyanikColors.TrustNavy,
                        unfocusedBorderColor = UyanikColors.CardBorder,
                        focusedLabelColor = UyanikColors.TrustNavy,
                        focusedTextColor = UyanikColors.DeepInk,
                        unfocusedTextColor = UyanikColors.DeepInk,
                    ),
                )

                OutlinedTextField(
                    value = bodyText,
                    onValueChange = { next ->
                        bodyText = SmsNormalizer.safeTruncate(next, SmsNormalizer.MAX_LENGTH)
                        pasteNotice = null
                    },
                    label = { Text("Mesaj Metni") },
                    placeholder = { Text("Gelen SMS'in tamamını buraya yazın veya yapıştırın...") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = UyanikColors.TrustNavy,
                        unfocusedBorderColor = UyanikColors.CardBorder,
                        focusedLabelColor = UyanikColors.TrustNavy,
                        focusedTextColor = UyanikColors.DeepInk,
                        unfocusedTextColor = UyanikColors.DeepInk,
                    ),
                )

                // Explicit paste action (clipboard is NEVER read automatically)
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clip = cm?.primaryClip
                        val raw = if (clip != null && clip.itemCount > 0) {
                            clip.getItemAt(0).coerceToText(context)?.toString()
                        } else {
                            null
                        }
                        val sanitized = SmsIntentSanitizer.sanitizeRawString(raw, SmsNormalizer.MAX_LENGTH)
                        if (sanitized != null) {
                            bodyText = sanitized
                            fromExternalShare = false
                            activeProvenance = ProtectionProvenance.CLIPBOARD_PASTE
                            result = null
                            pasteNotice = "Panodaki metin kutuya aktarıldı."
                        } else {
                            pasteNotice = "Panoda yapıştırılacak metin bulunamadı."
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = UyanikShapes.medium,
                    border = BorderStroke(1.dp, UyanikColors.TrustNavy),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = UyanikColors.TrustNavy),
                ) {
                    Text(
                        text = "Panodan Yapıştır",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Text(
                    text = pasteNotice
                        ?: "Not: 'Panodan Yapıştır'a dokunduğunuzda telefonunuz 'Uyanık panonuzdan yapıştırdı' uyarısı gösterebilir; bu normaldir.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UyanikColors.MutedSlate,
                )

                // Primary Analyze & Clear buttons
                Button(
                    onClick = {
                        keyboard?.hide()
                        val computed = SmsAnalyzer.analyze(
                            SmsInput(
                                sender = senderText,
                                body = bodyText,
                                fromExternalShare = fromExternalShare,
                            )
                        )
                        result = computed
                        onAnalysisComplete?.invoke(computed, activeProvenance)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = UyanikShapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UyanikColors.TrustNavy,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(
                        text = "Mesajı İncele",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (senderText.isNotEmpty() || bodyText.isNotEmpty() || result != null || fromExternalShare) {
                    OutlinedButton(
                        onClick = {
                            senderText = ""
                            bodyText = ""
                            fromExternalShare = false
                            activeProvenance = ProtectionProvenance.MANUAL_INPUT
                            pasteNotice = null
                            result = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = UyanikShapes.medium,
                        border = BorderStroke(1.dp, UyanikColors.CardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = UyanikColors.DeepInk),
                    ) {
                        Text(
                            text = "Temizle",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }

        // Result Section
        result?.let { analysis ->
            val unified = remember(analysis, activeProvenance) {
                UnifiedProtectionMapper.fromSms(analysis, activeProvenance)
            }
            SmsResultCard(
                analysis = analysis,
                provenance = activeProvenance,
                onInspectUrl = onInspectUrl,
            )
            if (onHandoff != null) {
                ProtectionHandoffBar(unified = unified, onHandoff = onHandoff)
            }
        }

        Spacer(Modifier.height(UyanikSpacing.md))
    }
}

@Composable
private fun SmsResultCard(
    analysis: SmsAnalysisResult,
    provenance: ProtectionProvenance,
    onInspectUrl: ((ExtractedUrl, ProtectionProvenance) -> Unit)?,
) {
    val unified = remember(analysis, provenance) { UnifiedProtectionMapper.fromSms(analysis, provenance) }
    val containerColor = when (analysis.risk) {
        SmsRiskLevel.SAFE -> UyanikColors.SafeGreenSoft
        SmsRiskLevel.SUSPICIOUS -> UyanikColors.CautionAmberSoft
        SmsRiskLevel.HIGH_RISK -> UyanikColors.DangerRedSoft
        SmsRiskLevel.UNKNOWN -> UyanikColors.NeutralSlateSoft
    }
    val borderColor = when (analysis.risk) {
        SmsRiskLevel.SAFE -> UyanikColors.SafeGreenBorder
        SmsRiskLevel.SUSPICIOUS -> UyanikColors.CautionAmberBorder
        SmsRiskLevel.HIGH_RISK -> UyanikColors.DangerRedBorder
        SmsRiskLevel.UNKNOWN -> UyanikColors.NeutralSlateBorder
    }
    val accentColor = when (analysis.risk) {
        SmsRiskLevel.SAFE -> UyanikColors.SafeGreen
        SmsRiskLevel.SUSPICIOUS -> UyanikColors.CautionAmberDark
        SmsRiskLevel.HIGH_RISK -> UyanikColors.DangerRed
        SmsRiskLevel.UNKNOWN -> UyanikColors.MutedSlate
    }
    val statusIcon = when (analysis.risk) {
        SmsRiskLevel.SAFE -> UyanikIcons.ShieldCheck
        SmsRiskLevel.SUSPICIOUS -> UyanikIcons.Warning
        SmsRiskLevel.HIGH_RISK -> UyanikIcons.Warning
        SmsRiskLevel.UNKNOWN -> UyanikIcons.Info
    }

    Column(verticalArrangement = Arrangement.spacedBy(UyanikSpacing.lg)) {
        // Primary verdict surface
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Polite
                    stateDescription = analysis.risk.accessibleStateTr
                },
            shape = UyanikShapes.large,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Column(
                modifier = Modifier.padding(UyanikSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(UyanikSpacing.md),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(UyanikSpacing.lg),
                    verticalAlignment = Alignment.Top,
                ) {
                    Surface(
                        shape = UyanikShapes.medium,
                        color = accentColor,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "${analysis.risk.badgeTr} · ${analysis.confidenceLabel}",
                            color = accentColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                        )
                        Text(
                            text = analysis.risk.titleTr,
                            modifier = Modifier.semantics { heading() },
                            style = MaterialTheme.typography.headlineMedium,
                            color = UyanikColors.DeepInk,
                        )
                    }
                }
                Text(
                    text = analysis.risk.summaryTr,
                    style = MaterialTheme.typography.bodyLarge,
                    color = UyanikColors.DeepInk,
                )
                if (analysis.wasTruncated) {
                    Text(
                        text = "Not: Mesaj çok uzun olduğu için ilk ${SmsNormalizer.MAX_LENGTH} karakter incelendi.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.MutedSlate,
                    )
                }
            }
        }

        // Reasons
        Surface(
            shape = UyanikShapes.large,
            color = UyanikColors.CardWhite,
            border = BorderStroke(1.dp, UyanikColors.CardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(UyanikSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(UyanikSpacing.md),
            ) {
                Text(
                    text = "NEDEN BU SONUÇ VERİLDİ?",
                    modifier = Modifier.semantics { heading() },
                    color = UyanikColors.MutedSlate,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                )
                unified.indicators.forEachIndexed { idx, reason ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        IndicatorKindTag(kind = reason.kind)
                        Text(
                            text = "• ${reason.title}",
                            style = MaterialTheme.typography.titleMedium,
                            color = UyanikColors.DeepInk,
                        )
                        Text(
                            text = reason.detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = UyanikColors.MutedSlate,
                        )
                    }
                    if (idx < unified.indicators.lastIndex) {
                        HorizontalDivider(color = UyanikColors.CardBorder)
                    }
                }
            }
        }

        // Extracted URLs (strictly NON-CLICKABLE plain text)
        if (analysis.extractedUrls.isNotEmpty()) {
            ExtractedUrlsSection(
                urls = analysis.extractedUrls,
                provenance = provenance,
                onInspectUrl = onInspectUrl,
            )
        }

        // Recommended Actions
        Surface(
            shape = UyanikShapes.large,
            color = UyanikColors.CardWhite,
            border = BorderStroke(1.dp, UyanikColors.CardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(UyanikSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(UyanikSpacing.md),
            ) {
                Text(
                    text = "NE YAPMALISINIZ?",
                    modifier = Modifier.semantics { heading() },
                    color = UyanikColors.MutedSlate,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                )
                analysis.recommendedActions.forEach { step ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(UyanikSpacing.sm),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = UyanikIcons.CheckCircle,
                            contentDescription = null,
                            tint = UyanikColors.TrustNavy,
                            modifier = Modifier
                                .padding(top = 3.dp)
                                .size(18.dp),
                        )
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyLarge,
                            color = UyanikColors.DeepInk,
                        )
                    }
                }
            }
        }

        // Limitations
        Text(
            text = "Sınırlamalar: ${analysis.limitations}",
            style = MaterialTheme.typography.bodyMedium,
            color = UyanikColors.MutedSlate,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun ExtractedUrlsSection(
    urls: List<ExtractedUrl>,
    provenance: ProtectionProvenance,
    onInspectUrl: ((ExtractedUrl, ProtectionProvenance) -> Unit)?,
) {
    Surface(
        shape = UyanikShapes.large,
        color = UyanikColors.CardWhite,
        border = BorderStroke(1.dp, UyanikColors.CardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(UyanikSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(UyanikSpacing.md),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(UyanikSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = UyanikIcons.Globe,
                    contentDescription = null,
                    tint = UyanikColors.TrustNavy,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "MESAJDAKİ BAĞLANTILAR (TIKLANAMAZ)",
                    modifier = Modifier.semantics { heading() },
                    color = UyanikColors.MutedSlate,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                )
            }
            Text(
                text = "Güvenliğiniz için bağlantılar devre dışı bırakılmıştır. Bağlantının https:// ile başlaması güvenli olduğu anlamına gelmez.",
                style = MaterialTheme.typography.bodyMedium,
                color = UyanikColors.MutedSlate,
            )
            urls.forEachIndexed { idx, url ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Strictly non-clickable plain Text — no Linkify, no ClickableText, no ACTION_VIEW
                    Text(
                        text = url.raw,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        color = UyanikColors.DeepInk,
                    )
                    Text(
                        text = "Alan adı: ${url.host}" + if (url.flags.isNotEmpty()) {
                            " · İşaretler: ${url.flags.joinToString(", ") { flagLabelTr(it) }}"
                        } else {
                            ""
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.MutedSlate,
                    )
                    if (onInspectUrl != null) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { onInspectUrl(url, provenance) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = UyanikShapes.medium,
                            border = BorderStroke(1.dp, UyanikColors.TrustNavy),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = UyanikColors.TrustNavy),
                        ) {
                            Text(
                                text = "Bağlantıyı Ayrıntılı İncele",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
                if (idx < urls.lastIndex) {
                    HorizontalDivider(color = UyanikColors.CardBorder)
                }
            }
        }
    }
}

private fun flagLabelTr(flag: String): String = when (flag) {
    "IPV4_HOST" -> "IP adresi"
    "AT_USERINFO" -> "@ adres gizleme"
    "PUNYCODE" -> "gizli karakter (xn--)"
    "IDN_HOMOGRAPH" -> "benzer yabancı karakter"
    "URL_SHORTENER" -> "kısaltılmış bağlantı"
    "RISKY_TLD" -> "riskli uzantı"
    "BRAND_LOOKALIKE" -> "kurum adı taklidi"
    "EXTERNAL_LINK" -> "dış bağlantı"
    else -> flag
}
