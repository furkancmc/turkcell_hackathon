/*
 * Copyright 2026 Uyanık Contributors
 *
 * Editorial article and category list composition adapted from Android Compose Samples
 * (JetNews — https://github.com/android/compose-samples/tree/main/JetNews, Apache License 2.0).
 */
package com.uyanik.app.ui.prototype

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uyanik.app.protection.ProtectionSource
import com.uyanik.app.safety.AcademyRecommendationEngine
import com.uyanik.app.safety.CategoryProgressSummary
import com.uyanik.app.speech.SpeechTts
import com.uyanik.app.ui.UyanikColors
import com.uyanik.app.ui.UyanikShapes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal sealed interface AcademyRoute {
    data object Home : AcademyRoute
    data class Category(val category: AcademyCategory) : AcademyRoute
    data class Lesson(val lesson: AcademyLesson, val returnCategory: AcademyCategory? = null) : AcademyRoute
}

/**
 * Non-PII saveable representation of [AcademyRoute] holding only static catalog identifiers.
 * Unknown or malformed identifiers safely decode to [AcademyRoute.Home].
 */
internal data class SavedAcademyRoute(
    val kind: String,
    val categoryId: String? = null,
    val lessonId: String? = null,
    val returnCategoryId: String? = null,
)

internal object AcademyRouteCodec {
    const val KIND_HOME = "HOME"
    const val KIND_CATEGORY = "CATEGORY"
    const val KIND_LESSON = "LESSON"

    fun encode(route: AcademyRoute): SavedAcademyRoute = when (route) {
        AcademyRoute.Home -> SavedAcademyRoute(kind = KIND_HOME)
        is AcademyRoute.Category -> SavedAcademyRoute(
            kind = KIND_CATEGORY,
            categoryId = route.category.name,
        )
        is AcademyRoute.Lesson -> SavedAcademyRoute(
            kind = KIND_LESSON,
            lessonId = route.lesson.id,
            returnCategoryId = route.returnCategory?.name,
        )
    }

    fun decode(
        kind: String,
        categoryId: String?,
        lessonId: String?,
        returnCategoryId: String?,
    ): AcademyRoute = when (kind) {
        KIND_CATEGORY -> categoryId?.let { AcademyCatalog.categoryById(it) }
            ?.let { AcademyRoute.Category(it) }
            ?: AcademyRoute.Home
        KIND_LESSON -> {
            val lesson = lessonId?.let { AcademyCatalog.lessonById(it) }
            if (lesson != null) {
                AcademyRoute.Lesson(
                    lesson = lesson,
                    returnCategory = returnCategoryId?.let { AcademyCatalog.categoryById(it) },
                )
            } else {
                AcademyRoute.Home
            }
        }
        else -> AcademyRoute.Home
    }
}

private enum class AudioPlaybackState { IDLE, PLAYING, PAUSED }

private enum class ResetFeedbackState { SUCCESS, FAILURE }

/**
 * Editorial offline learning experience ("Uyanık Akademi").
 * Reuses the existing [SpeechTts] engine for Turkish audio learning (zero duplicate TTS engines)
 * and persists non-PII lesson progress locally via [AcademyProgressStore].
 */
