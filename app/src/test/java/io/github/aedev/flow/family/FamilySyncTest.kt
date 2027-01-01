package io.github.aedev.flow.family

import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.quest.QuestDay
import io.github.aedev.flow.quest.mergeQuestDays
import io.github.aedev.flow.sync.apply.ReceivedCollection
import io.github.aedev.flow.sync.canonical.CanonicalSetting
import io.github.aedev.flow.sync.canonical.CanonicalSubscribedChannel
import io.github.aedev.flow.sync.canonical.CanonicalWatchHistory
import io.github.aedev.flow.sync.merge.SettingsMerger
import io.github.aedev.flow.sync.merge.SubscribedChannelsMerger
import io.github.aedev.flow.sync.merge.WatchHistoryMerger
import io.github.aedev.flow.sync.protocol.CollectionWire
import io.github.aedev.flow.sync.protocol.SyncCollection
import io.github.aedev.flow.sync.protocol.SyncSerialization
import io.github.aedev.flow.sync2.data.LastSent
import io.github.aedev.flow.sync2.data.SentDao
import io.github.aedev.flow.sync2.data.SentRecord
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Test

/** Phones that keep their data in memory and merge it with the app's real merge rules. */
class FamilySyncTest {
    private class Account {
        var data: JsonElement = JsonNull
        var writes = 0
        var offline = false
        var beforeSecondRead: (suspend () -> Unit)? = null
        private var reads = 0

        suspend fun rpc(
            function: String,
            arguments: JsonObject,
        ): JsonElement {
            if (offline) throw FamilyException("offline")
            assertThat(arguments["app_key"]).isEqualTo(JsonPrimitive("pixflow"))
            if (function == "put_settings") {
                writes++
                data = arguments.getValue("new_data")
                return JsonNull
            }
            reads++
            if (reads == 2) beforeSecondRead?.also { beforeSecondRead = null }?.invoke()
            return data
        }
    }

    private class Phone(
        account: Account,
        val node: String,
        user: String = "me",
    ) : FamilyDevice,
        SentDao {
        val channels = LinkedHashMap<String, CanonicalSubscribedChannel>()
        val history = LinkedHashMap<String, CanonicalWatchHistory>()
        val settings = LinkedHashMap<String, CanonicalSetting>()
        val notes = HashMap<String, String>()
        private val sentRows = HashMap<Triple<String, String, String>, SentRecord>()
        var days = mapOf<String, QuestDay>()
        var forgot = 0
        var merges = 0
        val family = FamilySync({ user }, account::rpc, this, this)

        fun subscribe(
            id: String,
            at: Long,
            deleted: Boolean = false,
        ) {
            channels[id] = CanonicalSubscribedChannel(channelId = id, hlc = "$at:0:$node", deleted = deleted)
        }

        fun watch(
            id: String,
            at: Long,
            progress: Double,
        ) {
            history[id] = CanonicalWatchHistory(videoId = id, title = id, watchedAtMs = at, progress = progress, hlc = "$at:0:$node")
        }

        fun set(
            key: String,
            value: String,
            at: Long,
        ) {
            settings[key] = CanonicalSetting(key, JsonPrimitive(value), "$at:0:$node")
        }

        val live get() = channels.values.filter { !it.deleted }.map { it.channelId }

        override suspend fun export(): Map<String, CollectionWire> =
            mapOf(
                SyncCollection.SUBSCRIBED_CHANNELS to SyncSerialization.encodeSubscribedChannels(channels.values.toList()),
                SyncCollection.WATCH_HISTORY to SyncSerialization.encodeWatchHistory(history.values.toList()),
                SyncCollection.SETTINGS to SyncSerialization.encodeSettings(settings.values.toList()),
            )

        override suspend fun merge(received: Map<String, ReceivedCollection>) {
            merges++
            received[SyncCollection.SUBSCRIBED_CHANNELS]?.let { rc ->
                SubscribedChannelsMerger
                    .merge(channels.values.toList(), SyncSerialization.decodeSubscribedChannels(rc.lines))
                    .associateByTo(channels) { it.channelId }
            }
            received[SyncCollection.WATCH_HISTORY]?.let { rc ->
                WatchHistoryMerger
                    .merge(history.values.toList(), SyncSerialization.decodeWatchHistory(rc.lines))
                    .associateByTo(history) { it.videoId }
            }
            received[SyncCollection.SETTINGS]?.let { rc ->
                SettingsMerger
                    .merge(settings.values.toList(), SyncSerialization.decodeSettings(rc.lines))
                    .associateByTo(settings) { it.key }
            }
        }

        override suspend fun mergeDays(theirs: Map<String, QuestDay>): Map<String, QuestDay> {
            days = mergeQuestDays(days, theirs)
            return days
        }

        override suspend fun forgetChanges() {
            forgot++
        }

        override suspend fun note(name: String) = notes[name]

        override suspend fun note(
            name: String,
            value: String,
        ) {
            notes[name] = value
        }

        override suspend fun forKeys(
            link: String,
            collection: String,
            keys: List<String>,
        ) = forCollection(link, collection).filter { it.recordKey in keys }

        override suspend fun forCollection(
            link: String,
            collection: String,
        ) = sentRows.values.filter { it.link == link && it.collection == collection }

        override suspend fun lastSent(link: String): List<LastSent> = emptyList()

        override suspend fun upsert(records: List<SentRecord>) =
            records.forEach {
                sentRows[Triple(it.link, it.collection, it.recordKey)] =
                    it
            }
    }

