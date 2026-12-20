package com.uyanik.app.ml

/**
 * Closed enum of non-identifying local AI lifecycle events (Version 4.1).
 * Strictly zero free-text fields, zero PII, zero transcripts, zero contacts, zero URLs/SMS.
 */
enum class LocalAiDiagnosticEvent {
    CLASSIFIER_RUN_SUCCESS,
    CLASSIFIER_RUN_FAILURE,
    MANUAL_RELEASE,
    IDLE_AUTO_EVICT,
    TRIM_MEMORY,
    LOW_MEMORY,
}

/**
 * Immutable, strictly numeric/enum diagnostic entry held in memory only.
 */
data class LocalAiDiagnosticEntry(
    val timestampMs: Long,
    val event: LocalAiDiagnosticEvent,
    val model: ActiveModel,
    val durationMs: Long = 0L,
)

/**
 * Bounded in-memory-only ring buffer for zero-PII operational diagnostics (Version 4.1).
 * Never persists to disk, never uploads, and never accepts free-text user content.
 */
object LocalAiDiagnostics {
    const val MAX_ENTRIES: Int = 32

    private val lock = Any()
    private val buffer = ArrayDeque<LocalAiDiagnosticEntry>(MAX_ENTRIES)

    fun record(
        event: LocalAiDiagnosticEvent,
        model: ActiveModel,
        durationMs: Long = 0L,
        timestampMs: Long = System.currentTimeMillis(),
    ) {
        synchronized(lock) {
            if (buffer.size >= MAX_ENTRIES) {
                buffer.removeFirst()
            }
            buffer.addLast(
                LocalAiDiagnosticEntry(
                    timestampMs = timestampMs,
                    event = event,
                    model = model,
                    durationMs = durationMs.coerceAtLeast(0L),
                )
            )
        }
    }

    fun snapshot(): List<LocalAiDiagnosticEntry> = synchronized(lock) { buffer.toList() }

    fun countOf(event: LocalAiDiagnosticEvent): Int = synchronized(lock) {
        buffer.count { it.event == event }
    }

    fun clear() {
        synchronized(lock) { buffer.clear() }
    }
}
