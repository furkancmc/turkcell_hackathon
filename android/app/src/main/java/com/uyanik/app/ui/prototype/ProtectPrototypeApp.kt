package com.uyanik.app.ui.prototype

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.uyanik.app.protection.ProtectionProvenance
import com.uyanik.app.protection.ProtectionRoute
import com.uyanik.app.protection.ProtectionSource
import com.uyanik.app.protection.RecentProtectionEvent
import com.uyanik.app.protection.UnifiedProtectionMapper
import com.uyanik.app.protection.UnifiedRiskCategory
import com.uyanik.app.safety.RedactedCallResult
import com.uyanik.app.safety.RedactedProtectionSummary
import com.uyanik.app.safety.SafetyCodeAllowlist
import com.uyanik.app.safety.SafetyContextSnapshot
import com.uyanik.app.safety.SafetyGuidanceCard
import com.uyanik.app.safety.SafetyGuidanceEngine
import com.uyanik.app.safety.SafetyHandoffAction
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
    voiceResult: RedactedCallResult? = null,
    voiceResultNonce: Int = 0,
) {
    // Non-PII top-level navigation tab persists across config changes (e.g. font_scale).
    var savedTabName by rememberSaveable { mutableStateOf(PrototypeTab.KORUMA.name) }
    val selectedTab = remember(savedTabName) {
        PrototypeTab.entries.firstOrNull { it.name == savedTabName } ?: PrototypeTab.KORUMA
    }
    fun selectTab(tab: PrototypeTab) {
        savedTabName = tab.name
    }

    // All protection routes, shared texts, recent events, and safety contexts stay transient in memory.
    var protectRoute by remember { mutableStateOf<ProtectionRoute>(ProtectionRoute.Home) }
    var activeSharedSms by remember { mutableStateOf<String?>(null) }
    var activeSharedNonce by remember { mutableStateOf(0) }
    var lastHandledNonce by remember { mutableStateOf(0) }
    var lastHandledVoiceNonce by remember { mutableStateOf(0) }
    var urlPrefillNonce by remember { mutableStateOf(0) }
    // Transient, in-memory-only recent analysis events (strictly non-PII, never persisted)
    var recentEvents by remember { mutableStateOf<List<RecentProtectionEvent>>(emptyList()) }
    var lastIndicatorCodes by remember { mutableStateOf<Set<String>>(emptySet()) }
    var nextEventId by remember { mutableStateOf(1L) }
    var previewOverride by remember { mutableStateOf<PrototypeSecurityState?>(null) }

    // Transient cross-domain handoff payloads (never persisted or saved in rememberSaveable)
    var assistantContextSummary by remember { mutableStateOf<RedactedProtectionSummary?>(null) }
    var assistantContextNonce by remember { mutableStateOf(0) }
    var pendingAcademyLessonId by remember { mutableStateOf<String?>(null) }
    var pendingAcademyLessonNonce by remember { mutableStateOf(0) }
    var familyHelpCategory by remember { mutableStateOf<UnifiedRiskCategory?>(null) }
    var familyHelpSource by remember { mutableStateOf<ProtectionSource?>(null) }

    var infoDialogTitle by remember { mutableStateOf<String?>(null) }
    var infoDialogBody by remember { mutableStateOf<String?>(null) }

    val computedSecurityState = remember(recentEvents, previewOverride) {
        previewOverride ?: UnifiedProtectionMapper.aggregateStatus(recentEvents)
    }

    val latestEvent = recentEvents.firstOrNull()
    val safetySnapshot = remember(recentEvents, lastIndicatorCodes) {
        val highest = when {
            recentEvents.any { it.category == UnifiedRiskCategory.HIGH_RISK } -> UnifiedRiskCategory.HIGH_RISK
            recentEvents.any { it.category == UnifiedRiskCategory.SUSPICIOUS } -> UnifiedRiskCategory.SUSPICIOUS
            recentEvents.any { it.category == UnifiedRiskCategory.SAFE } -> UnifiedRiskCategory.SAFE
            recentEvents.isNotEmpty() -> UnifiedRiskCategory.UNKNOWN
            else -> null
        }
        SafetyContextSnapshot.of(
            highestCategory = highest,
            eventCount = recentEvents.size,
            lastSource = latestEvent?.source,
            lastProvenance = latestEvent?.provenance,
            lastIndicatorCodes = lastIndicatorCodes,
        )
    }
    val guidanceCards = remember(safetySnapshot) {
        SafetyGuidanceEngine.generate(safetySnapshot)
    }

    fun handleSafetyHandoff(action: SafetyHandoffAction) {
        when (action) {
            SafetyHandoffAction.OpenSmsCheck -> {
                selectTab(PrototypeTab.KORUMA)
                protectRoute = ProtectionRoute.Sms
            }
            SafetyHandoffAction.OpenUrlCheck -> {
                selectTab(PrototypeTab.KORUMA)
                protectRoute = ProtectionRoute.Url()
            }
            is SafetyHandoffAction.OpenAcademyLesson -> {
                if (AcademyCatalog.lessonById(action.lessonId) != null) {
                    pendingAcademyLessonId = action.lessonId
                    pendingAcademyLessonNonce++
                    protectRoute = ProtectionRoute.Home
                    selectTab(PrototypeTab.AKADEMI)
                }
            }
            is SafetyHandoffAction.OpenAssistantWithContext -> {
                assistantContextSummary = action.summary
                assistantContextNonce++
                protectRoute = ProtectionRoute.Home
                selectTab(PrototypeTab.ASISTAN)
            }
            is SafetyHandoffAction.OpenFamilyHelp -> {
                familyHelpCategory = action.category
                familyHelpSource = action.source
                protectRoute = ProtectionRoute.Home
                selectTab(PrototypeTab.AILE)
            }
        }
    }

    LaunchedEffect(sharedSmsNonce) {
        if (sharedSmsNonce > lastHandledNonce && !sharedSmsText.isNullOrEmpty()) {
            lastHandledNonce = sharedSmsNonce
            activeSharedSms = sharedSmsText
            activeSharedNonce = sharedSmsNonce
            selectTab(PrototypeTab.KORUMA)
            protectRoute = ProtectionRoute.Sms
        }
    }

    LaunchedEffect(voiceResultNonce) {
        if (voiceResultNonce > lastHandledVoiceNonce && voiceResult != null) {
            lastHandledVoiceNonce = voiceResultNonce
            val unified = UnifiedProtectionMapper.fromCallAlert(
                alert = voiceResult.alert,
                signals = voiceResult.signals,
                provenance = ProtectionProvenance.VOICE_SESSION,
            )
            val ev = UnifiedProtectionMapper.toRecentEvent(unified, nextEventId++)
            recentEvents = UnifiedProtectionMapper.appendRecentEvent(recentEvents, ev)
            lastIndicatorCodes = SafetyCodeAllowlist.filterCodes(unified.indicators.map { it.code })
            previewOverride = null
        }
    }

    // Handle system Back gesture/button gracefully for sub-screens and secondary tabs
    BackHandler(enabled = protectRoute !is ProtectionRoute.Home) {
        protectRoute = ProtectionRoute.Home
        activeSharedSms = null
        activeSharedNonce = 0
    }
    BackHandler(enabled = protectRoute is ProtectionRoute.Home && selectedTab != PrototypeTab.KORUMA) {
        selectTab(PrototypeTab.KORUMA)
    }

    Scaffold(
        containerColor = UyanikColors.WarmCream,
        bottomBar = {
            UyanikBottomNavigation(
                selectedTab = selectedTab,
                onSelect = {
                    selectTab(it)
                    protectRoute = ProtectionRoute.Home
                    activeSharedSms = null
                    activeSharedNonce = 0
                    pendingAcademyLessonId = null
                },
            )
        },
    ) { innerPadding ->
        ResponsiveContentContainer(modifier = Modifier.padding(innerPadding)) {
        when (val route = protectRoute) {
            is ProtectionRoute.Sms -> SmsProtectionScreen(
                sharedSmsText = activeSharedSms,
                sharedSmsNonce = activeSharedNonce,
                onBack = {
                    protectRoute = ProtectionRoute.Home
                    activeSharedSms = null
                    activeSharedNonce = 0
                },
                onInspectUrl = { extracted, smsProv ->
                    urlPrefillNonce++
                    protectRoute = ProtectionRoute.Url(
                        prefillUrl = extracted.raw,
                        prefillNonce = urlPrefillNonce,
                        provenance = ProtectionProvenance.SMS_EXTRACTED_URL,
                        originNote = "Bu bağlantı incelediğiniz SMS içinden aktarıldı (${smsProv.labelTr})",
                    )
                },
                onAnalysisComplete = { smsRes, prov ->
                    val unified = UnifiedProtectionMapper.fromSms(smsRes, prov)
                    val ev = UnifiedProtectionMapper.toRecentEvent(unified, nextEventId++)
                    recentEvents = UnifiedProtectionMapper.appendRecentEvent(recentEvents, ev)
                    lastIndicatorCodes = SafetyCodeAllowlist.filterCodes(unified.indicators.map { it.code })
                    previewOverride = null
                },
                onHandoff = ::handleSafetyHandoff,
                modifier = Modifier.fillMaxSize(),
            )
            is ProtectionRoute.Url -> UrlProtectionScreen(
                onBack = { protectRoute = ProtectionRoute.Home },
                prefillUrl = route.prefillUrl,
                prefillNonce = route.prefillNonce,
                provenance = route.provenance,
                originNote = route.originNote,
                onAnalysisComplete = { urlRes, prov, origin ->
                    val unified = UnifiedProtectionMapper.fromUrl(urlRes, prov, origin)
                    val ev = UnifiedProtectionMapper.toRecentEvent(unified, nextEventId++)
                    recentEvents = UnifiedProtectionMapper.appendRecentEvent(recentEvents, ev)
                    lastIndicatorCodes = SafetyCodeAllowlist.filterCodes(unified.indicators.map { it.code })
                    previewOverride = null
                },
                onHandoff = ::handleSafetyHandoff,
                modifier = Modifier.fillMaxSize(),
            )
            ProtectionRoute.Home -> Crossfade(targetState = selectedTab, label = "tabCrossfade") { tab ->
        when (tab) {
            PrototypeTab.KORUMA -> ProtectHomeContent(
                modifier = Modifier
                    .fillMaxSize()
                    .background(UyanikColors.WarmCream)
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .verticalScroll(rememberScrollState()),
                securityState = computedSecurityState,
                guidanceCards = guidanceCards,
                recentEvents = recentEvents,
                onHandoff = ::handleSafetyHandoff,
                onClearRecentEvents = {
                    recentEvents = emptyList()
                    lastIndicatorCodes = emptySet()
                    previewOverride = null
                },
                onCycleSecurityState = {
                    val values = PrototypeSecurityState.entries
                    previewOverride = values[(computedSecurityState.ordinal + 1) % values.size]
                },
                onOpenSettings = onOpenSettings,
                onCallAction = onLaunchVoiceAssistant,
                onMessageAction = { protectRoute = ProtectionRoute.Sms },
                onUrlAction = { protectRoute = ProtectionRoute.Url() },
                onHelpAction = { selectTab(PrototypeTab.AILE) },
            )
            PrototypeTab.ASISTAN -> AssistantScreen(
                onLaunchVoiceAssistant = onLaunchVoiceAssistant,
                contextSummary = assistantContextSummary,
                contextNonce = assistantContextNonce,
                onClearContext = { assistantContextSummary = null },
                onHandoffAction = ::handleSafetyHandoff,
                onAnalysisComplete = { alert, signals ->
                    val unified = UnifiedProtectionMapper.fromCallAlert(
                        alert = alert,
                        signals = signals,
                        provenance = ProtectionProvenance.MANUAL_INPUT,
                    )
                    val ev = UnifiedProtectionMapper.toRecentEvent(unified, nextEventId++)
                    recentEvents = UnifiedProtectionMapper.appendRecentEvent(recentEvents, ev)
                    lastIndicatorCodes = SafetyCodeAllowlist.filterCodes(unified.indicators.map { it.code })
                    previewOverride = null
                },
                modifier = Modifier.fillMaxSize(),
            )
            PrototypeTab.AILE -> FamilyScreen(
                onOpenSettings = onOpenSettings,
                helpContextCategory = familyHelpCategory,
                helpContextSource = familyHelpSource,
                onClearHelpContext = {
                    familyHelpCategory = null
                    familyHelpSource = null
                },
                modifier = Modifier.fillMaxSize(),
            )
            PrototypeTab.AKADEMI -> AcademyScreen(
                initialLessonId = pendingAcademyLessonId,
                initialLessonNonce = pendingAcademyLessonNonce,
                recentIndicatorCodes = lastIndicatorCodes,
                lastSource = latestEvent?.source,
                modifier = Modifier.fillMaxSize(),
            )
        }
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
    guidanceCards: List<SafetyGuidanceCard>,
    recentEvents: List<RecentProtectionEvent>,
    onHandoff: (SafetyHandoffAction) -> Unit,
    onClearRecentEvents: () -> Unit,
    onCycleSecurityState: () -> Unit,
    onOpenSettings: () -> Unit,
    onCallAction: () -> Unit,
    onMessageAction: () -> Unit,
    onUrlAction: () -> Unit,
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
            OfflineStatusPill()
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
                        title = "Çağrı Koruması",
                        description = "Şüpheli bir telefon görüşmesini sesli olarak inceleyin.",
                        icon = UyanikIcons.Phone,
                        accentColor = UyanikColors.TrustNavy,
                        softBg = UyanikColors.TrustNavySoft,
                        contentDesc = "Çağrı koruması. Şüpheli bir telefon görüşmesini sesli olarak inceleyin.",
                        onClick = onCallAction,
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = UyanikColors.CardBorder,
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                    PrimaryActionCard(
                        title = "Mesaj Kontrolü",
                        description = "Size gelen şüpheli bir SMS'i cihaz içinde kontrol edin.",
                        icon = UyanikIcons.Message,
                        accentColor = UyanikColors.CautionAmberDark,
                        softBg = UyanikColors.CautionAmberSoft,
                        contentDesc = "Mesaj kontrolü. Size gelen şüpheli bir SMS'i cihaz içinde kontrol edin.",
                        onClick = onMessageAction,
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = UyanikColors.CardBorder,
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                    PrimaryActionCard(
                        title = "Bağlantı Kontrolü",
                        description = "Tıklamadan önce şüpheli bir internet adresini inceleyin.",
                        icon = UyanikIcons.Globe,
                        accentColor = UyanikColors.TrustNavy,
                        softBg = UyanikColors.TrustNavySoft,
                        contentDesc = "Bağlantı kontrolü. Tıklamadan önce şüpheli bir internet adresini inceleyin.",
                        onClick = onUrlAction,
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

        // C2. Contextual Safety Guidance (Deterministic, strictly non-PII, transient)
        if (guidanceCards.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "GÜVENLİK REHBERLİĞİ",
                    modifier = Modifier.semantics { heading() },
                    color = UyanikColors.MutedSlate,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                )
                guidanceCards.forEach { card ->
                    SafetyGuidanceCardView(card = card, onHandoff = onHandoff)
                }
            }
        }

        // D. Recent Activity (Transient in-memory session events only — never persisted)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "SON İŞLEMLER (BU OTURUM)",
                    modifier = Modifier.semantics { heading() },
                    color = UyanikColors.MutedSlate,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                )
                if (recentEvents.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable(onClick = onClearRecentEvents)
                            .semantics {
                                role = Role.Button
                                contentDescription = "Bu oturumdaki son işlemleri temizle"
                            }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Temizle",
                            color = UyanikColors.TrustNavy,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            Surface(
                shape = UyanikShapes.large,
                color = UyanikColors.CardWhite,
                border = BorderStroke(1.dp, UyanikColors.CardBorder),
            ) {
                if (recentEvents.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Bu oturumda henüz inceleme yapılmadı.",
                            style = MaterialTheme.typography.titleMedium,
                            color = UyanikColors.DeepInk,
                        )
                        Text(
                            text = "Gizliliğiniz için mesaj ve bağlantı içerikleri diske kaydedilmez; özetler yalnızca bu oturumda bellekte tutulur.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = UyanikColors.MutedSlate,
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        recentEvents.forEachIndexed { idx, ev ->
                            RecentProtectionEventRow(event = ev)
                            if (idx < recentEvents.lastIndex) {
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
            Text(
                text = "Not: Çağrı, mesaj ve bağlantı motorları birbirinden bağımsız ve tamamen cihaz içinde çalışır. 'Bilinen bir tehdit bulunamadı' sonucu kesin güvenlik garantisi değildir.",
                style = MaterialTheme.typography.bodyMedium,
                color = UyanikColors.MutedSlate,
            )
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
