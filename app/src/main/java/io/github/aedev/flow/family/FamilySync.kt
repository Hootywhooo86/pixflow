package io.github.aedev.flow.family

import io.github.aedev.flow.data.local.dao.SyncLogDao
import io.github.aedev.flow.data.local.entity.SyncLogEntity
import io.github.aedev.flow.quest.QuestDay
import io.github.aedev.flow.quest.QuestStore
import io.github.aedev.flow.sync.apply.PeerInfo
import io.github.aedev.flow.sync.apply.ReceivedCollection
import io.github.aedev.flow.sync.apply.SyncApplier
import io.github.aedev.flow.sync.apply.SyncApplyException
import io.github.aedev.flow.sync.apply.SyncChangeLedgerStore
import io.github.aedev.flow.sync.identity.DeviceIdentity
import io.github.aedev.flow.sync.identity.Hlc
import io.github.aedev.flow.sync.protocol.CollectionWire
import io.github.aedev.flow.sync.protocol.SyncCollection
import io.github.aedev.flow.sync.protocol.SyncSerialization
import io.github.aedev.flow.sync.protocol.asPages
import io.github.aedev.flow.sync2.changes.IncomingBatch
import io.github.aedev.flow.sync2.changes.applyBatches
import io.github.aedev.flow.sync2.changes.markSent
import io.github.aedev.flow.sync2.changes.outgoingBatches
import io.github.aedev.flow.sync2.changes.parseBatch
import io.github.aedev.flow.sync2.changes.recordKey
import io.github.aedev.flow.sync2.data.LinkedDatabase
import io.github.aedev.flow.sync2.data.SentDao
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

/** What the account keeps: channels and their groups, playlists, likes, settings, and where each video was left. */
internal val FAMILY_COLLECTIONS =
    listOf(
        SyncCollection.SUBSCRIBED_CHANNELS,
        SyncCollection.SUBSCRIPTIONS,
        SyncCollection.PLAYLISTS,
        SyncCollection.LIKES,
        SyncCollection.SETTINGS,
        SyncCollection.WATCH_HISTORY,
    )

/** The account keeps this many of the most recently watched videos; the phone keeps them all. */
private const val MAX_HISTORY = 1_000
private const val DOC_VERSION = 1
private const val ATTEMPTS = 3

/** This device's side of a sync. A test stands in for the phone with it. */
internal interface FamilyDevice {
    suspend fun export(): Map<String, CollectionWire>

    /** Merges [received] into what is here. Nothing is ever removed just because it is missing from it. */
    suspend fun merge(received: Map<String, ReceivedCollection>)

    /** Puts [theirs] into this device's quest log and returns the whole of it. */
    suspend fun mergeDays(theirs: Map<String, QuestDay>): Map<String, QuestDay>

    /** Forgets what changed here, so whatever the account holds counts as newer. */
    suspend fun forgetChanges()

    /** Small notes kept inside the database whose data they are about, so they go when it goes. */
    suspend fun note(name: String): String?

    suspend fun note(
        name: String,
        value: String,
    )
}

/**
 * Keeps Pixflow the same on every device signed in to one 128bit account, through the account's settings store under
 * Pixflow's own key. Every sync reads the account first and merges it here, record by record with the newest change
 * winning; only then does it send what is new. A read that fails, or that this version can't understand, sends nothing.
 */
