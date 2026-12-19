package com.example.media

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

enum class GcScheduleCadence(
    val hours: Long,
    val shortLabel: String,
    val fullLabel: String
) {
    DAILY_24H(24L, "Daily", "Every 24 hours"),
    EVERY_3_DAYS(72L, "3 Days", "Every 3 days"),
    WEEKLY_7D(168L, "Weekly", "Every 7 days");

    companion object {
        fun fromRaw(raw: String?): GcScheduleCadence =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DAILY_24H
    }
}

data class OrphanedMediaGcHistoryEntry(
    val executedAtMillis: Long,
    val source: String,
    val dryRun: Boolean,
    val orphanedFoundCount: Int,
    val removedCount: Int,
    val bytesReclaimed: Long,
    val summary: String
)

data class OrphanedMediaGcSnapshot(
    val scheduleEnabled: Boolean = true,
    val cadence: GcScheduleCadence = GcScheduleCadence.DAILY_24H,
    val scope: OrphanedMediaScope = OrphanedMediaScope(),
    val lastRunAtMillis: Long = 0L,
    val lastRunSource: String = "",
    val lastRunDryRun: Boolean = true,
    val lastScannedCount: Int = 0,
    val lastOrphansFoundCount: Int = 0,
    val lastRemovedCount: Int = 0,
    val lastStoryPhotosCount: Int = 0,
    val lastVoiceClipsCount: Int = 0,
    val lastProfileAvatarsCount: Int = 0,
    val lastBytesReclaimed: Long = 0L,
    val lastStorageBucketScanned: Boolean = false,
    val lastStorageBucketNote: String = "",
    val lastStatusSummary: String = "",
    val lastSampleOrphans: List<String> = emptyList(),
    val lifetimeRemovedCount: Long = 0L,
    val lifetimeBytesReclaimed: Long = 0L,
    val recentRuns: List<OrphanedMediaGcHistoryEntry> = emptyList()
)

object OrphanedMediaCleanupPrefs {
    private const val PREFS_NAME = "voxstage_admin_storage_gc_prefs"
    private const val KEY_SCHEDULE_ENABLED = "schedule_enabled"
    private const val KEY_CADENCE = "schedule_cadence"
    private const val KEY_SCOPE_STORIES = "scope_stories"
    private const val KEY_SCOPE_VOICE = "scope_voice"
    private const val KEY_SCOPE_AVATARS = "scope_avatars"
    private const val KEY_LAST_RUN_MS = "last_run_ms"
    private const val KEY_LAST_SOURCE = "last_source"
    private const val KEY_LAST_DRY_RUN = "last_dry_run"
    private const val KEY_LAST_SCANNED = "last_scanned"
    private const val KEY_LAST_FOUND = "last_found"
    private const val KEY_LAST_REMOVED = "last_removed"
    private const val KEY_LAST_STORIES = "last_stories"
    private const val KEY_LAST_VOICE = "last_voice"
    private const val KEY_LAST_AVATARS = "last_avatars"
    private const val KEY_LAST_BYTES = "last_bytes"
    private const val KEY_LAST_BUCKET_OK = "last_bucket_ok"
    private const val KEY_LAST_BUCKET_NOTE = "last_bucket_note"
    private const val KEY_LAST_SUMMARY = "last_summary"
    private const val KEY_LAST_SAMPLES_JSON = "last_samples_json"
    private const val KEY_LIFETIME_REMOVED = "lifetime_removed"
    private const val KEY_LIFETIME_BYTES = "lifetime_bytes"
    private const val KEY_HISTORY_JSON = "history_json"
    private const val MAX_HISTORY_ENTRIES = 5

    private val _snapshotFlow = MutableStateFlow(OrphanedMediaGcSnapshot())
    val snapshotFlow: StateFlow<OrphanedMediaGcSnapshot> = _snapshotFlow.asStateFlow()

    @Volatile
    private var loaded = false

