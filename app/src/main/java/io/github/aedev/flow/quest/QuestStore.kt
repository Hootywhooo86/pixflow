package io.github.aedev.flow.quest

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.aedev.flow.data.local.safePreferencesDataStore
import io.github.aedev.flow.data.profile.StoreScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

private val Context.questStore by safePreferencesDataStore(name = "pixel_quest", scope = StoreScope.PROFILE_PRIVATE)

/** The days behind the streak and XP. */
@Singleton
internal class QuestStore
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        private val daysKey = stringPreferencesKey("days")
        private val finishedTodayKey = stringPreferencesKey("finished_today")

        val days: Flow<Map<String, QuestDay>> = context.questStore.data.map { decode(it[daysKey]) }

        suspend fun merge(other: Map<String, QuestDay>): Map<String, QuestDay> {
            context.questStore.edit { it[daysKey] = Json.encodeToString(mergeQuestDays(decode(it[daysKey]), other)) }
            return days.first()
        }

        /** Adds to [today] and returns the score before and after. A video or song finished again the same day adds only its time. */
        suspend fun add(
            today: LocalDate,
            ms: Long = 0,
            videoId: String? = null,
            songId: String? = null,
        ): Pair<QuestScore, QuestScore> {
            lateinit var before: Map<String, QuestDay>
            lateinit var after: Map<String, QuestDay>
            context.questStore.edit { preferences ->
                before = decode(preferences[daysKey])
                val finished = preferences[finishedTodayKey].orEmpty().split('\n').takeIf { it.first() == "$today" } ?: listOf("$today")
                val id = videoId ?: songId
                val isNew = id != null && id !in finished
                val day = before["$today"] ?: QuestDay()
                after = before +
                    (
                        "$today" to
                            QuestDay(
                                ms = day.ms + ms.coerceAtLeast(0),
                                videos = day.videos + if (isNew && videoId != null) 1 else 0,
                                songs = day.songs + if (isNew && videoId == null) 1 else 0,
                            )
                    )
                preferences[daysKey] = Json.encodeToString(after)
                if (isNew) preferences[finishedTodayKey] = (finished + id).joinToString("\n")
            }
            return questScore(before, today) to questScore(after, today)
        }

        private fun decode(text: String?): Map<String, QuestDay> =
            text?.let { runCatching { Json.decodeFromString<Map<String, QuestDay>>(it) }.getOrNull() }.orEmpty()
    }
