package com.uyanik.app.ui.prototype

import androidx.compose.animation.Crossfade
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uyanik.app.ui.UyanikColors
import com.uyanik.app.ui.UyanikShapes

/**
 * Phase 3.1 Modern Personal Security Shell:
 * - Redesigned Protect home screen (calm editorial hierarchy, unified action list, quiet activity log)
 * - Redesigned Uyanık Asistan (real microphone integration + local offline text analysis)
 * - Adaptive 4-tab navigation (Koruma, Asistan, Aile, Akademi) with 200% font-scale 2x2 grid
 * - Preserved Phase 2.2 Settings / KVKK screen behind "Ayarlar"
 */
@Composable
fun ProtectPrototypeScreen(
    onOpenSettings: () -> Unit,
    onLaunchVoiceAssistant: () -> Unit,
    sharedSmsText: String? = null,
    sharedSmsNonce: Int = 0,
) {
    var selectedTab by remember { mutableStateOf(PrototypeTab.KORUMA) }
    var showSmsProtection by remember { mutableStateOf(false) }
    var activeSharedSms by remember { mutableStateOf<String?>(null) }
    var activeSharedNonce by remember { mutableStateOf(0) }
    var lastHandledNonce by remember { mutableStateOf(0) }
    var previewSecurityState by remember { mutableStateOf(PrototypeSecurityState.NO_KNOWN_THREAT) }
    var infoDialogTitle by remember { mutableStateOf<String?>(null) }
    var infoDialogBody by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(sharedSmsNonce) {
        if (sharedSmsNonce > lastHandledNonce && !sharedSmsText.isNullOrEmpty()) {
            lastHandledNonce = sharedSmsNonce
            activeSharedSms = sharedSmsText
            activeSharedNonce = sharedSmsNonce
            selectedTab = PrototypeTab.KORUMA
            showSmsProtection = true
        }
    }

    Scaffold(
        containerColor = UyanikColors.WarmCream,
        bottomBar = {
            UyanikBottomNavigation(
                selectedTab = selectedTab,
                onSelect = {
                    selectedTab = it
                    showSmsProtection = false
                    activeSharedSms = null
                    activeSharedNonce = 0
                },
            )
        },
    ) { innerPadding ->
        if (showSmsProtection) {
            SmsProtectionScreen(
                sharedSmsText = activeSharedSms,
                sharedSmsNonce = activeSharedNonce,
                onBack = {
                    showSmsProtection = false
                    activeSharedSms = null
                    activeSharedNonce = 0
                },
                modifier = Modifier.padding(innerPadding),
            )
        } else {
        Crossfade(targetState = selectedTab, label = "tabCrossfade") { tab ->
        when (tab) {
            PrototypeTab.KORUMA -> ProtectHomeContent(
                modifier = Modifier
                    .fillMaxSize()
                    .background(UyanikColors.WarmCream)
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .verticalScroll(rememberScrollState()),
                securityState = previewSecurityState,
                onCycleSecurityState = {
                    val values = PrototypeSecurityState.entries
                    previewSecurityState = values[(previewSecurityState.ordinal + 1) % values.size]
                },
                onOpenSettings = onOpenSettings,
                onCallAction = onLaunchVoiceAssistant,
                onMessageAction = { showSmsProtection = true },
                onHelpAction = { selectedTab = PrototypeTab.AILE },
            )
            PrototypeTab.ASISTAN -> AssistantScreen(
                onLaunchVoiceAssistant = onLaunchVoiceAssistant,
                modifier = Modifier.padding(innerPadding),
            )
            PrototypeTab.AILE -> FamilyScreen(
                onOpenSettings = onOpenSettings,
                modifier = Modifier.padding(innerPadding),
            )
            PrototypeTab.AKADEMI -> AcademyScreen(
                modifier = Modifier.padding(innerPadding),
            )
        }
        }
        }
    }

    if (infoDialogTitle != null && infoDialogBody != null) {
        AlertDialog(
            onDismissRequest = {
                infoDialogTitle = null
                infoDialogBody = null
            },
            title = {
                Text(text = infoDialogTitle!!, style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Text(text = infoDialogBody!!, style = MaterialTheme.typography.bodyLarge)
            },
            confirmButton = {
                Button(
                    onClick = {
                        infoDialogTitle = null
                        infoDialogBody = null
                        onOpenSettings()
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UyanikColors.TrustNavy,
                        contentColor = Color.White,
                    ),
                ) {
                    Text("Ayarları Aç", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Button(
                    onClick = {
                        infoDialogTitle = null
                        infoDialogBody = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UyanikColors.NeutralSlateSoft,
                        contentColor = UyanikColors.DeepInk,
                    ),
                ) {
                    Text("Kapat", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }
}

@Composable
private fun ProtectHomeContent(
    modifier: Modifier,
    securityState: PrototypeSecurityState,
    onCycleSecurityState: () -> Unit,
    onOpenSettings: () -> Unit,
    onCallAction: () -> Unit,
    onMessageAction: () -> Unit,
    onHelpAction: () -> Unit,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        // A. Editorial Header
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "UYANIK",
                        color = UyanikColors.TrustNavy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                    )
                    Text(
                        text = "Merhaba!",
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineLarge,
                        color = UyanikColors.DeepInk,
                    )
                }
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(onClick = onOpenSettings)
                        .semantics {
                            role = Role.Button
                            contentDescription = "Kurulum ve gizlilik ayarlarını aç"
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = UyanikIcons.Settings,
                        contentDescription = null,
                        tint = UyanikColors.TrustNavy,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "Ayarlar",
                        color = UyanikColors.TrustNavy,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Text(
                text = "Bugün güvendesiniz demek için değil, birlikte dikkatli olmak için buradayız.",
                style = MaterialTheme.typography.bodyLarge,
                color = UyanikColors.MutedSlate,
            )
        }

        // B. Grounded Security Status Panel (Supports all 4 visual states)
        SecurityStatusCard(
            state = securityState,
            onCyclePreviewState = onCycleSecurityState,
        )

        // C. Main Actions (Single unified editorial surface with hairline dividers)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "NE YAPMAK İSTERSİNİZ?",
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
                    PrimaryActionCard(
                        title = "Bir Aradı",
                        description = "Şüpheli bir telefon görüşmesini inceleyin.",
                        icon = UyanikIcons.Phone,
                        accentColor = UyanikColors.TrustNavy,
                        softBg = UyanikColors.TrustNavySoft,
                        contentDesc = "Bir aradı. Şüpheli bir telefon görüşmesini inceleyin.",
                        onClick = onCallAction,
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = UyanikColors.CardBorder,
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                    PrimaryActionCard(
                        title = "Bir Mesaj Geldi",
                        description = "Size gelen şüpheli bir mesajı kontrol edin.",
                        icon = UyanikIcons.Message,
                        accentColor = UyanikColors.CautionAmberDark,
                        softBg = UyanikColors.CautionAmberSoft,
                        contentDesc = "Bir mesaj geldi. Size gelen şüpheli bir mesajı kontrol edin.",
                        onClick = onMessageAction,
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = UyanikColors.CardBorder,
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                    PrimaryActionCard(
                        title = "Yardım İstiyorum",
                        description = "Güvendiğiniz birinden yardım isteyin.",
                        icon = UyanikIcons.HelpHeart,
                        accentColor = UyanikColors.SafeGreen,
                        softBg = UyanikColors.SafeGreenSoft,
                        contentDesc = "Yardım istiyorum. Güvendiğiniz birinden yardım isteyin.",
                        onClick = onHelpAction,
                    )
                }
            }
        }

        // D. Recent Activity (Quiet editorial grouped list, clearly labeled as prototype examples)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "SON İŞLEMLER",
                    modifier = Modifier.semantics { heading() },
                    color = UyanikColors.MutedSlate,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                )
                Text(
                    text = "Örnek kayıtlar",
                    color = UyanikColors.MutedSlate,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            Surface(
                shape = UyanikShapes.large,
                color = UyanikColors.CardWhite,
                border = BorderStroke(1.dp, UyanikColors.CardBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    DEFAULT_MOCK_ACTIVITIES.forEachIndexed { idx, entry ->
                        RecentActivityItem(entry = entry)
                        if (idx < DEFAULT_MOCK_ACTIVITIES.lastIndex) {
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

        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun PrototypePlaceholderScreen(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    description: String,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "UYANIK",
            color = UyanikColors.TrustNavy,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp,
        )
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineLarge,
            color = UyanikColors.DeepInk,
        )
        Surface(
            shape = UyanikShapes.large,
            color = UyanikColors.CardWhite,
            border = BorderStroke(1.dp, UyanikColors.CardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = UyanikShapes.medium,
                    color = UyanikColors.TrustNavySoft,
                    modifier = Modifier.size(52.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = UyanikColors.TrustNavy,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = UyanikColors.DeepInk,
                    textAlign = TextAlign.Start,
                )
                Text(
                    text = "Faz 3.1 arayüz önizlemesi • Çevrimdışı tasarım",
                    color = UyanikColors.MutedSlate,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}
