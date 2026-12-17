/*
 * Copyright 2026 Uyanık Contributors
 *
 * Navigation and editorial list patterns adapted from Android Compose Samples
 * (Reply, JetNews, Jetsnack — https://github.com/android/compose-samples, Apache License 2.0).
 */
package com.uyanik.app.ui.prototype

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uyanik.app.ui.UyanikColors
import com.uyanik.app.ui.UyanikShapes

/**
 * Refined, grounded personal-security status panel.
 * Central to Protect without overwhelming the screen; communicates status via icon + heading +
 * semantic stateDescription (never color alone, never claims absolute safety).
 */
@Composable
fun SecurityStatusCard(
    state: PrototypeSecurityState,
    onCyclePreviewState: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val containerColor = when (state) {
        PrototypeSecurityState.NO_KNOWN_THREAT -> UyanikColors.SafeGreenSoft
        PrototypeSecurityState.WARNING -> UyanikColors.CautionAmberSoft
        PrototypeSecurityState.HIGH_RISK -> UyanikColors.DangerRedSoft
        PrototypeSecurityState.NOT_ANALYZED -> UyanikColors.NeutralSlateSoft
    }
    val borderColor = when (state) {
        PrototypeSecurityState.NO_KNOWN_THREAT -> UyanikColors.SafeGreenBorder
        PrototypeSecurityState.WARNING -> UyanikColors.CautionAmberBorder
        PrototypeSecurityState.HIGH_RISK -> UyanikColors.DangerRedBorder
        PrototypeSecurityState.NOT_ANALYZED -> UyanikColors.NeutralSlateBorder
    }
    val accentColor = when (state) {
        PrototypeSecurityState.NO_KNOWN_THREAT -> UyanikColors.SafeGreen
        PrototypeSecurityState.WARNING -> UyanikColors.CautionAmberDark
        PrototypeSecurityState.HIGH_RISK -> UyanikColors.DangerRed
        PrototypeSecurityState.NOT_ANALYZED -> UyanikColors.MutedSlate
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
                stateDescription = state.accessibleStateDesc
            },
        shape = UyanikShapes.large,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    shape = UyanikShapes.medium,
                    color = accentColor,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = state.icon(),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = state.statusBadgeText,
                        color = accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    )
                    Text(
                        text = state.title,
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineMedium,
                        color = UyanikColors.DeepInk,
                    )
                    Text(
                        text = state.supportingText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.DeepInk.copy(alpha = 0.84f),
                    )
                }
            }
            if (onCyclePreviewState != null) {
                HorizontalDivider(thickness = 1.dp, color = borderColor)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(onClick = onCyclePreviewState)
                        .semantics {
                            role = Role.Button
                            contentDescription = "Diğer güvenlik durumlarını önizle"
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Durum görünümünü değiştir (Önizleme)",
                        color = accentColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    Icon(
                        imageVector = UyanikIcons.ChevronRight,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * Structured action row designed to live inside a unified surface container with hairline dividers,
 * avoiding generic floating-card stacking while preserving large 65+ touch areas.
 */
@Composable
fun PrimaryActionCard(
    title: String,
    description: String,
    icon: ImageVector,
    accentColor: Color,
    softBg: Color,
    contentDesc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 78.dp)
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = contentDesc
            }
            .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = UyanikShapes.small,
            color = softBg,
            modifier = Modifier.size(46.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = UyanikColors.DeepInk,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = UyanikColors.MutedSlate,
            )
        }
        Icon(
            imageVector = UyanikIcons.ChevronRight,
            contentDescription = null,
            tint = UyanikColors.MutedSlate,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * Editorial recent-activity row inside a quiet grouped list (no heavy stacked cards).
 */
@Composable
fun RecentActivityItem(
    entry: MockActivityEntry,
    modifier: Modifier = Modifier,
) {
    val icon = when (entry.kind) {
        ActivityKind.CALL -> UyanikIcons.Phone
        ActivityKind.MESSAGE -> UyanikIcons.Message
        ActivityKind.STATUS -> UyanikIcons.Shield
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "${entry.title} ${entry.subtitle}. ${entry.timeLabel}"
            }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = UyanikColors.MutedSlate,
            modifier = Modifier.size(22.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = UyanikColors.DeepInk,
            )
            Text(
                text = entry.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = UyanikColors.MutedSlate,
            )
        }
        Text(
            text = entry.timeLabel,
            color = UyanikColors.MutedSlate,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Adaptive four-tab bottom navigation bar.
 * - At normal font scale (< 1.5x): refined 4-column editorial bottom bar with hairline top divider
 *   and crisp top active indicator.
 * - At large font scale (>= 1.5x, including 200%): automatically switches to a 2x2 grid so all four
 *   Turkish labels ("Koruma", "Asistan", "Aile", "Akademi") remain 100% readable with zero ellipsis.
 */
@Composable
fun UyanikBottomNavigation(
    selectedTab: PrototypeTab,
    onSelect: (PrototypeTab) -> Unit,
) {
    val fontScale = LocalConfiguration.current.fontScale
    val useAdaptiveGrid = fontScale >= 1.5f

    Surface(
        color = UyanikColors.CardWhite,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(thickness = 1.dp, color = UyanikColors.CardBorder)
            if (!useAdaptiveGrid) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PrototypeTab.entries.forEach { tab ->
                        NavTabCell(
                            tab = tab,
                            isSelected = tab == selectedTab,
                            compactVertical = false,
                            onClick = { onSelect(tab) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                // 2x2 accessible grid at 150%-200%+ font scale: all 4 Turkish labels unclipped
                val rows = PrototypeTab.entries.chunked(2)
                Column(modifier = Modifier.fillMaxWidth()) {
                    rows.forEachIndexed { rowIdx, pair ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { tab ->
                                NavTabCell(
                                    tab = tab,
                                    isSelected = tab == selectedTab,
                                    compactVertical = true,
                                    onClick = { onSelect(tab) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        if (rowIdx == 0) {
                            HorizontalDivider(thickness = 0.5.dp, color = UyanikColors.CardBorder)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavTabCell(
    tab: PrototypeTab,
    isSelected: Boolean,
    compactVertical: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (isSelected) UyanikColors.TrustNavy else UyanikColors.MutedSlate
    val bg = if (isSelected) UyanikColors.TrustNavySoft.copy(alpha = 0.55f) else Color.Transparent

    Column(
        modifier = modifier
            .background(bg)
            .clickable(onClick = onClick)
            .heightIn(min = if (compactVertical) 48.dp else 64.dp)
            .semantics {
                role = Role.Tab
                selected = isSelected
                contentDescription = tab.contentDesc
                stateDescription = if (isSelected) "Seçili" else "Seçili değil"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (!compactVertical) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .height(2.5.dp)
                    .background(if (isSelected) UyanikColors.TrustNavy else Color.Transparent),
            )
            Column(
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = tab.icon(),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = tab.label,
                    color = tint,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                )
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = tab.icon(),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = tab.label,
                    color = tint,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