@Singleton
internal class FamilySync internal constructor(
    private val userId: suspend () -> String?,
    private val rpc: suspend (function: String, arguments: JsonObject) -> JsonElement,
    private val sent: SentDao,
    private val device: FamilyDevice,
) {
    @Inject
    constructor(account: FamilyAccount, database: LinkedDatabase, device: PhoneFamilyDevice) :
        this(account::currentUserId, account::rpc, database.sent(), device)

    private val running = Mutex()

    /** Throws [FamilyException] when the account can't be read, merged or written; both sides then stay as they were. */
    suspend fun sync() =
        running.withLock {
            val user = userId() ?: return@withLock
            // First sync with this account, or the phone's database was rebuilt since the last one: what is missing
            // here was not deleted by anyone, so the account's copy has to win.
            if (device.note(USER) != user) {
                device.forgetChanges()
                FAMILY_COLLECTIONS.forEach { device.note(it, "") }
            }
            repeat(ATTEMPTS) { if (attempt(user)) return@withLock }
            throw FamilyException("Another device is syncing right now. Pixflow will try again.")
        }

    /** False when another device wrote to the account in the middle, so this has to start over from its version. */
    private suspend fun attempt(user: String): Boolean {
        val link = "family:$user"
        val answer = read()
        val account = collectionsOf(answer)
        val theirDays = daysOf(answer)
        val lines = account.mapValues { (_, records) -> records.map(SyncSerialization::canonicalJson) }
        val news =
            lines.filter { (name, records) ->
                records.isNotEmpty() && device.note(name) != SyncSerialization.collectionHash(records)
            }
        if (news.isNotEmpty()) {
            try {
                news.forEach { (name, records) -> SyncSerialization.checkRecords(name, records) }
                val batches = news.map { (name, records) -> IncomingBatch(name, link, "", 0, records) }
                applyBatches(
                    sent,
                    link,
                    batches,
                    System.currentTimeMillis(),
                    { keys -> device.export().filterKeys { it in keys } },
                    device::merge,
                )
            } catch (e: IllegalArgumentException) {
                throw unreadable(e)
            } catch (e: SyncApplyException) {
                throw FamilyException(e.message.orEmpty())
            }
        }
        device.note(USER, user)

        val days = device.mergeDays(theirDays)
        val own = device.export()
        val changed = HashMap<String, MutableSet<String>>()
        val outgoing =
            outgoingBatches(sent, own.asPages(), "", link, System.currentTimeMillis()) { batch ->
                changed.getOrPut(batch.collection) { HashSet() } += parseBatch(batch.content).lines
            }
        val next = FAMILY_COLLECTIONS.associateWith { combined(it, account[it].orEmpty(), own[it]?.lines.orEmpty(), changed[it].orEmpty()) }

        if (days != theirDays ||
            next != FAMILY_COLLECTIONS.associateWith { account[it].orEmpty().sortedBy { record -> recordKey(it, record) } }
        ) {
            if (read() != answer) return false
            val kept = (answer as? JsonObject)?.get(COLLECTIONS) as? JsonObject
            val document =
                buildJsonObject {
                    (answer as? JsonObject)?.forEach { (key, value) -> put(key, value) }
                    put(VERSION, DOC_VERSION)
                    put(COLLECTIONS, JsonObject(kept.orEmpty() + next.mapValues { JsonArray(it.value) }))
                    put(DAYS, Json.encodeToJsonElement(days))
                }
            rpc(
                "put_settings",
                buildJsonObject {
                    put("new_data", document)
                    put("app_key", APP_KEY)
                },
            )
        }
        markSent(sent, outgoing)
        next.forEach { (name, records) ->
            device.note(name, SyncSerialization.collectionHash(records.map(SyncSerialization::canonicalJson)))
        }
        return true
    }

    private suspend fun read(): JsonElement = rpc("get_settings", buildJsonObject { put("app_key", APP_KEY) })

    /** The account's records with this device's put in where they are new, changed, or newer than the account's. */
    private fun combined(
        collection: String,
        account: List<JsonObject>,
        own: List<String>,
        changed: Set<String>,
    ): List<JsonObject> {
        val byKey = account.mapNotNull { record -> recordKey(collection, record)?.let { it to record } }.toMap(LinkedHashMap())
        for (line in own) {
            val record = Json.parseToJsonElement(line).jsonObject
            val key = recordKey(collection, record) ?: continue
            val there = byKey[key]
            if (there == null || line in changed || stampOf(record) > stampOf(there)) byKey[key] = record
        }
        val kept =
            if (collection == SyncCollection.WATCH_HISTORY && byKey.size > MAX_HISTORY) {
                byKey.entries
                    .sortedWith(compareByDescending<Map.Entry<String, JsonObject>> { stampOf(it.value) }.thenBy { it.key })
                    .take(MAX_HISTORY)
                    .map { it.value }
            } else {
                byKey.values
            }
        return kept.sortedBy { recordKey(collection, it) }
    }

    private fun stampOf(record: JsonObject): Long =
        Hlc.decode((record["hlc"] ?: record["updatedHlc"])?.jsonPrimitive?.contentOrNull).physicalMs

    /** Nothing saved yet is an empty account. Anything else has to be a document this version knows. */
    private fun collectionsOf(answer: JsonElement): Map<String, List<JsonObject>> {
        if (answer is JsonNull) return emptyMap()
        try {
            val document = answer.jsonObject
            require(document[VERSION]?.jsonPrimitive?.intOrNull == DOC_VERSION)
            val collections = document.getValue(COLLECTIONS).jsonObject
            return FAMILY_COLLECTIONS
                .mapNotNull { name ->
                    (collections[name] as? JsonArray)?.let { name to it.map(JsonElement::jsonObject) }
                }.toMap()
        } catch (e: IllegalArgumentException) {
            throw unreadable(e)
        } catch (e: NoSuchElementException) {
            throw unreadable(e)
        }
    }

    private fun daysOf(answer: JsonElement): Map<String, QuestDay> =
        try {
            (answer as? JsonObject)
                ?.get(DAYS)
                ?.let { Json.decodeFromJsonElement<Map<String, QuestDay>>(it) }
                .orEmpty()
                .toSortedMap()
        } catch (e: IllegalArgumentException) {
            throw unreadable(e)
        }

    private fun unreadable(cause: Exception) =
        FamilyException("Your account's Pixflow data was saved by a newer version. Update Pixflow to sync.", rejected = true).apply {
            initCause(cause)
        }

    internal companion object {
        const val APP_KEY = "pixflow"
        private const val USER = "user"
        private const val VERSION = "v"
        private const val COLLECTIONS = "collections"
        private const val DAYS = "days"
    }
}

