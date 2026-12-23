package io.github.aedev.flow.family

import android.content.Context
import android.widget.Toast
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.aedev.flow.R
import io.github.aedev.flow.data.local.PrivacyGate
import io.github.aedev.flow.data.localmedia.LocalMediaIds
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.data.music.model.MusicTrack
import io.github.aedev.flow.data.profile.ProfileWork
import io.github.aedev.flow.quest.QuestScore
import io.github.aedev.flow.quest.QuestStore
import io.github.aedev.flow.quest.STREAK_MILESTONES
import io.github.aedev.flow.quest.titleRes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import java.time.LocalDate
import java.util.concurrent.TimeUnit

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface FamilyEntryPoint {
    fun account(): FamilyAccount

    fun options(): FamilyOptions

    fun timeline(): FamilyTimeline

    fun sync(): FamilySync

    fun quest(): QuestStore

    fun privacy(): PrivacyGate

    companion object {
        fun of(context: Context): FamilyEntryPoint =
            EntryPointAccessors.fromApplication(context.applicationContext, FamilyEntryPoint::class.java)
    }
}

/** Sends waiting timeline events and syncs with the account, once there is a connection. Does nothing while signed out. */
internal class FamilyWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!ProfileWork.belongsHere(this)) return Result.success()
        val family = FamilyEntryPoint.of(applicationContext)
        if (family.account().currentUserId() == null) return Result.success()
        val sent = family.timeline().flush()
        val synced = !inputData.getBoolean(SYNC, false) || sync(family)
        return if (sent && synced) Result.success() else Result.retry()
    }

    private suspend fun sync(family: FamilyEntryPoint): Boolean {
        val options = family.options().current()
        if (!options.sync) return true
        if (inputData.getBoolean(OPENING, false) && System.currentTimeMillis() - options.lastSyncAt < OPEN_INTERVAL_MS) return true
        return try {
            family.sync().sync()
            family.options().synced(null)
            true
        } catch (e: FamilyException) {
            family.options().synced(e.message)
            e.rejected
        }
    }

    companion object {
        private const val SYNC = "sync"
        private const val OPENING = "opening"
        private const val OPEN_INTERVAL_MS = 5 * 60 * 1000L

        fun sendEvents(context: Context) = enqueue(context, "family_events", sync = false, opening = false)

        fun syncOnOpen(context: Context) = enqueue(context, "family_sync_open", sync = true, opening = true)

        fun syncNow(context: Context) = enqueue(context, "family_sync", sync = true, opening = false)

        private fun enqueue(
            context: Context,
            name: String,
            sync: Boolean,
            opening: Boolean,
        ) {
            val work =
                OneTimeWorkRequestBuilder<FamilyWorker>()
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
                    .setInputData(ProfileWork.data(context, workDataOf(SYNC to sync, OPENING to opening)))
                    .addTag(ProfileWork.tag(context))
                    .build()
            // Replacing drops a failed run's wait. A sync that is cut short changes nothing it can't redo.
            WorkManager.getInstance(context).enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE, work)
        }
    }
}

/** The players call these; they return at once and never fail into playback. Nothing is kept in private. */
internal object FamilyActivity {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** [ms] more of a video or song has really played. */
    fun watched(
        context: Context,
        ms: Long,
    ) {
        if (ms > 0) record(context) { score(context) { add(LocalDate.now(), ms = ms) } }
    }

    fun finishedVideo(
        context: Context,
        video: Video,
        watchedMs: Long,
        durationMs: Long,
    ) = record(context) {
        if (!reallyWatched(watchedMs, durationMs)) return@record
        score(context) { add(LocalDate.now(), videoId = video.id) }
        if (!LocalMediaIds.isLocal(video.id)) {
            timeline().finishedVideo(video.id, video.title, video.channelName, watchedMs, durationMs, System.currentTimeMillis())
        }
    }

    fun listened(
        context: Context,
        track: MusicTrack,
        startedAtMs: Long,
    ) = record(context) {
        score(context) { add(LocalDate.now(), songId = track.videoId) }
        if (!LocalMediaIds.isLocal(track.videoId)) timeline().listened(track.videoId, track.title, track.artist, startedAtMs)
    }

    private fun record(
        context: Context,
        add: suspend FamilyEntryPoint.() -> Unit,
    ) {
        scope.launch {
            runCatching {
                val family = FamilyEntryPoint.of(context)
                if (family.privacy().run { isDeepFlowActive() || isWatchHistoryPaused() }) return@runCatching
                family.add()
                if (family.options().events().isNotEmpty()) FamilyWorker.sendEvents(context)
            }
        }
    }

    /** Adds to the quest log, and cheers for whatever that unlocked. */
    private suspend fun FamilyEntryPoint.score(
        context: Context,
        add: suspend QuestStore.() -> Pair<QuestScore, QuestScore>,
    ) {
        val (before, after) = quest().add()
        val cheers = mutableListOf<String>()
        if (after.level > before.level) {
            cheers += context.getString(R.string.quest_level_up, after.level)
            timeline().milestone("level.up", "${after.level}", mapOf("level" to JsonPrimitive(after.level)))
        }
        for (badge in after.badges - before.badges) {
            val name = context.getString(badge.titleRes)
            cheers += context.getString(R.string.quest_badge_unlocked, name)
            timeline().milestone("badge.unlocked", badge.name.lowercase(), mapOf("badge" to JsonPrimitive(name)))
        }
        if (after.streak > before.streak && after.streak in STREAK_MILESTONES) {
            timeline().milestone(
                "streak.milestone",
                "${after.streak}-${LocalDate.now()}",
                mapOf("tracker" to JsonPrimitive(context.getString(R.string.app_name)), "days" to JsonPrimitive(after.streak)),
            )
        }
        if (cheers.isNotEmpty()) {
            withContext(
                Dispatchers.Main,
            ) { Toast.makeText(context.applicationContext, cheers.joinToString("\n"), Toast.LENGTH_LONG).show() }
        }
    }
}
