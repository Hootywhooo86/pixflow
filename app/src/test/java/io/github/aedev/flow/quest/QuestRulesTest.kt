package io.github.aedev.flow.quest

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class QuestRulesTest {
    private val today = LocalDate.parse("2026-03-02")
    private val video = QuestDay(videos = 1)

    private fun score(vararg days: Pair<String, QuestDay>) = questScore(mapOf(*days), today)

    @Test
    fun `nothing watched is level one with no streak`() {
        val score = score()
        assertThat(score.level).isEqualTo(1)
        assertThat(score.streak).isEqualTo(0)
        assertThat(score.badges).isEmpty()
        assertThat(score.levelSize).isEqualTo(100)
    }

    @Test
    fun `one finished video or ten minutes makes a day count`() {
        assertThat(QuestDay(videos = 1).counts).isTrue()
        assertThat(QuestDay(ms = 600_000).counts).isTrue()
        assertThat(QuestDay(ms = 599_999, songs = 1).counts).isFalse()
    }

    @Test
    fun `a streak runs across a month's end and survives until today is over`() {
        val score = score("2026-02-27" to video, "2026-02-28" to video, "2026-03-01" to video)
        assertThat(score.streak).isEqualTo(3)
        assertThat(score.atRisk).isTrue()
        assertThat(score("2026-03-01" to video, "2026-03-02" to video).atRisk).isFalse()
    }

    @Test
    fun `a missed day ends the streak but not the best one or its badge`() {
        val score = score("2026-02-25" to video, "2026-02-26" to video, "2026-02-27" to video, "2026-03-02" to video)
        assertThat(score.streak).isEqualTo(1)
        assertThat(score.bestStreak).isEqualTo(3)
        assertThat(score.badges).contains(QuestBadge.STREAK_3)
        assertThat(score("2026-02-28" to video).streak).isEqualTo(0)
    }

    @Test
    fun `a day ahead of the clock doesn't count towards the streak`() {
        assertThat(score("2026-03-02" to video, "2026-03-03" to video).streak).isEqualTo(1)
    }

    @Test
    fun `levels take a hundred XP more each time`() {
        assertThat((1..4).map(::xpToReach)).containsExactly(0, 100, 300, 600).inOrder()
        // 80 minutes and the day's 20.
        val score = score("2026-03-02" to QuestDay(ms = 80 * 60_000L))
        assertThat(score.xp).isEqualTo(100)
        assertThat(score.level).isEqualTo(2)
        assertThat(score.levelXp).isEqualTo(0)
        assertThat(score.levelSize).isEqualTo(200)
    }

    @Test
    fun `merging devices takes the larger numbers and can be repeated`() {
        val one = mapOf("2026-03-01" to QuestDay(5, 2, 0), "2026-03-02" to video)
        val two = mapOf("2026-03-01" to QuestDay(9, 1, 3))
        val merged = mergeQuestDays(one, two)
        assertThat(merged["2026-03-01"]).isEqualTo(QuestDay(9, 2, 3))
        assertThat(merged["2026-03-02"]).isEqualTo(video)
        assertThat(mergeQuestDays(merged, two)).isEqualTo(merged)
    }

    @Test
    fun `a bar is full only when everything is cleared`() {
        assertThat(barCells(0f)).isEqualTo(0)
        assertThat(barCells(0.01f)).isEqualTo(1)
        assertThat(barCells(0.99f)).isEqualTo(11)
        assertThat(barCells(1f)).isEqualTo(12)
    }
}
