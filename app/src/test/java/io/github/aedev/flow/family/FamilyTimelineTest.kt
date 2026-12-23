package io.github.aedev.flow.family

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Test
import java.time.ZoneId

class FamilyTimelineTest {
    private var user: String? = "me"
    private var on = true
    private var hidden = false
    private var failure: FamilyException? = null
    private val sent = mutableListOf<JsonObject>()
    private val calls = mutableListOf<Int>()
    private var waiting = listOf<FamilyEvent>()

    private val timeline =
        FamilyTimeline(
            userId = { user },
            rpc = { function, arguments ->
                assertThat(function).isEqualTo("log_events")
                failure?.let { throw it }
                val events = arguments.getValue("events").jsonArray.map { it.jsonObject }
                calls += events.size
                sent += events
                JsonNull
            },
            queue =
                object : FamilyEventQueue {
                    override suspend fun enabled() = on

                    override suspend fun events() = waiting

                    override suspend fun change(change: (List<FamilyEvent>) -> List<FamilyEvent>) {
                        waiting = change(waiting)
                    }
                },
            isPrivate = { hidden },
            zone = { ZoneId.of("America/Chicago") },
        )

    private suspend fun finish(
        id: String = "abc",
        watchedMs: Long = 600_000,
        at: Long = 1_000_000,
    ) = timeline.finishedVideo(id, "Title", "Channel", watchedMs, durationMs = 600_000, at = at)

    @Test
    fun `a finished video and a song reach the feed as Tracker reads them`() =
        runBlocking<Unit> {
            assertThat(finish()).isTrue()
            assertThat(timeline.listened("song", "Tune", "Band", 2_000_000)).isTrue()
            assertThat(timeline.flush()).isTrue()

            assertThat(sent.map { it["app"] }.toSet()).containsExactly(JsonPrimitive("pixflow"))
            assertThat(sent.map { it["type"] }).containsExactly(JsonPrimitive("video.watched"), JsonPrimitive("track.played")).inOrder()
            assertThat(sent[0].getValue("data").jsonObject["title"]).isEqualTo(JsonPrimitive("Title"))
            assertThat(waiting).isEmpty()
        }

    @Test
    fun `nothing is kept or sent signed out, switched off, or in private`() =
        runBlocking<Unit> {
            user = null
            assertThat(finish()).isFalse()
            user = "me"
            on = false
            assertThat(finish()).isFalse()
            on = true
            hidden = true
            assertThat(finish()).isFalse()
            assertThat(waiting).isEmpty()
        }

    @Test
    fun `skipping to the end is not finishing`() =
        runBlocking<Unit> {
            assertThat(finish(watchedMs = 30_000)).isFalse()
        }

    @Test
    fun `offline events wait and go out later`() =
        runBlocking<Unit> {
            finish()
            failure = FamilyException("offline")
            assertThat(timeline.flush()).isFalse()
            assertThat(waiting).hasSize(1)
            failure = null
            assertThat(timeline.flush()).isTrue()
            assertThat(sent).hasSize(1)
        }

    @Test
    fun `the same video twice in a day is one event, on another day a second`() =
        runBlocking<Unit> {
            finish(at = 1_000_000)
            finish(at = 2_000_000)
            assertThat(waiting).hasSize(1)
            finish(at = 200_000_000)
            assertThat(waiting).hasSize(2)
        }

    @Test
    fun `one account's events never go to another`() =
        runBlocking<Unit> {
            finish()
            user = "someone else"
            assertThat(timeline.flush()).isTrue()
            assertThat(sent).isEmpty()
            assertThat(waiting).isEmpty()
        }

    @Test
    fun `the queue is capped and sent in batches`() =
        runBlocking<Unit> {
            repeat(MAX_WAITING_EVENTS + 20) { finish(id = "v$it") }
            assertThat(waiting).hasSize(MAX_WAITING_EVENTS)
            timeline.flush()
            assertThat(calls).containsExactly(100, 100, 100, 100, 100)
        }
}
