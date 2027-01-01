package io.github.aedev.flow.quest

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.aedev.flow.R
import io.github.aedev.flow.data.local.ViewHistory
import io.github.aedev.flow.data.local.dao.PlaylistDao
import io.github.aedev.flow.ui.components.settings.SettingsPage
import io.github.aedev.flow.ui.pixel.PixelFontFamily
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

/** A video counts as cleared from here on; the credits don't have to be watched. */
private const val CLEARED = 0.9
private const val BAR_CELLS = 12

/** A playlist as a level: every video in it is a stage. */
internal data class QuestLevel(
    val id: String,
    val name: String,
    val cleared: Int,
    val stages: Int,
)

internal data class QuestState(
    val score: QuestScore,
    /** The last seven days, oldest first. */
    val week: List<Boolean>,
    val levels: List<QuestLevel>,
)

@HiltViewModel
internal class QuestViewModel
    @Inject
    constructor(
        store: QuestStore,
        playlists: PlaylistDao,
        history: ViewHistory,
    ) : ViewModel() {
        val state =
            combine(store.days, playlists.getVideoPlaylistsWithCount(), history.invalidations()) { days, lists, _ ->
                val today = LocalDate.now()
                QuestState(
                    score = questScore(days, today),
                    week = (6L downTo 0L).map { days["${today.minusDays(it)}"]?.counts == true },
                    levels =
                        lists.filter { it.videoCount > 0 }.map {
                            val stages = playlists.getVideoIdsInPlaylist(it.playlist.id)
                            val cleared =
                                history
                                    .readProgressRows(stages)
                                    .filter { row -> row.duration > 0 && row.position >= row.duration * CLEARED }
                                    .mapTo(HashSet()) { row -> row.videoId }
                            QuestLevel(
                                it.playlist.id,
                                it.playlist.name,
                                stages.count(cleared::contains),
                                it.videoCount,
                            )
                        },
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    }

private val QuestBadge.title: Int
    get() =
        when (this) {
            QuestBadge.FIRST_CLEAR -> R.string.quest_badge_first
            QuestBadge.STREAK_3 -> R.string.quest_badge_streak_3
            QuestBadge.STREAK_7 -> R.string.quest_badge_streak_7
            QuestBadge.STREAK_30 -> R.string.quest_badge_streak_30
            QuestBadge.STREAK_100 -> R.string.quest_badge_streak_100
            QuestBadge.VIDEOS_10 -> R.string.quest_badge_videos_10
            QuestBadge.VIDEOS_100 -> R.string.quest_badge_videos_100
            QuestBadge.HOURS_10 -> R.string.quest_badge_hours_10
            QuestBadge.HOURS_100 -> R.string.quest_badge_hours_100
            QuestBadge.SONGS_100 -> R.string.quest_badge_songs_100
        }

internal val QuestBadge.titleRes: Int get() = title

/** Settings > Quest log: the streak, the level, the badges, and playlists as levels to clear. */
@Composable
internal fun QuestScreen(
    onBack: (() -> Unit)?,
    highlight: String?,
    viewModel: QuestViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsPage(title = stringResource(R.string.quest_title), onBack = onBack, highlight = highlight) {
        val quest = state ?: return@SettingsPage
        group(key = "quest.score", header = R.string.quest_score, footer = R.string.quest_note) {
            row("quest.level") { LevelCard(quest.score, it) }
            row("quest.streak") { StreakCard(quest.score, quest.week, it) }
        }
        group(key = "quest.levels", header = R.string.quest_levels, footer = R.string.quest_levels_note) {
            quest.levels.forEachIndexed { index, level -> row("quest.level.${level.id}") { PlaylistLevel(index + 1, level, it) } }
        }
        group(key = "quest.badges", header = R.string.quest_badges) {
            QuestBadge.entries.forEach { badge -> row("quest.badge.${badge.name}") { BadgeRow(badge, badge in quest.score.badges, it) } }
        }
    }
}

@Composable
private fun QuestCard(
    shape: Shape,
    content: @Composable () -> Unit,
) {
    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

@Composable
internal fun LevelCard(
    score: QuestScore,
    shape: Shape,
) = QuestCard(shape) {
    Text(
        stringResource(R.string.quest_level, score.level),
        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = PixelFontFamily),
        color = MaterialTheme.colorScheme.primary,
    )
    CellBar(score.levelXp.toFloat() / score.levelSize, MaterialTheme.colorScheme.primary)
    Text(
        stringResource(R.string.quest_xp, score.levelXp, score.levelSize, score.level + 1),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun StreakCard(
    score: QuestScore,
    week: List<Boolean>,
    shape: Shape,
) = QuestCard(shape) {
    Text(
        pluralStringResource(R.plurals.quest_streak, score.streak, score.streak),
        style = MaterialTheme.typography.titleLarge.copy(fontFamily = PixelFontFamily),
    )
    Row(Modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        week.forEach {
            Cell(if (it) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceContainerHighest, Modifier.size(24.dp))
        }
    }
    Text(
        text =
            when {
                score.atRisk -> stringResource(R.string.quest_streak_risk)
                score.streak == 0 -> stringResource(R.string.quest_streak_start)
                else -> pluralStringResource(R.plurals.quest_streak_best, score.bestStreak, score.bestStreak)
            },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun PlaylistLevel(
    number: Int,
    level: QuestLevel,
    shape: Shape,
) = QuestCard(shape) {
    val isClear = level.cleared >= level.stages
    Text(stringResource(R.string.quest_world, number, level.name), style = MaterialTheme.typography.titleMedium, maxLines = 2)
    CellBar(
        level.cleared.toFloat() / level.stages,
        if (isClear) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
    )
    Text(
        if (isClear) stringResource(R.string.quest_level_clear) else stringResource(R.string.quest_stages, level.cleared, level.stages),
        style = MaterialTheme.typography.bodyMedium.run { if (isClear) copy(fontFamily = PixelFontFamily) else this },
        color = if (isClear) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun BadgeRow(
    badge: QuestBadge,
    earned: Boolean,
    shape: Shape,
) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = shape, color = colors.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Cell(if (earned) colors.primary else colors.surfaceContainerHighest, Modifier.size(20.dp))
            Text(stringResource(badge.title), Modifier.weight(1f), color = if (earned) colors.onSurface else colors.onSurfaceVariant)
            Text(
                stringResource(if (earned) R.string.quest_earned else R.string.quest_locked),
                style = MaterialTheme.typography.labelMedium,
                color = if (earned) colors.primary else colors.onSurfaceVariant,
            )
        }
    }
}

/** A health bar: whole cells, and at least one as soon as there is any progress. */
@Composable
private fun CellBar(
    fraction: Float,
    color: Color,
) {
    val filled = barCells(fraction)
    Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(BAR_CELLS) {
            Cell(if (it < filled) color else MaterialTheme.colorScheme.surfaceContainerHighest, Modifier.weight(1f).height(14.dp))
        }
    }
}

/** Full only when it really is. */
internal fun barCells(fraction: Float): Int =
    when {
        fraction <= 0f -> 0
        fraction >= 1f -> BAR_CELLS
        else -> (fraction * BAR_CELLS).toInt().coerceIn(1, BAR_CELLS - 1)
    }

@Composable
private fun Cell(
    color: Color,
    modifier: Modifier,
) = Box(modifier.background(color))