    fun load(context: Context): OrphanedMediaGcSnapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val snapshot = OrphanedMediaGcSnapshot(
            scheduleEnabled = prefs.getBoolean(KEY_SCHEDULE_ENABLED, true),
            cadence = GcScheduleCadence.fromRaw(prefs.getString(KEY_CADENCE, GcScheduleCadence.DAILY_24H.name)),
            scope = OrphanedMediaScope(
                includeStoryPhotos = prefs.getBoolean(KEY_SCOPE_STORIES, true),
                includeVoiceClips = prefs.getBoolean(KEY_SCOPE_VOICE, true),
                includeProfileAvatars = prefs.getBoolean(KEY_SCOPE_AVATARS, true)
            ),
            lastRunAtMillis = prefs.getLong(KEY_LAST_RUN_MS, 0L),
            lastRunSource = prefs.getString(KEY_LAST_SOURCE, "").orEmpty(),
            lastRunDryRun = prefs.getBoolean(KEY_LAST_DRY_RUN, true),
            lastScannedCount = prefs.getInt(KEY_LAST_SCANNED, 0),
            lastOrphansFoundCount = prefs.getInt(KEY_LAST_FOUND, 0),
            lastRemovedCount = prefs.getInt(KEY_LAST_REMOVED, 0),
            lastStoryPhotosCount = prefs.getInt(KEY_LAST_STORIES, 0),
            lastVoiceClipsCount = prefs.getInt(KEY_LAST_VOICE, 0),
            lastProfileAvatarsCount = prefs.getInt(KEY_LAST_AVATARS, 0),
            lastBytesReclaimed = prefs.getLong(KEY_LAST_BYTES, 0L),
            lastStorageBucketScanned = prefs.getBoolean(KEY_LAST_BUCKET_OK, false),
            lastStorageBucketNote = prefs.getString(KEY_LAST_BUCKET_NOTE, "").orEmpty(),
            lastStatusSummary = prefs.getString(KEY_LAST_SUMMARY, "").orEmpty(),
            lastSampleOrphans = parseSamples(prefs.getString(KEY_LAST_SAMPLES_JSON, null)),
            lifetimeRemovedCount = prefs.getLong(KEY_LIFETIME_REMOVED, 0L),
            lifetimeBytesReclaimed = prefs.getLong(KEY_LIFETIME_BYTES, 0L),
            recentRuns = parseHistory(prefs.getString(KEY_HISTORY_JSON, null))
        )
        loaded = true
        _snapshotFlow.value = snapshot
        return snapshot
    }

    fun ensureLoaded(context: Context): OrphanedMediaGcSnapshot =
        if (loaded) _snapshotFlow.value else load(context)

    fun saveSettings(
        context: Context,
        scheduleEnabled: Boolean,
        cadence: GcScheduleCadence,
        scope: OrphanedMediaScope
    ): OrphanedMediaGcSnapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_SCHEDULE_ENABLED, scheduleEnabled)
            .putString(KEY_CADENCE, cadence.name)
            .putBoolean(KEY_SCOPE_STORIES, scope.includeStoryPhotos)
            .putBoolean(KEY_SCOPE_VOICE, scope.includeVoiceClips)
            .putBoolean(KEY_SCOPE_AVATARS, scope.includeProfileAvatars)
            .apply()
        return load(context)
    }

    fun recordRunResult(
        context: Context,
        result: OrphanedMediaGcResult
    ): OrphanedMediaGcSnapshot {
        val current = ensureLoaded(context)
        val newLifetimeRemoved = if (!result.dryRun) {
            current.lifetimeRemovedCount + result.totalRemovedCount.toLong()
        } else {
            current.lifetimeRemovedCount
        }
        val newLifetimeBytes = if (!result.dryRun) {
            current.lifetimeBytesReclaimed + result.bytesReclaimed
        } else {
            current.lifetimeBytesReclaimed
        }

        val entry = OrphanedMediaGcHistoryEntry(
            executedAtMillis = result.executedAtMillis,
            source = result.source,
            dryRun = result.dryRun,
            orphanedFoundCount = result.orphanedFoundCount,
            removedCount = result.totalRemovedCount,
            bytesReclaimed = result.bytesReclaimed,
            summary = result.statusSummary
        )
        val updatedHistory = (listOf(entry) + current.recentRuns).take(MAX_HISTORY_ENTRIES)

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putLong(KEY_LAST_RUN_MS, result.executedAtMillis)
            .putString(KEY_LAST_SOURCE, result.source)
            .putBoolean(KEY_LAST_DRY_RUN, result.dryRun)
            .putInt(KEY_LAST_SCANNED, result.totalScannedCount)
            .putInt(KEY_LAST_FOUND, result.orphanedFoundCount)
            .putInt(KEY_LAST_REMOVED, result.totalRemovedCount)
            .putInt(KEY_LAST_STORIES, result.storyPhotosCount)
            .putInt(KEY_LAST_VOICE, result.voiceClipsCount)
            .putInt(KEY_LAST_AVATARS, result.profileAvatarsCount)
            .putLong(KEY_LAST_BYTES, result.bytesReclaimed)
            .putBoolean(KEY_LAST_BUCKET_OK, result.storageBucketScanned)
            .putString(KEY_LAST_BUCKET_NOTE, result.storageBucketNote)
            .putString(KEY_LAST_SUMMARY, result.statusSummary)
            .putString(KEY_LAST_SAMPLES_JSON, encodeSamples(result.sampleOrphans))
            .putLong(KEY_LIFETIME_REMOVED, newLifetimeRemoved)
            .putLong(KEY_LIFETIME_BYTES, newLifetimeBytes)
            .putString(KEY_HISTORY_JSON, encodeHistory(updatedHistory))
            .apply()

        return load(context)
    }

    private fun encodeSamples(samples: List<String>): String {
        val arr = JSONArray()
        samples.take(6).forEach { arr.put(it) }
        return arr.toString()
    }

    private fun parseSamples(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i)
                    if (item.isNotBlank()) add(item)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeHistory(entries: List<OrphanedMediaGcHistoryEntry>): String {
        val arr = JSONArray()
        entries.take(MAX_HISTORY_ENTRIES).forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("ts", item.executedAtMillis)
                    put("src", item.source)
                    put("dry", item.dryRun)
                    put("found", item.orphanedFoundCount)
                    put("rem", item.removedCount)
                    put("bytes", item.bytesReclaimed)
                    put("sum", item.summary)
                }
            )
        }
        return arr.toString()
    }

    private fun parseHistory(raw: String?): List<OrphanedMediaGcHistoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        OrphanedMediaGcHistoryEntry(
                            executedAtMillis = obj.optLong("ts", 0L),
                            source = obj.optString("src", "Manual"),
                            dryRun = obj.optBoolean("dry", true),
                            orphanedFoundCount = obj.optInt("found", 0),
                            removedCount = obj.optInt("rem", 0),
                            bytesReclaimed = obj.optLong("bytes", 0L),
                            summary = obj.optString("sum", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

/**
 * Play-Policy-compliant WorkManager periodic background worker that runs the Admin
 * Orphaned Media & Storage Garbage Collector on the configured cadence (Daily / 3 Days / Weekly).
 */
class OrphanedMediaCleanupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val snapshot = OrphanedMediaCleanupPrefs.load(applicationContext)
        if (!snapshot.scheduleEnabled) {
            return Result.success()
        }
        if (!OrphanedMediaGarbageCollector.verifyCurrentUserIsAdmin(applicationContext)) {
            return Result.success()
        }

        return try {
            val result = OrphanedMediaGarbageCollector.runCleanup(
                context = applicationContext,
                dryRun = false,
                scope = snapshot.scope,
                source = "Scheduled"
            )
            OrphanedMediaCleanupPrefs.recordRunResult(applicationContext, result)
            Result.success()
        } catch (err: Exception) {
            Log.w(TAG, "Scheduled orphaned media GC failed; will retry", err)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "OrphanedMediaGCWorker"
        private const val UNIQUE_WORK_NAME = "voxstage_orphaned_media_gc"

        fun syncScheduleFromPrefs(
            context: Context,
            replaceExisting: Boolean = false
        ) {
            val snapshot = OrphanedMediaCleanupPrefs.load(context)
            if (snapshot.scheduleEnabled) {
                schedule(
                    context = context,
                    cadence = snapshot.cadence,
                    replaceExisting = replaceExisting
                )
            } else {
                cancel(context)
            }
        }

        fun schedule(
            context: Context,
            cadence: GcScheduleCadence,
            replaceExisting: Boolean = false
        ) {
            try {
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .setRequiresBatteryNotLow(true)
                    .build()
                val request = PeriodicWorkRequestBuilder<OrphanedMediaCleanupWorker>(
                    cadence.hours,
                    TimeUnit.HOURS,
                    2,
                    TimeUnit.HOURS
                )
                    .setConstraints(constraints)
                    .build()

                WorkManager.getInstance(context.applicationContext)
                    .enqueueUniquePeriodicWork(
                        UNIQUE_WORK_NAME,
                        if (replaceExisting) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
                        request
                    )
            } catch (err: Exception) {
                Log.w(TAG, "Failed to schedule OrphanedMediaCleanupWorker", err)
            }
        }

        fun cancel(context: Context) {
            try {
                WorkManager.getInstance(context.applicationContext)
                    .cancelUniqueWork(UNIQUE_WORK_NAME)
            } catch (err: Exception) {
                Log.w(TAG, "Failed to cancel OrphanedMediaCleanupWorker", err)
            }
        }

        suspend fun runManualCheck(
            context: Context,
            dryRun: Boolean
        ): OrphanedMediaGcResult {
            val snapshot = OrphanedMediaCleanupPrefs.ensureLoaded(context)
            val result = OrphanedMediaGarbageCollector.runCleanup(
                context = context,
                dryRun = dryRun,
                scope = snapshot.scope,
                source = if (dryRun) "Audit" else "Manual"
            )
            OrphanedMediaCleanupPrefs.recordRunResult(context, result)
            return result
        }
    }
}
