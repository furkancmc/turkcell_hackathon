package com.uyanik.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.uyanik.app.safety.AcademyRecommendationEngine
import com.uyanik.app.safety.CategoryProgressSummary
import com.uyanik.app.safety.RecommendationReason
import com.uyanik.app.ui.prototype.AcademyCatalog
import com.uyanik.app.ui.prototype.AcademyCategory
import com.uyanik.app.ui.prototype.AcademyProgressStore
import com.uyanik.app.ui.prototype.AcademyRoute
import com.uyanik.app.ui.prototype.AcademyRouteCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Regression & content-integrity tests for Phase 3.1 Uyanık Akademi.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AcademyLogicTest {
    private lateinit var ctx: Context
    private lateinit var store: AcademyProgressStore

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        ctx.getSharedPreferences(AcademyProgressStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        store = AcademyProgressStore(ctx)
    }

    @Test
    fun allFiveCategoriesHaveBundledOfflineLessonsWithValidQuizzesAndAudioSegments() {
        assertEquals(5, AcademyCategory.entries.size)
        assertEquals(7, AcademyCatalog.LESSONS.size)
        assertEquals("Telefonla Aradılar, Ne Yapmalıyım?", AcademyCatalog.FEATURED_LESSON.title)

        for (cat in AcademyCategory.entries) {
            assertTrue("Category ${cat.title} must have >=1 lesson", AcademyCatalog.lessonsFor(cat).isNotEmpty())
        }
        for (lesson in AcademyCatalog.LESSONS) {
            assertTrue(lesson.scenario.isNotBlank())
            assertTrue(lesson.whatHappened.isNotBlank())
            assertTrue(lesson.warningSigns.isNotEmpty())
            assertTrue(lesson.whatToDo.isNotEmpty())
            assertEquals(4, lesson.audioSegments().size)
            assertTrue(lesson.quiz.correctIndex in lesson.quiz.options.indices)
            assertFalse("Lessons must never make absolute safety claims", lesson.whatToDo.joinToString(" ").contains("tamamen güvendesiniz", ignoreCase = true))
        }
    }

    @Test
    fun progressStoreTracksInProgressCompletedAndPercentWithoutPii() {
        val initial = store.summary()
        assertEquals(0, initial.completedCount)
        assertEquals(0, initial.inProgressCount)
        assertEquals(0, initial.percent)

        store.markInProgress("telefon_polis_savci")
        store.markInProgress("sms_kargo")
        val mid = store.summary()
        assertEquals(0, mid.completedCount)
        assertEquals(2, mid.inProgressCount)

        store.markCompleted("telefon_polis_savci")
        val after = store.summary()
        assertEquals(1, after.completedCount)
        assertEquals(1, after.inProgressCount)
        assertEquals(14, after.percent) // 1/7 = 14%
        assertTrue("telefon_polis_savci" in store.completedIds())
        assertFalse("Completed lesson must leave inProgress set", "telefon_polis_savci" in store.inProgressIds())
    }

    @Test
    fun categoryProgressSummaryHandlesEmptyPartialFullAndUnknownIds() {
        val empty = AcademyRecommendationEngine.categoryProgress(emptySet(), emptySet())
        assertEquals(5, empty.size)
        for (item in empty) {
            assertEquals(0, item.completedCount)
            assertEquals(0, item.inProgressCount)
            assertEquals(0, item.percent)
            assertEquals(0, item.completionPercentage)
            assertEquals(0f, item.fraction, 0.0001f)
            assertFalse(item.isStarted)
            assertFalse(item.isComplete)
        }

        val completed = setOf("telefon_polis_savci", "sms_kargo", "sms_odul", "unknown_lesson_999")
        val inProgress = setOf("banka_iban", "telefon_polis_savci", "also_unknown")
        val progress = AcademyRecommendationEngine.categoryProgress(completed, inProgress)
            .associateBy { it.categoryId }

        val telefon = progress["TELEFON"]!!
        assertEquals(1, telefon.completedCount)
        assertEquals(0, telefon.inProgressCount)
        assertEquals(2, telefon.totalCount)
        assertEquals(50, telefon.percent)
        assertTrue(telefon.isStarted)
        assertFalse(telefon.isComplete)

        val sms = progress["SMS"]!!
        assertEquals(2, sms.completedCount)
        assertEquals(2, sms.totalCount)
        assertEquals(100, sms.percent)
        assertTrue(sms.isStarted)
        assertTrue(sms.isComplete)

        val banka = progress["BANKA"]!!
        assertEquals(0, banka.completedCount)
        assertEquals(1, banka.inProgressCount)
        assertEquals(1, banka.totalCount)
        assertEquals(0, banka.percent)
        assertTrue(banka.isStarted)
        assertFalse(banka.isComplete)

        assertNull(AcademyRecommendationEngine.categoryProgressFor("UNKNOWN_CAT", completed, inProgress))
    }

    @Test
    fun categoryProgressSummaryGuardsDivisionByZeroAndClampsBounds() {
        val zero = CategoryProgressSummary("TELEFON", completedCount = 0, inProgressCount = 0, totalCount = 0)
        assertEquals(0f, zero.fraction, 0.0001f)
        assertEquals(0, zero.percent)
        assertEquals(0, zero.completionPercentage)
        assertFalse(zero.isStarted)
        assertFalse(zero.isComplete)

        val negative = CategoryProgressSummary("TELEFON", completedCount = -2, inProgressCount = 0, totalCount = 4)
        assertEquals(0f, negative.fraction, 0.0001f)
        assertEquals(0, negative.percent)
        assertFalse(negative.isStarted)
        assertFalse(negative.isComplete)

        val overflow = CategoryProgressSummary("TELEFON", completedCount = 5, inProgressCount = 0, totalCount = 2)
        assertEquals(1f, overflow.fraction, 0.0001f)
        assertEquals(100, overflow.percent)
        assertTrue(overflow.isStarted)
        assertTrue(overflow.isComplete)
    }

    @Test
    fun recommendationEngineDeterminismRefreshAfterCompletionAndAllComplete() {
        val first = AcademyRecommendationEngine.recommendNext()
        assertEquals("telefon_polis_savci", first.lesson.id)
        assertEquals(RecommendationReason.NEXT_IN_CATALOG, first.reason)
        assertFalse(first.isOptionalReview)

        val inProg = AcademyRecommendationEngine.recommendNext(
            completedIds = emptySet(),
            inProgressIds = setOf("sms_kargo"),
        )
        assertEquals("sms_kargo", inProg.lesson.id)
        assertEquals(RecommendationReason.CONTINUE_IN_PROGRESS, inProg.reason)

        val afterFirst = AcademyRecommendationEngine.recommendNext(
            completedIds = setOf("telefon_polis_savci"),
        )
        assertEquals("telefon_banka", afterFirst.lesson.id)
        assertEquals(RecommendationReason.NEXT_IN_CATALOG, afterFirst.reason)

        val allIds = AcademyRecommendationEngine.KNOWN_LESSONS.mapTo(mutableSetOf()) { it.id }
        val allDoneA = AcademyRecommendationEngine.recommendNext(completedIds = allIds)
        val allDoneB = AcademyRecommendationEngine.recommendNext(completedIds = allIds)
        assertEquals(allDoneA, allDoneB)
        assertEquals(RecommendationReason.OPTIONAL_REVIEW, allDoneA.reason)
        assertTrue(allDoneA.isOptionalReview)
        assertTrue(AcademyRecommendationEngine.isKnownLesson(allDoneA.lesson.id))

        val unknownOnly = AcademyRecommendationEngine.recommendNext(
            completedIds = setOf("fake_1"),
            inProgressIds = setOf("fake_2"),
        )
        assertTrue(AcademyRecommendationEngine.isKnownLesson(unknownOnly.lesson.id))
        assertEquals("telefon_polis_savci", unknownOnly.lesson.id)
    }

    @Test
    fun resetProgressAtomicallyClearsAcademyPrefsOnly() {
        val otherPrefs = ctx.getSharedPreferences("uyanik_yakin", Context.MODE_PRIVATE)
        otherPrefs.edit().putString("sentinel_key", "preserve_me").commit()

        store.markCompleted("telefon_polis_savci")
        store.markInProgress("sms_kargo")
        assertEquals(1, store.summary().completedCount)
        assertEquals(1, store.summary().inProgressCount)

        val cleared = store.resetProgress()
        assertTrue(cleared)
        assertTrue(store.completedIds().isEmpty())
        assertTrue(store.inProgressIds().isEmpty())
        assertEquals(0, store.summary().completedCount)
        assertEquals(0, store.summary().inProgressCount)
        assertEquals(0, store.summary().percent)

        assertEquals("preserve_me", otherPrefs.getString("sentinel_key", null))
        otherPrefs.edit().remove("sentinel_key").commit()
    }

    @Test
    fun progressPersistsAcrossFreshStoreInstanceWithoutReset() {
        store.markCompleted("telefon_polis_savci")
        store.markInProgress("internet_site")

        val reloaded = AcademyProgressStore(ctx)
        assertEquals(setOf("telefon_polis_savci"), reloaded.completedIds())
        assertEquals(setOf("internet_site"), reloaded.inProgressIds())
        assertEquals(1, reloaded.summary().completedCount)
        assertEquals(1, reloaded.summary().inProgressCount)
    }

    @Test
    fun academyRouteCodecRoundTripsStaticIdsAndFallsBackOnUnknown() {
        val homeEnc = AcademyRouteCodec.encode(AcademyRoute.Home)
        assertEquals(AcademyRoute.Home, AcademyRouteCodec.decode(homeEnc.kind, homeEnc.categoryId, homeEnc.lessonId, homeEnc.returnCategoryId))

        val catRoute = AcademyRoute.Category(AcademyCategory.TELEFON)
        val catEnc = AcademyRouteCodec.encode(catRoute)
        assertEquals("TELEFON", catEnc.categoryId)
        assertEquals(catRoute, AcademyRouteCodec.decode(catEnc.kind, catEnc.categoryId, catEnc.lessonId, catEnc.returnCategoryId))

        val lesson = AcademyCatalog.lessonById("telefon_polis_savci")!!
        val lessonRoute = AcademyRoute.Lesson(lesson, returnCategory = AcademyCategory.TELEFON)
        val lessonEnc = AcademyRouteCodec.encode(lessonRoute)
        assertEquals("telefon_polis_savci", lessonEnc.lessonId)
        assertEquals("TELEFON", lessonEnc.returnCategoryId)
        assertEquals(lessonRoute, AcademyRouteCodec.decode(lessonEnc.kind, lessonEnc.categoryId, lessonEnc.lessonId, lessonEnc.returnCategoryId))

        val directLessonRoute = AcademyRoute.Lesson(AcademyCatalog.lessonById("sms_kargo")!!, returnCategory = null)
        val directEnc = AcademyRouteCodec.encode(directLessonRoute)
        assertNull(directEnc.returnCategoryId)
        assertEquals(directLessonRoute, AcademyRouteCodec.decode(directEnc.kind, directEnc.categoryId, directEnc.lessonId, directEnc.returnCategoryId))

        // Unknown / malformed values safely fall back to Home.
        assertEquals(AcademyRoute.Home, AcademyRouteCodec.decode("UNKNOWN", null, null, null))
        assertEquals(AcademyRoute.Home, AcademyRouteCodec.decode(AcademyRouteCodec.KIND_CATEGORY, "NO_SUCH_CAT", null, null))
        assertEquals(AcademyRoute.Home, AcademyRouteCodec.decode(AcademyRouteCodec.KIND_LESSON, null, "no_such_lesson", null))
        assertEquals(AcademyRoute.Home, AcademyRouteCodec.decode(AcademyRouteCodec.KIND_LESSON, null, null, "TELEFON"))
    }

    @Test
    fun catalogLookupMatchesRecommendationEngineMetadata() {
        for (catId in AcademyRecommendationEngine.KNOWN_CATEGORIES) {
            assertNotNull("Missing category $catId in AcademyCatalog", AcademyCatalog.categoryById(catId))
        }
        for (meta in AcademyRecommendationEngine.KNOWN_LESSONS) {
            val lesson = AcademyCatalog.lessonById(meta.id)
            assertNotNull("Missing lesson ${meta.id} in AcademyCatalog", lesson)
            assertEquals(meta.categoryId, lesson!!.category.name)
            assertEquals(meta.titleTr, lesson.title)
        }
    }
}
