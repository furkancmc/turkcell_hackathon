package com.uyanik.app.call

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import java.util.UUID

/**
 * Persists unknown-call state machine snapshots, counters, and Keystore-backed HMAC safe-caller hashes
 * locally on-device (`SharedPreferences`, excluded from backup/D2D transfer).
 *
 * Raw phone numbers and plaintext salts are never stored.
 */
class CallTracker(
    context: Context,
    private val elapsedClock: () -> Long = { SystemClock.elapsedRealtime() },
    private val bootCountProvider: () -> Int = { readBootCount(context.applicationContext) },
    private val hasher: SecureCallerHasher = SecureCallerHasher(),
) {
    private val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        migrateLegacySchemaIfNeeded()
    }

    /**
     * SEC-H1 migration: removes legacy co-located plaintext `tuz` salt and 16-char SHA-256 hashes
     * when upgrading to Keystore HMAC-SHA256 (`SCHEMA_VERSION = 2`).
     */
    private fun migrateLegacySchemaIfNeeded() {
        val currentVersion = p.getInt(KEY_SCHEMA_VERSION, 1)
        if (currentVersion < SCHEMA_VERSION || p.contains(LEGACY_SALT_KEY)) {
            p.edit()
                .remove(LEGACY_SALT_KEY)
                .remove(KEY_SAFE_HASHES)
                .remove(KEY_LAST_HASH)
                .remove("bekleyen_bilinmeyen")
                .remove("isaret_zamani")
                .remove("cevap_zamani")
                .putInt(KEY_SCHEMA_VERSION, SCHEMA_VERSION)
                .apply()
        }
    }

    /** Cagri sonrasi soru esigi (varsayilan 45 sn). */
    var minSeconds: Int
        get() = p.getInt("min_saniye", CallPolicy.DEFAULT_MIN_POST_CALL_SECONDS)
        set(v) = p.edit().putInt("min_saniye", v).apply()

    /** Gorusme ici "hatta tutma" uyari esigi (varsayilan 4 dk = 240 sn). */
    var ongoingWarnSeconds: Int
        get() = p.getInt("gorusme_uyari_sn", CallPolicy.DEFAULT_ONGOING_WARN_SECONDS)
        set(v) = p.edit().putInt("gorusme_uyari_sn", v).apply()

    /** Gorusme ici yakin uyarisi esigi (varsayilan 6 dk = 360 sn). */
    var ongoingFamilySeconds: Int
        get() = p.getInt("gorusme_yakin_sn", CallPolicy.DEFAULT_ONGOING_FAMILY_SECONDS)
        set(v) = p.edit().putInt("gorusme_yakin_sn", v).apply()

    val unknownCount: Int get() = p.getInt("bilinmeyen_adet", 0)
    val unknownTotalSeconds: Long get() = p.getLong("bilinmeyen_toplam_sn", 0)
    val lastNumberHash: String? get() = p.getString(KEY_LAST_HASH, null)
    val safeHashCount: Int get() = safeHashes().size

    val activeCallId: String?
        get() = loadSnapshot().takeIf { it.isActiveUnknown }?.callId

    fun safeHashes(): Set<String> = p.getStringSet(KEY_SAFE_HASHES, emptySet())?.toSet() ?: emptySet()

    fun isSafeHash(hash: String?): Boolean = hash != null && hash in safeHashes()

    fun markLastCallerSafe(): Boolean {
        val h = lastNumberHash ?: return false
        val updated = safeHashes() + h
        p.edit().putStringSet(KEY_SAFE_HASHES, updated).apply()
        return true
    }

    fun clearSafeHashes() {
        p.edit().remove(KEY_SAFE_HASHES).apply()
    }

    fun isUnknownCallActive(): Boolean {
        val snap = loadSnapshot()
        return snap.isActiveUnknown && snap.bootCount == bootCountProvider()
    }

    fun isCallActive(callId: String?): Boolean {
        if (callId.isNullOrBlank()) return false
        val snap = loadSnapshot()
        return snap.isActiveUnknown && snap.callId == callId && snap.bootCount == bootCountProvider()
    }

    fun activeCallElapsedSeconds(): Int =
        loadSnapshot().activeElapsedSeconds(elapsedClock(), bootCountProvider())

    fun hashCallerNumber(rawNumber: String): String? = hasher.hashOrNull(rawNumber)

    fun markUnknownIncoming(numberHash: String?) {
        val next = CallStateMachine.onUnknownIncoming(
            current = loadSnapshot(),
            callId = UUID.randomUUID().toString(),
            numberHash = numberHash,
            nowElapsedMs = elapsedClock(),
            bootCount = bootCountProvider(),
        )
        saveSnapshot(next)
        if (numberHash != null) {
            p.edit().putString(KEY_LAST_HASH, numberHash).apply()
        } else {
            p.edit().remove(KEY_LAST_HASH).apply()
        }
    }

    fun onRinging() {
        val next = CallStateMachine.onRinging(loadSnapshot(), elapsedClock(), bootCountProvider())
        saveSnapshot(next)
    }

    /** OFFHOOK: returns the active `callId` if ongoing-call guards should be scheduled, else `null`. */
    fun onAnswered(): String? {
        val res = CallStateMachine.onOffhook(loadSnapshot(), elapsedClock(), bootCountProvider())
        saveSnapshot(res.next)
        return if (res.shouldScheduleGuard) res.callId else null
    }

    /** IDLE: unconditionally clears active/ringing state; returns true if post-call QuestionActivity should open. */
    fun onEnded(): Boolean {
        val res = CallStateMachine.onIdle(
            current = loadSnapshot(),
            nowElapsedMs = elapsedClock(),
            bootCount = bootCountProvider(),
            minSeconds = minSeconds,
            safeHashes = safeHashes(),
        )
        saveSnapshot(res.next)
        if (res.countedDurationSeconds > 0) {
            p.edit()
                .putInt("bilinmeyen_adet", unknownCount + 1)
                .putLong("bilinmeyen_toplam_sn", unknownTotalSeconds + res.countedDurationSeconds)
                .apply()
        }
        return res.shouldTriggerPostCall
    }

    fun loadSnapshot(): CallSnapshot {
        val phaseName = p.getString(KEY_PHASE, CallPhase.IDLE.name) ?: CallPhase.IDLE.name
        val phase = runCatching { CallPhase.valueOf(phaseName) }.getOrDefault(CallPhase.IDLE)
        return CallSnapshot(
            phase = phase,
            callId = p.getString(KEY_CALL_ID, null),
            numberHash = p.getString(KEY_ACTIVE_HASH, null),
            markedElapsedMs = p.getLong(KEY_MARKED_ELAPSED, 0L),
            answeredElapsedMs = p.getLong(KEY_ANSWERED_ELAPSED, 0L),
            bootCount = p.getInt(KEY_BOOT_COUNT, 0),
        )
    }

    private fun saveSnapshot(snap: CallSnapshot) {
        p.edit()
            .putString(KEY_PHASE, snap.phase.name)
            .putString(KEY_CALL_ID, snap.callId)
            .putString(KEY_ACTIVE_HASH, snap.numberHash)
            .putLong(KEY_MARKED_ELAPSED, snap.markedElapsedMs)
            .putLong(KEY_ANSWERED_ELAPSED, snap.answeredElapsedMs)
            .putInt(KEY_BOOT_COUNT, snap.bootCount)
            .apply()
    }

    companion object {
        const val PREFS_NAME = "uyanik_calls"
        const val SCHEMA_VERSION = 2
        private const val KEY_SCHEMA_VERSION = "schema_version"
        private const val LEGACY_SALT_KEY = "tuz"
        private const val KEY_SAFE_HASHES = "guvenli_hashler"
        private const val KEY_LAST_HASH = "son_hash"
        private const val KEY_PHASE = "sm_phase"
        private const val KEY_CALL_ID = "sm_call_id"
        private const val KEY_ACTIVE_HASH = "sm_active_hash"
        private const val KEY_MARKED_ELAPSED = "sm_marked_elapsed"
        private const val KEY_ANSWERED_ELAPSED = "sm_answered_elapsed"
        private const val KEY_BOOT_COUNT = "sm_boot_count"

        fun hashNumber(context: Context, number: String): String? =
            CallTracker(context).hashCallerNumber(number)

        private fun readBootCount(context: Context): Int =
            runCatching {
                Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
            }.getOrDefault(0)
    }
}