/** The phone, through the merges that linked devices already use. */
internal class PhoneFamilyDevice
    @Inject
    constructor(
        private val applier: SyncApplier,
        private val identity: DeviceIdentity,
        private val ledger: SyncChangeLedgerStore,
        private val notes: SyncLogDao,
        private val quest: QuestStore,
    ) : FamilyDevice {
        override suspend fun export(): Map<String, CollectionWire> {
            val all = applier.exportPayload(FAMILY_COLLECTIONS, identity.hlcNode(), identity.newClock().now().encode())
            return all.mapValues { (name, wire) ->
                // Each phone keeps its own language, so sending it would only go back and forth.
                val lines = if (name == SyncCollection.SETTINGS) wire.lines.filterNot { "\"key\":\"app_language\"" in it } else wire.lines
                CollectionWire(lines, lines.size)
            }
        }

        override suspend fun merge(received: Map<String, ReceivedCollection>) {
            applier.applyPayload(PeerInfo(PEER, "128bit account", "128bit"), received, identity.newClock().now().encode(), onceEach = false)
        }

        override suspend fun mergeDays(theirs: Map<String, QuestDay>) = quest.merge(theirs)

        override suspend fun forgetChanges() = ledger.reset()

        override suspend fun note(name: String): String? = notes.highWaterMark(NOTES, name)

        override suspend fun note(
            name: String,
            value: String,
        ) = notes.insert(SyncLogEntity(NOTES, name, NOTE, System.currentTimeMillis(), value))

        private companion object {
            const val PEER = "128bit-account"
            const val NOTE = "note"

            // Apart from the merge's own rows about the account.
            const val NOTES = "128bit-account-notes"
        }
    }