@Composable
fun AcademyScreen(
    initialLessonId: String? = null,
    initialLessonNonce: Int = 0,
    recentIndicatorCodes: Set<String> = emptySet(),
    lastSource: ProtectionSource? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val progressStore = remember(context) { AcademyProgressStore(context) }

    // Persist only static catalog IDs across configuration changes / process death (zero PII).
    var savedRouteKind by rememberSaveable { mutableStateOf(AcademyRouteCodec.KIND_HOME) }
    var savedCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var savedLessonId by rememberSaveable { mutableStateOf<String?>(null) }
    var savedReturnCategoryId by rememberSaveable { mutableStateOf<String?>(null) }

    val route = remember(savedRouteKind, savedCategoryId, savedLessonId, savedReturnCategoryId) {
        AcademyRouteCodec.decode(
            kind = savedRouteKind,
            categoryId = savedCategoryId,
            lessonId = savedLessonId,
            returnCategoryId = savedReturnCategoryId,
        )
    }

    // Self-heal saved route keys if an unknown/corrupted ID fell back to Home.
    LaunchedEffect(route, savedRouteKind, savedCategoryId, savedLessonId, savedReturnCategoryId) {
        if (route is AcademyRoute.Home && savedRouteKind != AcademyRouteCodec.KIND_HOME) {
            savedRouteKind = AcademyRouteCodec.KIND_HOME
            savedCategoryId = null
            savedLessonId = null
            savedReturnCategoryId = null
        }
    }

    val coroutineScope = rememberCoroutineScope()
    var progressRefresh by remember { mutableIntStateOf(0) }
    var lastHandledLessonNonce by remember { mutableIntStateOf(0) }
    var showResetDialog by remember { mutableStateOf(false) }
    var isResetting by remember { mutableStateOf(false) }
    var resetFeedback by remember { mutableStateOf<ResetFeedbackState?>(null) }

    fun navigateTo(next: AcademyRoute) {
        val encoded = AcademyRouteCodec.encode(next)
        savedRouteKind = encoded.kind
        savedCategoryId = encoded.categoryId
        savedLessonId = encoded.lessonId
        savedReturnCategoryId = encoded.returnCategoryId
        if (next !is AcademyRoute.Home) {
            resetFeedback = null
        }
    }

    LaunchedEffect(initialLessonNonce) {
        if (initialLessonNonce > lastHandledLessonNonce && !initialLessonId.isNullOrBlank()) {
            lastHandledLessonNonce = initialLessonNonce
            val target = AcademyCatalog.lessonById(initialLessonId)
            if (target != null) {
                progressStore.markInProgress(target.id)
                progressRefresh++
                navigateTo(AcademyRoute.Lesson(target, returnCategory = null))
            }
        }
    }

    val completedIds = remember(progressRefresh) { progressStore.completedIds() }
    val inProgressIds = remember(progressRefresh) { progressStore.inProgressIds() }
    val summary = remember(progressRefresh) { progressStore.summary() }

    BackHandler(enabled = route !is AcademyRoute.Home) {
        val target = when (val r = route) {
            is AcademyRoute.Lesson -> r.returnCategory?.let { AcademyRoute.Category(it) } ?: AcademyRoute.Home
            is AcademyRoute.Category -> AcademyRoute.Home
            AcademyRoute.Home -> AcademyRoute.Home
        }
        navigateTo(target)
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { if (!isResetting) showResetDialog = false },
            containerColor = UyanikColors.CardWhite,
            titleContentColor = UyanikColors.DeepInk,
            textContentColor = UyanikColors.DeepInk,
            title = {
                Text(
                    text = "Eğitim ilerlemesini sıfırlayın?",
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = "Yalnızca Uyanık Akademi içindeki tamamlanan ve yarım kalan eğitim kayıtlarınız temizlenir. Güvendiğiniz kişiler, güvenlik ayarlarınız ve cihaz içi modeller etkilenmez.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = UyanikColors.MutedSlate,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!isResetting) {
                            isResetting = true
                            resetFeedback = null
                            coroutineScope.launch {
                                val cleared = withContext(Dispatchers.IO) {
                                    progressStore.resetProgress()
                                }
                                isResetting = false
                                showResetDialog = false
                                if (cleared) {
                                    progressRefresh++
                                    resetFeedback = ResetFeedbackState.SUCCESS
                                } else {
                                    resetFeedback = ResetFeedbackState.FAILURE
                                }
                            }
                        }
                    },
                    enabled = !isResetting,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = UyanikShapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UyanikColors.DangerRed,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(
                        text = if (isResetting) "Sıfırlanıyor..." else "Evet, Sıfırla",
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { if (!isResetting) showResetDialog = false },
                    enabled = !isResetting,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = UyanikColors.TrustNavy,
                    ),
                ) {
                    Text(
                        text = "İptal",
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
        )
    }

    when (val current = route) {
        AcademyRoute.Home -> AcademyHomeView(
            summary = summary,
            completedIds = completedIds,
            inProgressIds = inProgressIds,
            recentIndicatorCodes = recentIndicatorCodes,
            lastSource = lastSource,
            resetFeedback = resetFeedback,
            onDismissResetFeedback = { resetFeedback = null },
            onRequestReset = {
                resetFeedback = null
                showResetDialog = true
            },
            onOpenFeatured = { lesson ->
                progressStore.markInProgress(lesson.id)
                progressRefresh++
                navigateTo(AcademyRoute.Lesson(lesson, returnCategory = null))
            },
            onOpenCategory = { cat ->
                navigateTo(AcademyRoute.Category(cat))
            },
            modifier = modifier,
        )
        is AcademyRoute.Category -> AcademyCategoryView(
            category = current.category,
            completedIds = completedIds,
            inProgressIds = inProgressIds,
            onBack = { navigateTo(AcademyRoute.Home) },
            onOpenLesson = { lesson ->
                progressStore.markInProgress(lesson.id)
                progressRefresh++
                navigateTo(AcademyRoute.Lesson(lesson, returnCategory = current.category))
            },
            modifier = modifier,
        )
        is AcademyRoute.Lesson -> AcademyLessonView(
            lesson = current.lesson,
            isCompleted = current.lesson.id in completedIds,
            onBack = {
                val target = if (current.returnCategory != null) {
                    AcademyRoute.Category(current.returnCategory)
                } else {
                    AcademyRoute.Home
                }
                navigateTo(target)
            },
            onCompleteLesson = {
                progressStore.markCompleted(current.lesson.id)
                progressRefresh++
            },
            onReturnHome = { navigateTo(AcademyRoute.Home) },
            modifier = modifier,
        )
    }
}