    private val account = Account()

    private suspend fun failure(block: suspend () -> Unit) =
        try {
            block()
            null
        } catch (e: FamilyException) {
            e
        }

    @Test
    fun `a new empty phone takes the account's data and erases none of it`() =
        runBlocking<Unit> {
            val old = Phone(account, "aaaa").apply { subscribe("one", 5) }.apply { watch("v", 5, 0.4) }
            old.family.sync()
            val before = account.data

            val new = Phone(account, "bbbb")
            new.family.sync()

            assertThat(new.live).containsExactly("one")
            assertThat(new.history["v"]?.progress).isEqualTo(0.4)
            assertThat(account.data).isEqualTo(before)
            assertThat(account.writes).isEqualTo(1)
        }

    @Test
    fun `two phones end up with everything from both`() =
        runBlocking<Unit> {
            val one = Phone(account, "aaaa").apply { subscribe("one", 5) }
            val two = Phone(account, "bbbb").apply { subscribe("two", 6) }
            one.family.sync()
            two.family.sync()
            one.family.sync()

            assertThat(one.live).containsExactly("one", "two")
            assertThat(two.live).containsExactly("one", "two")
        }

    @Test
    fun `an unsubscribe reaches the other phone and stays`() =
        runBlocking<Unit> {
            val one = Phone(account, "aaaa").apply { subscribe("one", 5) }
            val two = Phone(account, "bbbb")
            one.family.sync()
            two.family.sync()
            two.subscribe("one", 9, deleted = true)
            two.family.sync()
            one.family.sync()

            assertThat(one.live).isEmpty()
            assertThat(two.live).isEmpty()
        }

    @Test
    fun `the newest change to a setting wins whichever phone syncs last`() =
        runBlocking<Unit> {
            val one = Phone(account, "aaaa").apply { set("autoplay", "old", 5) }
            val two = Phone(account, "bbbb").apply { set("autoplay", "new", 9) }
            two.family.sync()
            one.family.sync()
            two.family.sync()

            assertThat(one.settings["autoplay"]?.value).isEqualTo(JsonPrimitive("new"))
            assertThat(two.settings["autoplay"]?.value).isEqualTo(JsonPrimitive("new"))
        }

