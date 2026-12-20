/*
 * Copyright 2026 Uyanık Contributors
 *
 * Phase 3.2.3 shared presentation components for Unified Protection ("Sakin Güven").
 * Clearly communicates IndicatorKind (Teknik belirti / Sezgisel uyarı / Doğrulanamadı)
 * and renders strictly non-PII transient [RecentProtectionEvent] rows.
 */
package com.uyanik.app.ui.prototype

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uyanik.app.protection.IndicatorKind
import com.uyanik.app.protection.ProtectionSource
import com.uyanik.app.protection.RecentProtectionEvent
import com.uyanik.app.protection.UnifiedProtectionResult
import com.uyanik.app.protection.UnifiedRiskCategory
import com.uyanik.app.safety.AcademyRecommendationEngine
import com.uyanik.app.safety.GuidanceKind
import com.uyanik.app.safety.GuidanceOrigin
import com.uyanik.app.safety.RedactedProtectionSummary
import com.uyanik.app.safety.SafetyGuidanceCard
import com.uyanik.app.safety.SafetyHandoffAction
import com.uyanik.app.ui.UyanikColors
import com.uyanik.app.ui.UyanikShapes
import java.util.Locale

/** Maximum readable content width for tablets/large screens (e.g. Samsung Galaxy Tab A8). */
val UyanikMaxContentWidth = 720.dp

/**
 * Centers screen content within [UyanikMaxContentWidth] on large screens while remaining
 * edge-to-edge on compact phones. Preserves the WarmCream Sakin Güven canvas.
 */
@Composable
fun ResponsiveContentContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(UyanikColors.WarmCream),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = UyanikMaxContentWidth)
                .fillMaxSize(),
        ) {
            content()
        }
    }
}

