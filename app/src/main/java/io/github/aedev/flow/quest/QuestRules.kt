package io.github.aedev.flow.quest

import kotlinx.serialization.Serializable
import java.time.LocalDate

/** Watching this long makes a day count even when nothing was finished. */
private const val DAY_MS = 10 * 60 * 1000L
private const val MS_PER_MINUTE = 60_000L
private const val XP_PER_VIDEO = 10
private const val XP_PER_SONG = 2
private const val XP_PER_DAY = 20
private const val XP_STEP = 50

/** What was watched and heard on one day, by the phone's own calendar. */
@Serializable
data class QuestDay(
    val ms: Long = 0,
    val videos: Int = 0,
    val songs: Int = 0,
) {
    val counts: Boolean get() = videos > 0 || ms >= DAY_MS
}

internal enum class QuestBadge {
    FIRST_CLEAR,
    STREAK_3,
    STREAK_7,
    STREAK_30,
    STREAK_100,
    VIDEOS_10,
    VIDEOS_100,
    HOURS_10,
    HOURS_100,
    SONGS_100,
}

internal val STREAK_MILESTONES = listOf(3, 7, 30, 100, 365)

/** The score, worked out from the days alone, so it can never drift from them. */
internal data class QuestScore(
    val streak: Int,
    val bestStreak: Int,
    /** Today still needs something watched to keep the streak. */
    val atRisk: Boolean,
    val xp: Int,
    val level: Int,
    /** XP earned inside this level, and the XP this level takes. */
    val levelXp: Int,
    val levelSize: Int,
    val badges: Set<QuestBadge>,
)

/** [days] are keyed by ISO date. A streak is alive until a whole day passes without one that counts. */
internal fun questScore(
    days: Map<String, QuestDay>,
    today: LocalDate,
): QuestScore {
    val counted =
        days
            .filterValues { it.counts }
            .keys
            .map(LocalDate::parse)
            .filter { !it.isAfter(today) }
            .toSortedSet()
    var best = 0
    var run = 0
    var previous: LocalDate? = null
    for (day in counted) {
        run = if (previous?.plusDays(1) == day) run + 1 else 1
        best = maxOf(best, run)
        previous = day
    }
    val streak = if (previous != null && !previous.isBefore(today.minusDays(1))) run else 0

    val videos = days.values.sumOf { it.videos }
    val songs = days.values.sumOf { it.songs }
    val minutes = days.values.sumOf { it.ms / MS_PER_MINUTE }.toInt()
    val xp = minutes + videos * XP_PER_VIDEO + songs * XP_PER_SONG + counted.size * XP_PER_DAY
    var level = 1
    while (xp >= xpToReach(level + 1)) level++
    val badges =
        buildSet {
            if (videos >= 1) add(QuestBadge.FIRST_CLEAR)
            if (best >= 3) add(QuestBadge.STREAK_3)
            if (best >= 7) add(QuestBadge.STREAK_7)
            if (best >= 30) add(QuestBadge.STREAK_30)
            if (best >= 100) add(QuestBadge.STREAK_100)
            if (videos >= 10) add(QuestBadge.VIDEOS_10)
            if (videos >= 100) add(QuestBadge.VIDEOS_100)
            if (minutes >= 10 * 60) add(QuestBadge.HOURS_10)
            if (minutes >= 100 * 60) add(QuestBadge.HOURS_100)
            if (songs >= 100) add(QuestBadge.SONGS_100)
        }
    return QuestScore(
        streak = streak,
        bestStreak = best,
        atRisk = streak > 0 && today !in counted,
        xp = xp,
        level = level,
        levelXp = xp - xpToReach(level),
        levelSize = xpToReach(level + 1) - xpToReach(level),
        badges = badges,
    )
}

/** Level 2 at 100 XP, 3 at 300, 4 at 600: each level takes 100 more than the one before. */
internal fun xpToReach(level: Int): Int = XP_STEP * level * (level - 1)

/** Two devices' days as one. The larger number wins, so merging the same days again changes nothing. */
internal fun mergeQuestDays(
    one: Map<String, QuestDay>,
    two: Map<String, QuestDay>,
): Map<String, QuestDay> =
    (one.keys + two.keys).sorted().associateWith { day ->
        val a = one[day] ?: QuestDay()
        val b = two[day] ?: QuestDay()
        QuestDay(maxOf(a.ms, b.ms), maxOf(a.videos, b.videos), maxOf(a.songs, b.songs))
    }