    @Test
    fun `a failed read writes nothing and changes nothing here`() =
        runBlocking<Unit> {
            Phone(account, "aaaa").apply { subscribe("one", 5) }.family.sync()
            val before = account.data
            account.offline = true
            val two = Phone(account, "bbbb").apply { subscribe("two", 6) }

            assertThat(failure { two.family.sync() }).isNotNull()
            assertThat(two.live).containsExactly("two")
            assertThat(account.data).isEqualTo(before)
            assertThat(account.writes).isEqualTo(1)
        }

    @Test
    fun `data this version can't read is never written over`() =
        runBlocking<Unit> {
            for (saved in listOf(
                """{"v":2,"collections":{}}""",
                """{"something":"else"}""",
                "[]",
                """{"v":1,"collections":{"subscribed_channels":[{"channelId":{}}]}}""",
            )) {
                account.data = Json.parseToJsonElement(saved)
                val phone = Phone(account, "aaaa").apply { subscribe("one", 5) }
                assertThat(failure { phone.family.sync() }).isNotNull()
                assertThat(account.data).isEqualTo(Json.parseToJsonElement(saved))
            }
            assertThat(account.writes).isEqualTo(0)
        }

    @Test
    fun `what another phone saves in the middle is kept`() =
        runBlocking<Unit> {
            val one = Phone(account, "aaaa").apply { subscribe("one", 5) }
            account.beforeSecondRead = { Phone(account, "bbbb").apply { subscribe("two", 6) }.family.sync() }
            one.family.sync()

            assertThat(one.live).containsExactly("one", "two")
            val three = Phone(account, "cccc")
            three.family.sync()
            assertThat(three.live).containsExactly("one", "two")
        }

    @Test
    fun `nothing new means nothing is sent or merged again`() =
        runBlocking<Unit> {
            val one = Phone(account, "aaaa").apply { subscribe("one", 5) }
            val two = Phone(account, "bbbb")
            one.family.sync()
            two.family.sync()
            val merges = two.merges
            repeat(3) {
                one.family.sync()
                two.family.sync()
            }
            assertThat(account.writes).isEqualTo(1)
            assertThat(two.merges).isEqualTo(merges)
        }

    @Test
    fun `a new phone picks up the streak and never lowers it`() =
        runBlocking<Unit> {
            val one = Phone(account, "aaaa").apply { days = mapOf("2026-03-01" to QuestDay(videos = 4)) }
            one.family.sync()
            val two = Phone(account, "bbbb").apply { days = mapOf("2026-03-02" to QuestDay(videos = 1)) }
            two.family.sync()
            one.family.sync()
            one.family.sync()
            assertThat(two.days).isEqualTo(one.days)
            assertThat(one.days["2026-03-01"]).isEqualTo(QuestDay(videos = 4))
            assertThat(account.writes).isEqualTo(2)
        }

    @Test
    fun `an account emptied elsewhere is filled again from the phone`() =
        runBlocking<Unit> {
            val one = Phone(account, "aaaa").apply { subscribe("one", 5) }
            one.family.sync()
            account.data = JsonNull
            one.family.sync()

            val two = Phone(account, "bbbb")
            two.family.sync()
            assertThat(two.live).containsExactly("one")
        }

    @Test
    fun `changes are forgotten for a new account or a rebuilt database, and only then`() =
        runBlocking<Unit> {
            val phone = Phone(account, "aaaa")
            phone.family.sync()
            phone.family.sync()
            assertThat(phone.forgot).isEqualTo(1)

            phone.notes.clear()
            phone.family.sync()
            assertThat(phone.forgot).isEqualTo(2)
        }

    @Test
    fun `the account keeps the latest thousand videos and settles`() =
        runBlocking<Unit> {
            val phone = Phone(account, "aaaa")
            repeat(1_050) { phone.watch("v$it", 1_000L + it, 0.5) }
            phone.family.sync()
            phone.family.sync()

            val two = Phone(account, "bbbb")
            two.family.sync()
            assertThat(two.history).hasSize(1_000)
            assertThat(two.history).containsKey("v1049")
            assertThat(two.history).doesNotContainKey("v0")
            assertThat(phone.history).hasSize(1_050)
            assertThat(account.writes).isEqualTo(1)
        }
}
