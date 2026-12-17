package com.uyanik.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.uyanik.app.ui.prototype.AcademyCatalog
import com.uyanik.app.ui.prototype.AcademyCategory
import com.uyanik.app.ui.prototype.AcademyProgressStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