/** Quiet, honest indicator confirming offline-only on-device operation. */
@Composable
fun OfflineStatusPill(
    labelTr: String = "%100 Çevrimdışı",
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = UyanikShapes.small,
        color = UyanikColors.SafeGreenSoft,
        border = BorderStroke(1.dp, UyanikColors.SafeGreenBorder),
    ) {
        Text(
            text = labelTr,
            color = UyanikColors.SafeGreenInk,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

private val TR_LOCALE: Locale = Locale.forLanguageTag("tr-TR")

/**
 * Deterministic Turkish uppercase (i -> İ, ı -> I) independent of device default locale.
 */
fun String.toTurkishUpper(): String = uppercase(TR_LOCALE)

@Composable
fun IndicatorKindTag(kind: IndicatorKind, modifier: Modifier = Modifier) {
    val (bg, fg, border) = when (kind) {
        IndicatorKind.TECHNICAL -> Triple(UyanikColors.TrustNavySoft, UyanikColors.TrustNavy, UyanikColors.CardBorder)
        IndicatorKind.HEURISTIC -> Triple(UyanikColors.CautionAmberSoft, UyanikColors.CautionAmberDark, UyanikColors.CautionAmberBorder)
        IndicatorKind.UNVERIFIED -> Triple(UyanikColors.NeutralSlateSoft, UyanikColors.MutedSlate, UyanikColors.NeutralSlateBorder)
    }
    Surface(
        modifier = modifier,
        shape = UyanikShapes.small,
        color = bg,
        border = BorderStroke(1.dp, border),
    ) {
        Text(
            text = kind.labelTr.toTurkishUpper(),
            color = fg,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun RecentProtectionEventRow(event: RecentProtectionEvent, modifier: Modifier = Modifier) {
    val icon = when (event.source) {
        ProtectionSource.CALL -> UyanikIcons.Phone
        ProtectionSource.SMS -> UyanikIcons.Message
        ProtectionSource.URL -> UyanikIcons.Globe
    }
    val (tint, softBg, badgeLabel) = when (event.category) {
        UnifiedRiskCategory.SAFE -> Triple(UyanikColors.SafeGreen, UyanikColors.SafeGreenSoft, "Bilinen tehdit yok")
        UnifiedRiskCategory.SUSPICIOUS -> Triple(UyanikColors.CautionAmberDark, UyanikColors.CautionAmberSoft, "Dikkat")
        UnifiedRiskCategory.HIGH_RISK -> Triple(UyanikColors.DangerRed, UyanikColors.DangerRedSoft, "Yüksek risk")
        UnifiedRiskCategory.UNKNOWN -> Triple(UyanikColors.MutedSlate, UyanikColors.NeutralSlateSoft, "Belirsiz")
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .stripe(tint).semantics(mergeDescendants = true) {}
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = UyanikShapes.medium,
            color = softBg,
            modifier = Modifier.size(42.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = event.titleTr,
                style = MaterialTheme.typography.titleMedium,
                color = UyanikColors.DeepInk,
            )
            Text(
                text = event.subtitleTr,
                style = MaterialTheme.typography.bodyMedium,
                color = UyanikColors.MutedSlate,
            )
        }
        Text(
            text = badgeLabel,
            color = tint,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuidanceOriginAndKindRow(
    origin: GuidanceOrigin,
    kind: GuidanceKind,
    modifier: Modifier = Modifier,
) {
    val (kindBg, kindFg, kindBorder) = when (kind) {
        GuidanceKind.MODEL_CLASSIFIER -> Triple(UyanikColors.TrustNavySoft, UyanikColors.TrustNavy, UyanikColors.CardBorder)
        GuidanceKind.DETERMINISTIC_RULE -> Triple(UyanikColors.SafeGreenSoft, UyanikColors.SafeGreenInk, UyanikColors.SafeGreenBorder)
        GuidanceKind.EDUCATIONAL_GUIDE -> Triple(UyanikColors.WarmCream, UyanikColors.DeepInk, UyanikColors.CardBorder)
        GuidanceKind.UNVERIFIED -> Triple(UyanikColors.CautionAmberSoft, UyanikColors.CautionAmberDark, UyanikColors.CautionAmberBorder)
    }
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            shape = UyanikShapes.small,
            color = UyanikColors.NeutralSlateSoft,
            border = BorderStroke(1.dp, UyanikColors.NeutralSlateBorder),
        ) {
            Text(
                text = origin.labelTr.toTurkishUpper(),
                color = UyanikColors.MutedSlate,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
        Surface(
            shape = UyanikShapes.small,
            color = kindBg,
            border = BorderStroke(1.dp, kindBorder),
        ) {
            Text(
                text = kind.labelTr.toTurkishUpper(),
                color = kindFg,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
fun SafetyGuidanceCardView(
    card: SafetyGuidanceCard,
    onHandoff: ((SafetyHandoffAction) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = UyanikShapes.large,
        color = UyanikColors.CardWhite,
        border = BorderStroke(1.dp, UyanikColors.CardBorder),
    ) {
        Column(
            modifier = Modifier.stripe(UyanikColors.TrustNavy).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GuidanceOriginAndKindRow(origin = card.origin, kind = card.kind)
            Text(
                text = card.titleTr,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                color = UyanikColors.DeepInk,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = card.explanationTr,
                style = MaterialTheme.typography.bodyMedium,
                color = UyanikColors.MutedSlate,
            )
            if (card.stepsTr.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    card.stepsTr.forEach { step ->
                        Text(
                            text = "• $step",
                            style = MaterialTheme.typography.bodyMedium,
                            color = UyanikColors.DeepInk,
                        )
                    }
                }
            }
            val action = card.handoffAction
            if (action != null && onHandoff != null) {
                Spacer(Modifier.height(2.dp))
                OutlinedButton(
                    onClick = { onHandoff(action) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = UyanikShapes.medium,
                    border = BorderStroke(1.dp, UyanikColors.TrustNavy),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = UyanikColors.TrustNavy),
                ) {
                    Text(
                        text = handoffLabelTr(action),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

fun handoffLabelTr(action: SafetyHandoffAction): String = when (action) {
    SafetyHandoffAction.OpenSmsCheck -> "Mesaj Kontrolünü Aç"
    SafetyHandoffAction.OpenUrlCheck -> "Bağlantı Kontrolünü Aç"
    is SafetyHandoffAction.OpenAcademyLesson -> "İlgili Kısa Eğitimi Aç"
    is SafetyHandoffAction.OpenAssistantWithContext -> "Asistanda Ayrıntılı Açıkla"
    is SafetyHandoffAction.OpenFamilyHelp -> "Yakınımdan Yardım İste"
}

/**
 * Explicit, user-initiated cross-domain handoff actions displayed beneath SMS and URL results.
 * Passes ONLY strictly redacted summaries or closed enum values — never raw SMS text or full URLs.
 */
@Composable
fun ProtectionHandoffBar(
    unified: UnifiedProtectionResult,
    onHandoff: (SafetyHandoffAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lessonId = remember(unified) {
        AcademyRecommendationEngine.lessonIdForIndicators(unified.indicators.map { it.code })
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = UyanikShapes.large,
        color = UyanikColors.CardWhite,
        border = BorderStroke(1.dp, UyanikColors.CardBorder),
    ) {
        Column(
            modifier = Modifier.stripe(UyanikColors.TrustNavy).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "SONRAKİ ADIMLAR (GİZLİLİK KORUMALI)",
                modifier = Modifier.semantics { heading() },
                color = UyanikColors.MutedSlate,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
            )
            Text(
                text = "Diğer ekranlara yalnızca özet risk kategorisi ve belirti kodları aktarılır; ham mesaj veya tam bağlantı paylaşılmaz.",
                style = MaterialTheme.typography.bodySmall,
                color = UyanikColors.MutedSlate,
            )
            OutlinedButton(
                onClick = {
                    onHandoff(
                        SafetyHandoffAction.OpenAssistantWithContext(
                            RedactedProtectionSummary.from(unified)
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = UyanikShapes.medium,
                border = BorderStroke(1.dp, UyanikColors.TrustNavy),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = UyanikColors.TrustNavy),
            ) {
                Text(
                    text = "Asistanda Ayrıntılı Açıkla",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (lessonId != null) {
                OutlinedButton(
                    onClick = { onHandoff(SafetyHandoffAction.OpenAcademyLesson(lessonId)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = UyanikShapes.medium,
                    border = BorderStroke(1.dp, UyanikColors.CardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = UyanikColors.DeepInk),
                ) {
                    Text(
                        text = "İlgili Kısa Eğitimi Aç",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            OutlinedButton(
                onClick = {
                    onHandoff(
                        SafetyHandoffAction.OpenFamilyHelp(
                            category = unified.category,
                            source = unified.source,
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = UyanikShapes.medium,
                border = BorderStroke(1.dp, UyanikColors.SafeGreenBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = UyanikColors.SafeGreen),
            ) {
                Text(
                    text = "Yakınımdan Yardım İste",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
