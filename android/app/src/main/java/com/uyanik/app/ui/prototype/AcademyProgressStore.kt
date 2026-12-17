package com.uyanik.app.ui.prototype

import android.content.Context

data class AcademyProgressSummary(
    val completedCount: Int,
    val inProgressCount: Int,
    val totalCount: Int,
) {
    val fraction: Float
        get() = if (totalCount <= 0) 0f else completedCount.toFloat() / totalCount.toFloat()

    val percent: Int
        get() = (fraction * 100f).toInt().coerceIn(0, 100)
}

/**
 * Lightweight, non-PII local learning progress persistence using app-private SharedPreferences.
 * Stores only static lesson IDs (excluded from cloud/ADB backup by existing allowBackup=false).
 */
class AcademyProgressStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun completedIds(): Set<String> =
        prefs.getStringSet(KEY_COMPLETED, emptySet())?.toSet() ?: emptySet()

    @Synchronized
    fun inProgressIds(): Set<String> =
        (prefs.getStringSet(KEY_IN_PROGRESS, emptySet())?.toSet() ?: emptySet()) - completedIds()

    @Synchronized
    fun markInProgress(lessonId: String) {
        if (lessonId in completedIds()) return
        val updated = inProgressIds() + lessonId
        prefs.edit().putStringSet(KEY_IN_PROGRESS, updated).commit()
    }

    @Synchronized
    fun markCompleted(lessonId: String) {
        val completed = completedIds() + lessonId
        val inProg = inProgressIds() - lessonId
        prefs.edit()
            .putStringSet(KEY_COMPLETED, completed)
            .putStringSet(KEY_IN_PROGRESS, inProg)
            .commit()
    }

    @Synchronized
    fun summary(totalLessons: Int = AcademyCatalog.LESSONS.size): AcademyProgressSummary =
        AcademyProgressSummary(
            completedCount = completedIds().size.coerceAtMost(totalLessons),
            inProgressCount = inProgressIds().size,
            totalCount = totalLessons,
        )

    /**
     * Atomically clears all local Academy learning progress.
     * Affects only [PREFS_NAME]; does not touch trusted contacts, Keystore keys, or ML assets.
     *
     * @return `true` if the clear operation was synchronously committed to disk.
     */
    @Synchronized
    fun resetProgress(): Boolean = prefs.edit().clear().commit()

    companion object {
        const val PREFS_NAME = "uyanik_academy_progress"
        private const val KEY_COMPLETED = "completed_lesson_ids"
        private const val KEY_IN_PROGRESS = "in_progress_lesson_ids"
    }
}
