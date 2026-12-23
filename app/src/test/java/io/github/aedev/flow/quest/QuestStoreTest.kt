package io.github.aedev.flow.quest

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [34])
class QuestStoreTest {
    @Test
    fun `days add up, repeats don't, and the score moves`() =
        runBlocking<Unit> {
            val store = QuestStore(RuntimeEnvironment.getApplication())
            val monday = LocalDate.parse("2026-03-02")
            val (before, after) = store.add(monday, videoId = "a")
            assertThat(before.streak).isEqualTo(0)
            assertThat(after.streak).isEqualTo(1)
            assertThat(after.badges - before.badges).containsExactly(QuestBadge.FIRST_CLEAR)

            store.add(monday, ms = 60_000)
            store.add(monday, videoId = "a")
            store.add(monday, songId = "b")
            assertThat(store.days.first()["2026-03-02"]).isEqualTo(QuestDay(60_000, 1, 1))

            assertThat(store.add(monday.plusDays(1), videoId = "a").second.streak).isEqualTo(2)
        }
}
