/*
 * Copyright 2026 Uyanık Contributors
 *
 * Phase 3.4.1 (M3.4.1) — Deterministic, pure-Kotlin Academy recommendation engine.
 *
 * Strictly independent of Android, Compose, network, logging, and profiling.
 * Uses only the exact verified lesson IDs and category IDs from AcademyCatalog.
 */
package com.uyanik.app.safety

import com.uyanik.app.protection.ProtectionSource

data class AcademyLessonMeta(
    val id: String,
    val categoryId: String,
    val titleTr: String,
    val isFeatured: Boolean = false,
)

data class CategoryProgressSummary(
    val categoryId: String,
    val completedCount: Int,
    val inProgressCount: Int,
    val totalCount: Int,
) {
    /** Completed ratio clamped to `[0f, 1f]`; returns `0f` when `totalCount <= 0` (no division by zero). */
    val fraction: Float
        get() = if (totalCount <= 0) {
            0f
        } else {
            (completedCount.coerceAtLeast(0).toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
        }

    /** Integer completion percentage clamped to `0..100`. */
    val percent: Int
        get() = (fraction * 100f).toInt().coerceIn(0, 100)

    /** Alias for [percent] matching the M3.4.2 progress contract. */
    val completionPercentage: Int
        get() = percent

    /** `true` if at least one lesson in the category is completed or in progress. */
    val isStarted: Boolean
        get() = completedCount > 0 || inProgressCount > 0

    /** `true` if the category has at least one lesson and all lessons are completed. */
    val isComplete: Boolean
        get() = totalCount > 0 && completedCount >= totalCount
}

enum class RecommendationReason(val labelTr: String) {
    CONTINUE_IN_PROGRESS("Yarım kalan eğitiminize devam edin"),
    MATCHES_RECENT_INDICATOR("Son incelediğiniz konuya ilgili eğitim"),
    MATCHES_RECENT_CHANNEL("Son incelediğiniz alana ilgili eğitim"),
    NEXT_IN_CATALOG("Sıradaki temel güvenlik eğitimi"),
    OPTIONAL_REVIEW("Tüm eğitimleri tamamladınız; isterseniz tekrar göz atın"),
}

data class AcademyRecommendation(
    val lesson: AcademyLessonMeta,
    val reason: RecommendationReason,
    val isOptionalReview: Boolean = false,
)

object AcademyRecommendationEngine {
    /**
     * Exact verified offline lesson metadata matching [com.uyanik.app.ui.prototype.AcademyCatalog].
     * Cross-checked by SafetyIntelligenceTest to guarantee zero ID drift.
     */
    val KNOWN_CATEGORIES: List<String> = listOf("TELEFON", "SMS", "INTERNET", "BANKA", "GUNLUK")

    val KNOWN_LESSONS: List<AcademyLessonMeta> = listOf(
        AcademyLessonMeta("telefon_polis_savci", "TELEFON", "Telefonla Aradılar, Ne Yapmalıyım?", isFeatured = true),
        AcademyLessonMeta("telefon_banka", "TELEFON", "Banka Görevlisi Taklidi"),
        AcademyLessonMeta("sms_kargo", "SMS", "Sahte Kargo Mesajları"),
        AcademyLessonMeta("sms_odul", "SMS", "Ödül ve Hediye Dolandırıcılığı"),
        AcademyLessonMeta("banka_iban", "BANKA", "IBAN Üzerinden Para İsteme"),
        AcademyLessonMeta("internet_site", "INTERNET", "Sahte İnternet Siteleri"),
        AcademyLessonMeta("gunluk_sifre", "GUNLUK", "Şifre ve Doğrulama Kodu Talepleri"),
    )

    private val KNOWN_LESSON_IDS: Set<String> = KNOWN_LESSONS.mapTo(mutableSetOf()) { it.id }

    /**
     * Deterministic indicator/signal code -> verified offline lesson ID map.
     * Ordered explicitly for stable, reproducible tie-breaking.
     */
    private val INDICATOR_TO_LESSON: List<Pair<Set<String>, String>> = listOf(
        setOf("resmi_kimlik_iddiasi", "tehdit_aciliyet", "HGS_LEGAL") to "telefon_polis_savci",
        setOf("BANK_BLOCK", "EDEVLET_AID") to "telefon_banka",
        setOf("CARGO_FEE", "kurye_teslim") to "sms_kargo",
        setOf("PRIZE_SCAM") to "sms_odul",
        setOf("IBAN_PAYMENT", "para_altin_talebi", "BANKING_PAYMENT_LURE") to "banka_iban",
        setOf(
            "BRAND_IMPERSONATION", "SUSPICIOUS_SUBDOMAIN", "HOMOGRAPH_SCRIPT",
            "PUNYCODE_IDN", "URL_SHORTENER", "IP_HOST", "AT_USERINFO",
            "DANGEROUS_SCHEME", "MISLEADING_PATH", "SUSPICIOUS_EXTENSION",
        ) to "internet_site",
        setOf("CREDENTIAL_ASK", "CREDENTIAL_LURE", "sifre_bilgi_talebi") to "gunluk_sifre",
    )

    fun isKnownLesson(lessonId: String): Boolean = lessonId in KNOWN_LESSON_IDS

    fun isKnownCategory(categoryId: String): Boolean = categoryId in KNOWN_CATEGORIES

    fun findLesson(lessonId: String): AcademyLessonMeta? = KNOWN_LESSONS.firstOrNull { it.id == lessonId }

    /**
     * Returns the deterministic verified lesson ID matching the provided indicator/signal codes,
     * or `null` if no code matches.
     */
    fun lessonIdForIndicators(indicatorCodes: Iterable<String>): String? {
        val codeSet = SafetyCodeAllowlist.filterCodes(indicatorCodes)
        if (codeSet.isEmpty()) return null
        for ((triggers, lessonId) in INDICATOR_TO_LESSON) {
            if (triggers.any { it in codeSet }) return lessonId
        }
        return null
    }

    /**
     * Computes deterministic per-category progress summaries, ignoring unknown lesson IDs.
     */
    fun categoryProgress(
        completedIds: Set<String>,
        inProgressIds: Set<String>,
    ): List<CategoryProgressSummary> {
        val validCompleted = completedIds.intersect(KNOWN_LESSON_IDS)
        val validInProgress = inProgressIds.intersect(KNOWN_LESSON_IDS) - validCompleted
        return KNOWN_CATEGORIES.map { catId ->
            val catLessons = KNOWN_LESSONS.filter { it.categoryId == catId }
            CategoryProgressSummary(
                categoryId = catId,
                completedCount = catLessons.count { it.id in validCompleted },
                inProgressCount = catLessons.count { it.id in validInProgress },
                totalCount = catLessons.size,
            )
        }
    }

    /**
     * Computes progress for a single category, or `null` if [categoryId] is unknown.
     */
    fun categoryProgressFor(
        categoryId: String,
        completedIds: Set<String>,
        inProgressIds: Set<String>,
    ): CategoryProgressSummary? {
        if (!isKnownCategory(categoryId)) return null
        return categoryProgress(completedIds, inProgressIds).firstOrNull { it.categoryId == categoryId }
    }

    /**
     * Deterministic next-lesson recommendation. Never persists or profiles; ignores unknown IDs.
     */
    fun recommendNext(
        completedIds: Set<String> = emptySet(),
        inProgressIds: Set<String> = emptySet(),
        recentIndicatorCodes: Iterable<String> = emptySet(),
        lastSource: ProtectionSource? = null,
    ): AcademyRecommendation {
        val validCompleted = completedIds.intersect(KNOWN_LESSON_IDS)
        val validInProgress = inProgressIds.intersect(KNOWN_LESSON_IDS) - validCompleted
        val incomplete = KNOWN_LESSONS.filter { it.id !in validCompleted }

        // 1. Continue an in-progress lesson (catalog order for determinism)
        val continueLesson = KNOWN_LESSONS.firstOrNull { it.id in validInProgress }
        if (continueLesson != null) {
            return AcademyRecommendation(continueLesson, RecommendationReason.CONTINUE_IN_PROGRESS)
        }

        // 2. Match transient indicator codes if that lesson is still incomplete
        val matchedByCodeId = lessonIdForIndicators(recentIndicatorCodes)
        if (matchedByCodeId != null && matchedByCodeId !in validCompleted) {
            findLesson(matchedByCodeId)?.let {
                return AcademyRecommendation(it, RecommendationReason.MATCHES_RECENT_INDICATOR)
            }
        }

        // 3. Match last protection source channel if corresponding starter lesson is incomplete
        val sourceLessonId = when (lastSource) {
            ProtectionSource.CALL -> "telefon_polis_savci"
            ProtectionSource.SMS -> "sms_kargo"
            ProtectionSource.URL -> "internet_site"
            null -> null
        }
        if (sourceLessonId != null && sourceLessonId !in validCompleted) {
            findLesson(sourceLessonId)?.let {
                return AcademyRecommendation(it, RecommendationReason.MATCHES_RECENT_CHANNEL)
            }
        }

        // 4. First incomplete lesson in catalog order (defaults to featured lesson on empty progress)
        val nextIncomplete = incomplete.firstOrNull()
        if (nextIncomplete != null) {
            return AcademyRecommendation(nextIncomplete, RecommendationReason.NEXT_IN_CATALOG)
        }

        // 5. All lessons completed -> optional review of featured lesson (never claims immunity)
        val featured = KNOWN_LESSONS.firstOrNull { it.isFeatured } ?: KNOWN_LESSONS.first()
        return AcademyRecommendation(featured, RecommendationReason.OPTIONAL_REVIEW, isOptionalReview = true)
    }
}
