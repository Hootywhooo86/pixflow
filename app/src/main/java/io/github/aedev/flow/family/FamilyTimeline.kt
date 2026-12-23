package io.github.aedev.flow.family

import io.github.aedev.flow.data.local.PrivacyGate
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

internal const val MAX_WAITING_EVENTS = 500
private const val EVENTS_PER_CALL = 100
private const val MS_PER_MINUTE = 60_000L

/** A skip to the end is not a finished video: at least this share of it has to have really played. */
private const val MIN_WATCHED_SHARE = 0.2

internal fun reallyWatched(
    watchedMs: Long,
    durationMs: Long,
): Boolean = durationMs > 0 && watchedMs >= durationMs * MIN_WATCHED_SHARE

/** Where events wait; [FamilyOptions] on the phone. */
internal interface FamilyEventQueue {
    suspend fun enabled(): Boolean

    suspend fun events(): List<FamilyEvent>

    suspend fun change(change: (List<FamilyEvent>) -> List<FamilyEvent>)
}

/**
 * Posts finished videos and songs to the family feed that 128bit Tracker's timeline shows. Only while signed in with
 * the switch on, and never during Deep Flow or while watch history is paused. Events wait on the phone until they are sent.
 */
@Singleton
internal class FamilyTimeline internal constructor(
    private val userId: suspend () -> String?,
    private val rpc: suspend (function: String, arguments: JsonObject) -> Any,
    private val queue: FamilyEventQueue,
    private val isPrivate: suspend () -> Boolean,
    private val zone: () -> ZoneId,
) {
    @Inject
    constructor(account: FamilyAccount, options: FamilyOptions, privacy: PrivacyGate) : this(
        account::currentUserId,
        account::rpc,
        object : FamilyEventQueue {
            override suspend fun enabled() = options.current().timeline

            override suspend fun events() = options.events()

            override suspend fun change(change: (List<FamilyEvent>) -> List<FamilyEvent>) = options.changeEvents(change)
        },
        { privacy.isDeepFlowActive() || privacy.isWatchHistoryPaused() },
        ZoneId::systemDefault,
    )

    private val sending = Mutex()

    /** True when it is waiting to be sent. */
    suspend fun finishedVideo(
        id: String,
        title: String,
        channel: String,
        watchedMs: Long,
        durationMs: Long,
        at: Long,
    ): Boolean {
        if (title.isBlank() || !reallyWatched(watchedMs, durationMs)) return false
        return add(
            dailyId(id, at),
            "video.watched",
            at,
            mapOf(
                "title" to JsonPrimitive(title),
                "channel" to JsonPrimitive(channel),
                "minutes" to JsonPrimitive((watchedMs / MS_PER_MINUTE).coerceAtLeast(1)),
                "url" to JsonPrimitive("https://www.youtube.com/watch?v=$id"),
            ),
        )
    }

    suspend fun listened(
        id: String,
        title: String,
        artist: String,
        at: Long,
    ): Boolean {
        if (title.isBlank()) return false
        return add(dailyId(id, at), "track.played", at, mapOf("title" to JsonPrimitive(title), "artist" to JsonPrimitive(artist)))
    }

    /** A level, badge or streak from the quest log; [key] tells one from the next. */
    suspend fun milestone(
        type: String,
        key: String,
        data: Map<String, JsonPrimitive>,
    ): Boolean = add("pixflow-$type-$key", type, System.currentTimeMillis(), data)

    /** Sends what waits; false when the rest has to be tried again later. */
    suspend fun flush(): Boolean =
        sending.withLock {
            val user = userId() ?: return@withLock true
            // What another account left behind is nobody else's business.
            queue.change { waiting -> waiting.filter { it.owner == user } }
            while (queue.enabled()) {
                val batch = queue.events().take(EVENTS_PER_CALL)
                if (batch.isEmpty()) break
                try {
                    rpc("log_events", buildJsonObject { put("events", JsonArray(batch.map(::wire))) })
                } catch (e: FamilyException) {
                    return@withLock e.rejected
                }
                queue.change { it - batch.toSet() }
            }
            true
        }

    /** The same video twice in a day is one line, the later one: the feed replaces an event sent again under its id. */
    private fun dailyId(
        mediaId: String,
        at: Long,
    ) = "pixflow-$mediaId-${Instant.ofEpochMilli(at).atZone(zone()).toLocalDate()}"

    private suspend fun add(
        id: String,
        type: String,
        at: Long,
        data: Map<String, JsonPrimitive>,
    ): Boolean {
        val user = userId() ?: return false
        if (!queue.enabled() || isPrivate()) return false
        val event = FamilyEvent(id, type, at, JsonObject(data), user)
        queue.change { waiting -> (waiting.filter { it.id != event.id } + event).takeLast(MAX_WAITING_EVENTS) }
        return true
    }

    private fun wire(event: FamilyEvent) =
        buildJsonObject {
            put("id", event.id)
            put("app", FamilySync.APP_KEY)
            put("type", event.type)
            put("at", event.at)
            put("data", event.data)
        }
}
