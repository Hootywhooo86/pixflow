package io.github.aedev.flow.family

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.aedev.flow.data.local.safePreferencesDataStore
import io.github.aedev.flow.data.profile.StoreScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import javax.inject.Inject
import javax.inject.Singleton

private val Context.familyOptionsStore by safePreferencesDataStore(name = "family_options", scope = StoreScope.PROFILE_PRIVATE)

/** One line for 128bit Tracker's timeline; see docs/FAMILY_EVENTS.md in 128bit-MTAB. [owner] is whose account it is for. */
@Serializable
internal data class FamilyEvent(
    val id: String,
    val type: String,
    val at: Long,
    val data: JsonObject,
    val owner: String,
)

data class FamilySettings(
    val sync: Boolean = true,
    val timeline: Boolean = true,
    val lastSyncAt: Long = 0,
    val lastError: String? = null,
)

/** The account page's switches, and the events still waiting to be sent. */
@Singleton
class FamilyOptions
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        private val syncKey = booleanPreferencesKey("sync")
        private val timelineKey = booleanPreferencesKey("timeline")
        private val lastSyncKey = longPreferencesKey("last_sync")
        private val errorKey = stringPreferencesKey("last_error")
        private val queueKey = stringPreferencesKey("events")

        val settings: Flow<FamilySettings> =
            context.familyOptionsStore.data.map {
                FamilySettings(it[syncKey] ?: true, it[timelineKey] ?: true, it[lastSyncKey] ?: 0, it[errorKey])
            }

        suspend fun current(): FamilySettings = settings.first()

        suspend fun setSync(on: Boolean) {
            context.familyOptionsStore.edit { it[syncKey] = on }
        }

        /** Off also drops what was still waiting: the viewer just said not to send it. */
        suspend fun setTimeline(on: Boolean) {
            context.familyOptionsStore.edit {
                it[timelineKey] = on
                if (!on) it.remove(queueKey)
            }
        }

        suspend fun synced(error: String?) {
            context.familyOptionsStore.edit {
                if (error == null) {
                    it[lastSyncKey] = System.currentTimeMillis()
                    it.remove(errorKey)
                } else {
                    it[errorKey] = error
                }
            }
        }

        internal suspend fun events(): List<FamilyEvent> = decode(context.familyOptionsStore.data.first()[queueKey])

        internal suspend fun changeEvents(change: (List<FamilyEvent>) -> List<FamilyEvent>) {
            context.familyOptionsStore.edit { preferences ->
                preferences[queueKey] = Json.encodeToString(change(decode(preferences[queueKey])))
            }
        }

        private fun decode(text: String?): List<FamilyEvent> =
            text?.let { runCatching { Json.decodeFromString<List<FamilyEvent>>(it) }.getOrNull() }.orEmpty()
    }
