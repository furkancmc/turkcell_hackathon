/*
 * Copyright 2026 Uyanık Contributors
 *
 * Phase 3.2.2 URL Protection screen in the unified "Sakin Güven" editorial design system.
 *
 * Privacy & security invariants:
 * - Zero-permission: offline deterministic inspection only, no network calls.
 * - Clipboard is read ONLY on explicit tap of "Panodan Yapıştır".
 * - Uses in-memory `remember` (NOT `rememberSaveable`) so entered URLs are not serialized to disk.
 * - Original and normalized URLs are strictly NON-CLICKABLE plain text (no ACTION_VIEW, no WebView).
 * - Explicit HTTPS caveat: HTTPS does not guarantee legitimacy.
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
import com.uyanik.app.ui.UyanikColors
import com.uyanik.app.ui.UyanikShapes
import com.uyanik.app.ui.UyanikSpacing
import com.uyanik.app.url.UrlAnalysisResult
import com.uyanik.app.url.UrlAnalyzer
import com.uyanik.app.url.UrlNormalizer
import com.uyanik.app.url.UrlRiskLevel

@Composable
fun UrlProtectionScreen(
    onBack: () -> Unit,
    prefillUrl: String? = null,
    prefillNonce: Int = 0,
    provenance: ProtectionProvenance = ProtectionProvenance.MANUAL_INPUT,
    originNote: String? = null,
    onAnalysisComplete: ((UrlAnalysisResult, ProtectionProvenance, String?) -> Unit)? = null,
    onHandoff: ((SafetyHandoffAction) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current

    // Transient in-memory state only (never rememberSaveable for user-entered URLs)
    var urlText by remember { mutableStateOf("") }
    var activeProvenance by remember { mutableStateOf(ProtectionProvenance.MANUAL_INPUT) }
    var activeOriginNote by remember { mutableStateOf<String?>(null) }
    var pasteNotice by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<UrlAnalysisResult?>(null) }

    // Pre-fill ONLY when routed from SMS or another internal source; never auto-score or auto-open.
    LaunchedEffect(prefillNonce) {
        if (prefillNonce > 0 && !prefillUrl.isNullOrEmpty()) {
            urlText = UrlNormalizer.safeTruncate(prefillUrl, UrlNormalizer.MAX_URL_LENGTH)
            activeProvenance = provenance
            activeOriginNote = originNote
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
                text = "UYANIK · BAĞLANTI KORUMASI",
                color = UyanikColors.TrustNavy,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
            )
            Text(
                text = "Bir Bağlantı Kontrol Et",
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineLarge,
                color = UyanikColors.DeepInk,
            )
            Text(
                text = "Tıklamadan önce şüphelendiğiniz internet adresini buraya yapıştırın. Bağlantı kesinlikle açılmaz; yalnızca cihaz içinde incelenir.",
                style = MaterialTheme.typography.bodyLarge,
                color = UyanikColors.MutedSlate,
            )
        }

        // Explicit HTTPS caveat banner
        Surface(
            shape = UyanikShapes.medium,
            color = UyanikColors.TrustNavySoft,
            border = BorderStroke(1.dp, UyanikColors.CardBorder),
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
                    tint = UyanikColors.TrustNavy,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "Bağlantının https:// ile başlaması veya kilit simgesi görünmesi, o sitenin güvenli veya resmi olduğu anlamına gelmez.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UyanikColors.DeepInk,
                )
            }
        }

        // Provenance banner when handed off from SMS Protection (or another source)
        activeOriginNote?.let { note ->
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
                        text = "$note. Bağlantı otomatik açılmaz; incelemek için aşağıdaki düğmeye dokunun.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.DeepInk,
                    )
                }
            }
        }

        // Input surface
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
                    value = urlText,
                    onValueChange = { next ->
                        urlText = UrlNormalizer.safeTruncate(next, UrlNormalizer.MAX_URL_LENGTH)
                        pasteNotice = null
                    },
                    label = { Text("İnternet Adresi (URL)") },
                    placeholder = { Text("Örn. https://ornek-site.com") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = UyanikColors.TrustNavy,
                        unfocusedBorderColor = UyanikColors.CardBorder,
                        focusedLabelColor = UyanikColors.TrustNavy,
                        focusedTextColor = UyanikColors.DeepInk,
                        unfocusedTextColor = UyanikColors.DeepInk,
                    ),
                )

                // Explicit paste button (clipboard is NEVER read automatically)
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clip = cm?.primaryClip
                        val raw = if (clip != null && clip.itemCount > 0) {
                            clip.getItemAt(0).coerceToText(context)?.toString()?.trim()
                        } else {
                            null
                        }
                        if (!raw.isNullOrEmpty()) {
                            urlText = UrlNormalizer.safeTruncate(raw, UrlNormalizer.MAX_URL_LENGTH)
                            activeProvenance = ProtectionProvenance.CLIPBOARD_PASTE
                            activeOriginNote = null
                            result = null
                            pasteNotice = "Panodaki adres kutuya aktarıldı."
                        } else {
                            pasteNotice = "Panoda yapıştırılacak adres bulunamadı."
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

                if (pasteNotice != null) {
                    Text(
                        text = pasteNotice!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.MutedSlate,
                    )
                }

                Button(
                    onClick = {
                        keyboard?.hide()
                        val computed = UrlAnalyzer.analyze(urlText)
                        result = computed
                        onAnalysisComplete?.invoke(computed, activeProvenance, activeOriginNote)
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
                        text = "Bağlantıyı İncele",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (urlText.isNotEmpty() || result != null) {
                    OutlinedButton(
                        onClick = {
                            urlText = ""
                            activeProvenance = ProtectionProvenance.MANUAL_INPUT
                            activeOriginNote = null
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

        // Result card
        result?.let { analysis ->
            val unified = remember(analysis, activeProvenance, activeOriginNote) {
                UnifiedProtectionMapper.fromUrl(analysis, activeProvenance, activeOriginNote)
            }
            UrlResultCard(analysis = analysis, provenance = activeProvenance, originNote = activeOriginNote)
            if (onHandoff != null) {
                ProtectionHandoffBar(unified = unified, onHandoff = onHandoff)
            }
        }

        Spacer(Modifier.height(UyanikSpacing.md))
    }
}

@Composable
private fun UrlResultCard(
    analysis: UrlAnalysisResult,
    provenance: ProtectionProvenance,
    originNote: String?,
) {
    val unified = remember(analysis, provenance, originNote) {
        UnifiedProtectionMapper.fromUrl(analysis, provenance, originNote)
    }
    val containerColor = when (analysis.risk) {
        UrlRiskLevel.SAFE -> UyanikColors.SafeGreenSoft
        UrlRiskLevel.SUSPICIOUS -> UyanikColors.CautionAmberSoft
        UrlRiskLevel.HIGH_RISK -> UyanikColors.DangerRedSoft
        UrlRiskLevel.UNKNOWN -> UyanikColors.NeutralSlateSoft
    }
    val borderColor = when (analysis.risk) {
        UrlRiskLevel.SAFE -> UyanikColors.SafeGreenBorder
        UrlRiskLevel.SUSPICIOUS -> UyanikColors.CautionAmberBorder
        UrlRiskLevel.HIGH_RISK -> UyanikColors.DangerRedBorder
        UrlRiskLevel.UNKNOWN -> UyanikColors.NeutralSlateBorder
    }
    val accentColor = when (analysis.risk) {
        UrlRiskLevel.SAFE -> UyanikColors.SafeGreen
        UrlRiskLevel.SUSPICIOUS -> UyanikColors.CautionAmberDark
        UrlRiskLevel.HIGH_RISK -> UyanikColors.DangerRed
        UrlRiskLevel.UNKNOWN -> UyanikColors.MutedSlate
    }
    val statusIcon = when (analysis.risk) {
        UrlRiskLevel.SAFE -> UyanikIcons.ShieldCheck
        UrlRiskLevel.SUSPICIOUS -> UyanikIcons.Warning
        UrlRiskLevel.HIGH_RISK -> UyanikIcons.Warning
        UrlRiskLevel.UNKNOWN -> UyanikIcons.Info
    }

    Column(verticalArrangement = Arrangement.spacedBy(UyanikSpacing.lg)) {
        // Verdict surface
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
                            text = "${analysis.risk.badgeTr} · ${analysis.riskBandLabel}",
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
                        text = "Not: Bağlantı çok uzun olduğu için ilk ${UrlNormalizer.MAX_URL_LENGTH} karakter incelendi.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.MutedSlate,
                    )
                }
            }
        }

        // Non-clickable inspected URL details
        if (analysis.originalUrl.isNotBlank()) {
            Surface(
                shape = UyanikShapes.large,
                color = UyanikColors.CardWhite,
                border = BorderStroke(1.dp, UyanikColors.CardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(UyanikSpacing.xl),
                    verticalArrangement = Arrangement.spacedBy(UyanikSpacing.sm),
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
                            text = "İNCELENEN ADRES (TIKLANAMAZ)",
                            modifier = Modifier.semantics { heading() },
                            color = UyanikColors.MutedSlate,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                        )
                    }
                    // Strictly non-clickable plain text — never opens browser
                    Text(
                        text = analysis.originalUrl,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        color = UyanikColors.DeepInk,
                    )
                    if (analysis.normalizedHost.isNotEmpty()) {
                        Text(
                            text = "Alan adı: ${analysis.normalizedHost}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = UyanikColors.MutedSlate,
                        )
                        if (analysis.unicodeHost.isNotEmpty() && analysis.unicodeHost != analysis.normalizedHost) {
                            Text(
                                text = "Görünen (Unicode) biçim: ${analysis.unicodeHost}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = UyanikColors.MutedSlate,
                            )
                        }
                    }
                    Text(
                        text = "Protokol: ${analysis.scheme}" + if (analysis.isHttps) " (HTTPS güvenli olduğu anlamına gelmez)" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.MutedSlate,
                    )
                }
            }
        }

        // Detected indicators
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
                    text = "TESPİT EDİLEN İŞARETLER",
                    modifier = Modifier.semantics { heading() },
                    color = UyanikColors.MutedSlate,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                )
                unified.indicators.forEachIndexed { idx, ind ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        IndicatorKindTag(kind = ind.kind)
                        Text(
                            text = "• ${ind.title}",
                            style = MaterialTheme.typography.titleMedium,
                            color = UyanikColors.DeepInk,
                        )
                        Text(
                            text = ind.detail,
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

        // Recommended actions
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
            text = "Sınırlamalar: ${analysis.confidenceLimitations}",
            style = MaterialTheme.typography.bodyMedium,
            color = UyanikColors.MutedSlate,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}