@Composable
private fun AcademyHomeView(
    summary: AcademyProgressSummary,
    completedIds: Set<String>,
    inProgressIds: Set<String>,
    recentIndicatorCodes: Set<String>,
    lastSource: ProtectionSource?,
    resetFeedback: ResetFeedbackState?,
    onDismissResetFeedback: () -> Unit,
    onRequestReset: () -> Unit,
    onOpenFeatured: (AcademyLesson) -> Unit,
    onOpenCategory: (AcademyCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    val recommendation = remember(completedIds, inProgressIds, recentIndicatorCodes, lastSource) {
        AcademyRecommendationEngine.recommendNext(
            completedIds = completedIds,
            inProgressIds = inProgressIds,
            recentIndicatorCodes = recentIndicatorCodes,
            lastSource = lastSource,
        )
    }
    val recommendedLesson = remember(recommendation) {
        AcademyCatalog.lessonById(recommendation.lesson.id) ?: AcademyCatalog.FEATURED_LESSON
    }
    val recommendedCompleted = recommendedLesson.id in completedIds
    val recommendedInProgress = recommendedLesson.id in inProgressIds
    val categorySummaries = remember(completedIds, inProgressIds) {
        AcademyRecommendationEngine.categoryProgress(completedIds, inProgressIds)
            .associateBy { it.categoryId }
    }
    val hasAnyProgress = summary.completedCount > 0 || summary.inProgressCount > 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(UyanikColors.WarmCream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        // 1. Editorial Header
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "ÖĞRENME REHBERİ",
                color = UyanikColors.TrustNavy,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
            Text(
                text = "Uyanık Akademi",
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineLarge,
                color = UyanikColors.DeepInk,
            )
            Text(
                text = "Dolandırıcılık yöntemlerini tanıyın, kendinizi korumayı öğrenin.",
                style = MaterialTheme.typography.bodyLarge,
                color = UyanikColors.MutedSlate,
            )
        }

        // 2. Learning Progress Strip (Restrained editorial summary)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    stateDescription = "${summary.totalCount} eğitimden ${summary.completedCount} tanesi tamamlandı, yüzde ${summary.percent}"
                },
            shape = UyanikShapes.large,
            color = UyanikColors.CardWhite,
            border = BorderStroke(1.dp, UyanikColors.CardBorder),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "ÖĞRENME İLERLEMENİZ",
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                            .semantics { heading() },
                        color = UyanikColors.MutedSlate,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    )
                    Text(
                        text = "%${summary.percent}",
                        color = UyanikColors.SafeGreen,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                LinearProgressIndicator(
                    progress = { summary.fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = UyanikColors.SafeGreen,
                    trackColor = UyanikColors.SafeGreenSoft,
                )
                val completedCategories = categorySummaries.values.count { it.isComplete }
                Text(
                    text = "Tamamlanan: ${summary.completedCount}/${summary.totalCount}  •  Devam eden: ${summary.inProgressCount}  •  Kategori: $completedCategories/${AcademyCategory.entries.size}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UyanikColors.MutedSlate,
                )
            }
        }

        if (resetFeedback != null) {
            val isSuccess = resetFeedback == ResetFeedbackState.SUCCESS
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
                shape = UyanikShapes.medium,
                color = if (isSuccess) UyanikColors.SafeGreenSoft else UyanikColors.DangerRedSoft,
                border = BorderStroke(
                    1.dp,
                    if (isSuccess) UyanikColors.SafeGreenBorder else UyanikColors.DangerRedBorder,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (isSuccess) {
                            "Eğitim ilerlemeniz sıfırlandı."
                        } else {
                            "Eğitim ilerlemesi şu anda sıfırlanamadı. Lütfen tekrar deneyin."
                        },
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isSuccess) UyanikColors.SafeGreenInk else UyanikColors.DangerRed,
                        fontWeight = FontWeight.SemiBold,
                    )
                    TextButton(
                        onClick = onDismissResetFeedback,
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = if (isSuccess) UyanikColors.SafeGreenInk else UyanikColors.DangerRed,
                        ),
                    ) {
                        Text(
                            text = "Kapat",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // 3. Recommended Next Lesson (Deterministic offline recommendation via AcademyRecommendationEngine)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (recommendation.isOptionalReview) "TEKRAR GÖZ ATIN" else "SİZİN İÇİN ÖNERİLEN EĞİTİM",
                modifier = Modifier.semantics { heading() },
                color = UyanikColors.MutedSlate,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
            Surface(
                shape = UyanikShapes.large,
                color = if (recommendation.isOptionalReview) UyanikColors.SafeGreenSoft else UyanikColors.TrustNavySoft,
                border = BorderStroke(
                    1.dp,
                    if (recommendation.isOptionalReview) {
                        UyanikColors.SafeGreenBorder
                    } else {
                        UyanikColors.TrustNavy.copy(alpha = 0.25f)
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${recommendedLesson.durationMinutes} dakika • Sesli destekli",
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            color = UyanikColors.TrustNavy,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = when {
                                recommendation.isOptionalReview -> "Tekrar Önerisi"
                                recommendedCompleted -> "Tamamlandı"
                                recommendedInProgress -> "Devam Ediyor"
                                else -> "Önerilen"
                            },
                            color = if (recommendation.isOptionalReview || recommendedCompleted) {
                                UyanikColors.SafeGreen
                            } else {
                                UyanikColors.TrustNavy
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Text(
                        text = recommendation.reason.labelTr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (recommendation.isOptionalReview) {
                            UyanikColors.SafeGreenInk
                        } else {
                            UyanikColors.TrustNavy
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = recommendedLesson.title,
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineMedium,
                        color = UyanikColors.DeepInk,
                    )
                    Text(
                        text = recommendedLesson.summary,
                        style = MaterialTheme.typography.bodyLarge,
                        color = UyanikColors.DeepInk.copy(alpha = 0.84f),
                    )
                    Text(
                        text = "Eğitimleri tamamlamak her riski ortadan kaldırmaz; şüpheli durumlarda her zaman doğrulayın.",
                        style = MaterialTheme.typography.bodySmall,
                        color = UyanikColors.MutedSlate,
                    )
                    Button(
                        onClick = { onOpenFeatured(recommendedLesson) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .semantics { contentDescription = "Önerilen eğitime başla: ${recommendedLesson.title}" },
                        shape = UyanikShapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = UyanikColors.TrustNavy,
                            contentColor = Color.White,
                        ),
                    ) {
                        Text(
                            text = when {
                                recommendation.isOptionalReview || recommendedCompleted -> "Tekrar İncele"
                                recommendedInProgress -> "Eğitime Devam Et"
                                else -> "Eğitime Başla"
                            },
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // 4. Five Learning Categories (Unified hairline editorial list)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "KATEGORİLER",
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
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AcademyCategory.entries.forEachIndexed { idx, cat ->
                        val catLessons = AcademyCatalog.lessonsFor(cat)
                        val catProg = categorySummaries[cat.name] ?: CategoryProgressSummary(
                            categoryId = cat.name,
                            completedCount = 0,
                            inProgressCount = 0,
                            totalCount = catLessons.size,
                        )
                        val statusLabel = when {
                            catProg.isComplete -> "Tamamlandı"
                            catProg.isStarted -> "Devam ediyor"
                            else -> "Başlanmadı"
                        }
                        val statusColor = when {
                            catProg.isComplete -> UyanikColors.SafeGreen
                            catProg.isStarted -> UyanikColors.TrustNavy
                            else -> UyanikColors.MutedSlate
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 84.dp)
                                .clickable { onOpenCategory(cat) }
                                .semantics {
                                    role = Role.Button
                                    contentDescription = "${cat.title}. ${cat.description} ${catProg.totalCount} eğitimden ${catProg.completedCount} tamamlandı, yüzde ${catProg.percent}. Durum: $statusLabel."
                                }
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = UyanikShapes.small,
                                color = if (catProg.isComplete) UyanikColors.SafeGreenSoft else UyanikColors.WarmCream,
                                border = BorderStroke(
                                    1.dp,
                                    if (catProg.isComplete) UyanikColors.SafeGreenBorder else UyanikColors.CardBorder,
                                ),
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = cat.icon(),
                                        contentDescription = null,
                                        tint = if (catProg.isComplete) UyanikColors.SafeGreen else UyanikColors.TrustNavy,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = cat.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = UyanikColors.DeepInk,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = cat.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = UyanikColors.MutedSlate,
                                )
                                LinearProgressIndicator(
                                    progress = { catProg.fraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp),
                                    color = if (catProg.isComplete) UyanikColors.SafeGreen else UyanikColors.TrustNavy,
                                    trackColor = if (catProg.isComplete) UyanikColors.SafeGreenSoft else UyanikColors.NeutralSlateSoft,
                                )
                                Text(
                                    text = "${catProg.completedCount}/${catProg.totalCount} tamamlandı • %${catProg.percent} • $statusLabel",
                                    color = statusColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Icon(
                                imageVector = UyanikIcons.ChevronRight,
                                contentDescription = null,
                                tint = UyanikColors.MutedSlate,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (idx < AcademyCategory.entries.lastIndex) {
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

        if (hasAnyProgress) {
            OutlinedButton(
                onClick = onRequestReset,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .semantics {
                        contentDescription = "Eğitim ilerlemesini sıfırla. Onay penceresi açılır."
                    },
                shape = UyanikShapes.medium,
                border = BorderStroke(1.dp, UyanikColors.CardBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = UyanikColors.MutedSlate,
                ),
            ) {
                Text(
                    text = "Eğitim İlerlemesini Sıfırla",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun AcademyCategoryView(
    category: AcademyCategory,
    completedIds: Set<String>,
    inProgressIds: Set<String>,
    onBack: () -> Unit,
    onOpenLesson: (AcademyLesson) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lessons = remember(category) { AcademyCatalog.lessonsFor(category) }
    val catProg = remember(category, completedIds, inProgressIds) {
        AcademyRecommendationEngine.categoryProgressFor(category.name, completedIds, inProgressIds)
            ?: CategoryProgressSummary(category.name, 0, 0, lessons.size)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(UyanikColors.WarmCream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        BackNavRow(label = "Akademi", onBack = onBack)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "KATEGORİ",
                color = UyanikColors.TrustNavy,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
            Text(
                text = category.title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineLarge,
                color = UyanikColors.DeepInk,
            )
            Text(
                text = category.description,
                style = MaterialTheme.typography.bodyLarge,
                color = UyanikColors.MutedSlate,
            )
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { catProg.fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = if (catProg.isComplete) UyanikColors.SafeGreen else UyanikColors.TrustNavy,
                trackColor = if (catProg.isComplete) UyanikColors.SafeGreenSoft else UyanikColors.NeutralSlateSoft,
            )
            Text(
                text = "${catProg.completedCount}/${catProg.totalCount} eğitim tamamlandı • %${catProg.percent}",
                style = MaterialTheme.typography.bodyMedium,
                color = if (catProg.isComplete) UyanikColors.SafeGreen else UyanikColors.TrustNavy,
                fontWeight = FontWeight.SemiBold,
            )
            if (catProg.isComplete) {
                Text(
                    text = "Bu kategorideki tüm eğitimleri tamamladınız. Dilediğiniz zaman tekrar inceleyebilirsiniz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = UyanikColors.SafeGreenInk,
                )
            }
        }

        Surface(
            shape = UyanikShapes.large,
            color = UyanikColors.CardWhite,
            border = BorderStroke(1.dp, UyanikColors.CardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                lessons.forEachIndexed { idx, lesson ->
                    val statusLabel = when {
                        lesson.id in completedIds -> "Tamamlandı"
                        lesson.id in inProgressIds -> "Devam Ediyor"
                        else -> "Yeni"
                    }
                    val statusColor = when {
                        lesson.id in completedIds -> UyanikColors.SafeGreen
                        lesson.id in inProgressIds -> UyanikColors.CautionAmberDark
                        else -> UyanikColors.TrustNavy
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 84.dp)
                            .clickable { onOpenLesson(lesson) }
                            .semantics {
                                role = Role.Button
                                contentDescription = "${lesson.title}. ${lesson.durationMinutes} dakika. Durum: $statusLabel."
                            }
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "${lesson.durationMinutes} dakika • $statusLabel",
                                color = statusColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = lesson.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = UyanikColors.DeepInk,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = lesson.summary,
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
                    if (idx < lessons.lastIndex) {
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
}

@Composable
private fun AcademyLessonView(
    lesson: AcademyLesson,
    isCompleted: Boolean,
    onBack: () -> Unit,
    onCompleteLesson: () -> Unit,
    onReturnHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tts = remember(context) { SpeechTts(context) }
    val segments = remember(lesson) { lesson.audioSegments() }

    var playbackState by remember(lesson) { mutableStateOf(AudioPlaybackState.IDLE) }
    var segmentIndex by remember(lesson) { mutableIntStateOf(0) }
    var speakJob by remember(lesson) { mutableStateOf<Job?>(null) }

    var selectedOption by remember(lesson) { mutableStateOf<Int?>(null) }
    var quizCompleted by remember(lesson) { mutableStateOf(isCompleted) }

    DisposableEffect(tts) {
        onDispose {
            speakJob?.cancel()
            tts.shutdown()
        }
    }

    fun startOrResumeAudio() {
        speakJob?.cancel()
        val startIdx = if (playbackState == AudioPlaybackState.PAUSED) segmentIndex else 0
        playbackState = AudioPlaybackState.PLAYING
        speakJob = scope.launch {
            try {
                for (i in startIdx until segments.size) {
                    segmentIndex = i
                    tts.say(segments[i])
                }
                playbackState = AudioPlaybackState.IDLE
                segmentIndex = 0
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                playbackState = AudioPlaybackState.IDLE
            }
        }
    }

    fun pauseAudio() {
        playbackState = AudioPlaybackState.PAUSED
        speakJob?.cancel()
        speakJob = null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(UyanikColors.WarmCream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        BackHandler {
            speakJob?.cancel()
            onBack()
        }

        BackNavRow(label = lesson.category.title, onBack = {
            speakJob?.cancel()
            onBack()
        })

        // Lesson Editorial Title
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "${lesson.category.title.toTurkishUpper()} • ${lesson.durationMinutes} DAKİKA",
                color = UyanikColors.TrustNavy,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
            Text(
                text = lesson.title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineLarge,
                color = UyanikColors.DeepInk,
            )
        }

        // Audio Learning Bar (Reusing SpeechTts directly)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                    stateDescription = when (playbackState) {
                        AudioPlaybackState.IDLE -> "Sesli dinleme hazır"
                        AudioPlaybackState.PLAYING -> "Eğitim sesli okunuyor"
                        AudioPlaybackState.PAUSED -> "Sesli okuma duraklatıldı"
                    }
                },
            shape = UyanikShapes.medium,
            color = UyanikColors.CardWhite,
            border = BorderStroke(1.dp, UyanikColors.CardBorder),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = when (playbackState) {
                            AudioPlaybackState.IDLE -> "Sesli Dinleme"
                            AudioPlaybackState.PLAYING -> "Okunuyor (${segmentIndex + 1}/${segments.size})..."
                            AudioPlaybackState.PAUSED -> "Duraklatıldı (${segmentIndex + 1}/${segments.size})"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = UyanikColors.DeepInk,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Cihaz içi Türkçe seslendirme",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.MutedSlate,
                    )
                }
                Button(
                    onClick = {
                        if (playbackState == AudioPlaybackState.PLAYING) pauseAudio() else startOrResumeAudio()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .semantics {
                            contentDescription = when (playbackState) {
                                AudioPlaybackState.PLAYING -> "Sesli okumayı duraklat"
                                AudioPlaybackState.PAUSED -> "Sesli okumaya devam et"
                                AudioPlaybackState.IDLE -> "Eğitimi sesli dinle"
                            }
                        },
                    shape = UyanikShapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UyanikColors.TrustNavy,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(
                        imageVector = if (playbackState == AudioPlaybackState.PLAYING) UyanikIcons.Pause else UyanikIcons.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when (playbackState) {
                            AudioPlaybackState.PLAYING -> "Duraklat"
                            AudioPlaybackState.PAUSED -> "Devam Et"
                            AudioPlaybackState.IDLE -> "Dinle"
                        },
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        // 1. Realistic Scenario (Editorial left-accent quote block)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "1. ÖRNEK DURUM",
                modifier = Modifier.semantics { heading() },
                color = UyanikColors.MutedSlate,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
            Surface(
                shape = UyanikShapes.medium,
                color = UyanikColors.CardWhite,
                border = BorderStroke(1.dp, UyanikColors.CardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .heightIn(min = 96.dp)
                            .background(UyanikColors.TrustNavy),
                    )
                    Text(
                        text = "“${lesson.scenario}”",
                        modifier = Modifier.padding(18.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = UyanikColors.DeepInk,
                    )
                }
            }
        }

        // 2. What Happened?
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "2. NE OLDU?",
                modifier = Modifier.semantics { heading() },
                color = UyanikColors.MutedSlate,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
            Text(
                text = lesson.whatHappened,
                style = MaterialTheme.typography.bodyLarge,
                color = UyanikColors.DeepInk,
            )
        }

        HorizontalDivider(thickness = 1.dp, color = UyanikColors.CardBorder)

        // 3. Warning Signs
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "3. DİKKAT İŞARETLERİ",
                modifier = Modifier.semantics { heading() },
                color = UyanikColors.CautionAmberDark,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
            lesson.warningSigns.forEach { sign ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = UyanikIcons.Warning,
                        contentDescription = null,
                        tint = UyanikColors.CautionAmberDark,
                        modifier = Modifier.padding(top = 3.dp).size(18.dp),
                    )
                    Text(
                        text = sign,
                        style = MaterialTheme.typography.bodyLarge,
                        color = UyanikColors.DeepInk,
                    )
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = UyanikColors.CardBorder)

        // 4. What Should You Do?
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "4. NE YAPMALISINIZ?",
                modifier = Modifier.semantics { heading() },
                color = UyanikColors.SafeGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
            lesson.whatToDo.forEachIndexed { idx, step ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = "${idx + 1}.",
                        color = UyanikColors.SafeGreen,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodyLarge,
                        color = UyanikColors.DeepInk,
                    )
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = UyanikColors.CardBorder)

        // 5. Short Knowledge Check
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "5. KISA BİLGİ KONTROLÜ",
                modifier = Modifier.semantics { heading() },
                color = UyanikColors.TrustNavy,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
            Text(
                text = lesson.quiz.question,
                style = MaterialTheme.typography.titleMedium,
                color = UyanikColors.DeepInk,
                fontWeight = FontWeight.Bold,
            )
            lesson.quiz.options.forEachIndexed { idx, opt ->
                val isSelected = selectedOption == idx
                val isCorrect = idx == lesson.quiz.correctIndex
                val bg = when {
                    isSelected && isCorrect -> UyanikColors.SafeGreenSoft
                    isSelected && !isCorrect -> UyanikColors.CautionAmberSoft
                    else -> UyanikColors.CardWhite
                }
                val border = when {
                    isSelected && isCorrect -> UyanikColors.SafeGreenBorder
                    isSelected && !isCorrect -> UyanikColors.CautionAmberBorder
                    else -> UyanikColors.CardBorder
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable {
                            selectedOption = idx
                            if (idx == lesson.quiz.correctIndex) {
                                quizCompleted = true
                                onCompleteLesson()
                            }
                        }
                        .semantics {
                            role = Role.Button
                            contentDescription = "Seçenek ${idx + 1}: $opt"
                        },
                    shape = UyanikShapes.medium,
                    color = bg,
                    border = BorderStroke(1.5.dp, border),
                ) {
                    Text(
                        text = opt,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = UyanikColors.DeepInk,
                    )
                }
            }

            if (selectedOption != null) {
                val answeredCorrectly = selectedOption == lesson.quiz.correctIndex
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    shape = UyanikShapes.medium,
                    color = if (answeredCorrectly) UyanikColors.SafeGreenSoft else UyanikColors.CautionAmberSoft,
                    border = BorderStroke(
                        1.dp,
                        if (answeredCorrectly) UyanikColors.SafeGreenBorder else UyanikColors.CautionAmberBorder,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (answeredCorrectly) "Doğru Yanıt" else "Bir Kez Daha Düşünelim",
                            color = if (answeredCorrectly) UyanikColors.SafeGreen else UyanikColors.CautionAmberDark,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (answeredCorrectly) {
                                lesson.quiz.explanation
                            } else {
                                "Şüpheli bir durumda acele etmeden görüşmeyi sonlandırmak ve yakınınıza danışmak her zaman en güvenli adımdır. Yukarıdan başka bir seçenek deneyebilirsiniz."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = UyanikColors.DeepInk,
                        )
                    }
                }
            }
        }

        // 6. Completion Feedback
        if (quizCompleted) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
                shape = UyanikShapes.large,
                color = UyanikColors.SafeGreenSoft,
                border = BorderStroke(1.dp, UyanikColors.SafeGreenBorder),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = UyanikIcons.CheckCircle,
                            contentDescription = null,
                            tint = UyanikColors.SafeGreen,
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = "Eğitimi Tamamladınız",
                            style = MaterialTheme.typography.titleLarge,
                            color = UyanikColors.SafeGreen,
                        )
                    }
                    Text(
                        text = "İlerlemeniz cihaz içinde kaydedildi. Dilediğiniz zaman bu rehbere tekrar dönebilirsiniz.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UyanikColors.DeepInk,
                    )
                    OutlinedButton(
                        onClick = {
                            speakJob?.cancel()
                            onReturnHome()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = UyanikShapes.medium,
                    ) {
                        Text(
                            text = "Akademiye Dön",
                            color = UyanikColors.DeepInk,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun BackNavRow(label: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onBack)
            .semantics {
                role = Role.Button
                contentDescription = "Geri dön: $label"
            }
            .padding(end = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = UyanikIcons.ArrowBack,
            contentDescription = null,
            tint = UyanikColors.TrustNavy,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            color = UyanikColors.TrustNavy,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}
