package io.github.aedev.flow.ui.pixel

import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import io.github.aedev.flow.MainActivity
import io.github.aedev.flow.R
import io.github.aedev.flow.ui.IncomingLinks
import io.github.aedev.flow.ui.startup.SplashController
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.ceil
import kotlin.math.hypot

/** The whole animation, from the first pixel to the last one leaving. */
private const val BOOT_MS = 1_150f

/** A start slower than this goes straight to the app: the animation never adds to a long wait. */
private const val READY_WAIT_MS = 2_000L

/** The boot animation belongs to the process: a second activity in it is not a cold start. */
private object BootTurn {
    private var taken = false

    fun take(): Boolean = !taken.also { taken = true }
}

private fun IncomingLinks.opensSomething(): Boolean =
    videoId.value != null || route.value != null || downloadVideoId.value != null || musicPlayerRequest.value > 0

private fun Intent.isPlainLaunch(): Boolean =
    action == Intent.ACTION_MAIN && data == null && hasCategory(Intent.CATEGORY_LAUNCHER) &&
        !getBooleanExtra(MainActivity.EXTRA_BENCHMARK_BYPASS_ONBOARDING, false)

/**
 * On a cold start from the launcher, the play block builds itself from pixels, pops, sparkles while
 * PIXFLOW types in, and dissolves into the app, which has been composing underneath all along. It
 * starts where the system splash ends. A tap skips it, and a link that arrives meanwhile ends it.
 *
 * [blocked] is the app lock or a TV, neither of which gets it.
 */
@Composable
internal fun PixelBootAnimation(
    links: IncomingLinks,
    splash: SplashController,
    blocked: Boolean,
) {
    var over by rememberSaveable { mutableStateOf(false) }
    if (over) return
    val activity = LocalActivity.current
    val motionAllowed = rememberPixelMotionAllowed()
    val plays =
        remember {
            Snapshot.withoutReadObservation {
                shouldPlayBoot(
                    BootLaunch(
                        // Ready before the first composition means a crash report was shown first.
                        coldStart = BootTurn.take() && !splash.contentReady,
                        fromLauncher = activity?.intent?.isPlainLaunch() == true,
                        opensSomething = links.opensSomething(),
                        blocked = blocked,
                        motionAllowed = motionAllowed,
                    ),
                )
            }
        }
    if (!plays) {
        LaunchedEffect(Unit) { over = true }
        return
    }

    val store = rememberPixelFxStore()
    var progress by remember { mutableFloatStateOf(0f) }
    var skipped by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val ready =
            withTimeoutOrNull(READY_WAIT_MS) {
                val on = store.isOn(PixelFx.BOOT).first()
                while (on && !splash.contentReady) withFrameNanos {}
                on
            } == true
        if (ready) {
            val start = withFrameNanos { it }
            while (progress < 1f && !skipped && !links.opensSomething()) {
                progress = withFrameNanos { (it - start) / 1_000_000f / BOOT_MS }
            }
        }
        over = true
    }
    PixelBootFrame(
        progress = { progress },
        modifier =
            Modifier
                .clearAndSetSemantics {}
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown().consume()
                        skipped = true
                    }
                },
    )
}

/** One frame of the boot animation, [progress] running from 0 to 1. Read while drawing only. */
@Composable
internal fun PixelBootFrame(
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val logoColors = remember(colors.error) { bootLogoColors(colors.error) }
    val measurer = rememberTextMeasurer()
    val name = stringResource(R.string.pixel_boot_title)
    // Sized to go with the logo, whatever the reading size.
    val fontSize = with(LocalDensity.current) { 34.dp.toSp() }
    val title =
        remember(measurer, name, colors, fontSize) {
            val text =
                buildAnnotatedString {
                    withStyle(SpanStyle(color = colors.primary)) { append(name.take(3)) }
                    withStyle(SpanStyle(color = colors.onBackground)) { append(name.drop(3)) }
                }
            val style =
                TextStyle(fontFamily = PixelFontFamily, fontWeight = FontWeight.Bold, fontSize = fontSize, letterSpacing = 0.12.em)
            measurer.measure(text, style, softWrap = false)
        }
    val letterEnds = remember(title) { FloatArray(name.length) { title.getBoundingBox(it).right } }

    Spacer(
        modifier.fillMaxSize().drawWithCache {
            val block = ceil(minOf(size.width, size.height) / SCREEN_BLOCKS)
            val cols = ceil(size.width / block).toInt()
            val rows = ceil(size.height / block).toInt()
            val leaves = FloatArray(cols * rows) { screenBlockLeavesAt(it % cols, it / cols, cols, rows) }
            val cell = (minOf(size.width, size.height) * LOGO_WIDTH / LOGO_COLS).toInt().coerceAtLeast(1)
            onDrawBehind {
                val t = progress()
                drawScreen(t, colors.background, block, cols, leaves)
                val grown = if (t in POP_FROM..POP_TO) cell + maxOf(1, cell / 9) else cell
                val left = ((size.width - cell * LOGO_COLS) / 2).toInt()
                val top = ((size.height - cell * LOGO_ROWS) / 2 - title.size.height * 0.7f).toInt()
                val swell = grown - cell
                drawLogo(t, logoColors, grown, left - swell * LOGO_COLS / 2, top - swell * LOGO_ROWS / 2)
                drawSparkles(t, colors.primary, colors.secondary, cell, left, top)
                val typed = lettersTyped(t, letterEnds.size)
                if (typed > 0 && t < TITLE_LEAVES) {
                    val x = ((size.width - title.size.width) / 2).toInt().toFloat()
                    val y = top + (LOGO_ROWS + 3f) * cell
                    val end = x + letterEnds[typed - 1]
                    clipRect(right = end) { drawText(title, topLeft = Offset(x, y)) }
                    if (typed < letterEnds.size) {
                        drawRect(colors.secondary, Offset(end, y + title.size.height * 0.25f), Size(cell * 1f, title.size.height * 0.5f))
                    }
                }
            }
        },
    )
}

// The timeline, as fractions of BOOT_MS.
private const val LOGO_IN = 0.30f
private const val POP_FROM = 0.33f
private const val POP_TO = 0.40f
private const val TYPE_FROM = 0.34f
private const val TYPE_STEP = 0.032f
private const val LOGO_LEAVES = 0.70f
private const val TITLE_LEAVES = 0.74f
private const val SCREEN_LEAVES = 0.80f

private const val SCREEN_BLOCKS = 15
private const val LOGO_WIDTH = 0.44f

/** The play block. k outline, h highlight, l light, r body, d dark, s screen, w play mark. */
private val LOGO =
    listOf(
        "...kkkkkkkkkkkkkkkkkk...",
        ".kkhhhhhhhhhhhhhhhhhhkk.",
        ".khhllllllllllllllllrdk.",
        "khhlllllllllllllllllrrdk",
        "khlrrrssssssssssssrrrrdk",
        "khlrrssssssssssssssrrrdk",
        "khlrrssssswwsssssssrrrdk",
        "khlrrssssswwwwsssssrrrdk",
        "khlrrssssswwwwwwsssrrrdk",
        "khlrrssssswwwwwwsssrrrdk",
        "khlrrssssswwwwsssssrrrdk",
        "khlrrssssswwsssssssrrrdk",
        "khlrrssssssssssssssrrrdk",
        "khlrrrssssssssssssrrrrdk",
        "khrrrrrrrrrrrrrrrrrrrddk",
        ".kdrrrrrrrrrrrrrrrrrddk.",
        ".kkddddddddddddddddddkk.",
        "...kkkkkkkkkkkkkkkkkk...",
    )
private val LOGO_COLS = LOGO.first().length
private val LOGO_ROWS = LOGO.size
private const val LOGO_KEYS = "khlrdsw"

/** Colours for [LOGO_KEYS], all shaded from the block's own red. */
private fun bootLogoColors(body: Color): List<Color> =
    listOf(
        lerp(body, Color.Black, 0.72f),
        lerp(body, Color.White, 0.65f),
        lerp(body, Color.White, 0.25f),
        body,
        lerp(body, Color.Black, 0.35f),
        lerp(body, Color.Black, 0.82f),
        lerp(body, Color.White, 0.92f),
    )

/** Pixels land in a loose diagonal sweep and leave in no order at all. */
private fun logoPixelLandsAt(
    col: Int,
    row: Int,
): Float = LOGO_IN * ((col + row) / (LOGO_COLS + LOGO_ROWS - 2f) * 0.75f + pixelJitter(row * LOGO_COLS + col) * 0.25f)

/** The screen clears from the middle outwards. */
private fun screenBlockLeavesAt(
    col: Int,
    row: Int,
    cols: Int,
    rows: Int,
): Float {
    val midCol = (cols - 1) / 2f
    val midRow = (rows - 1) / 2f
    val out = hypot(col - midCol, row - midRow) / hypot(midCol, midRow).coerceAtLeast(1f)
    return SCREEN_LEAVES + (1f - SCREEN_LEAVES) * (out * 0.75f + pixelJitter(row * cols + col) * 0.2f)
}

private fun lettersTyped(
    t: Float,
    letters: Int,
): Int = if (t < TYPE_FROM) 0 else (1 + (t - TYPE_FROM) / TYPE_STEP).toInt().coerceAtMost(letters)

private fun DrawScope.drawScreen(
    t: Float,
    color: Color,
    block: Float,
    cols: Int,
    leaves: FloatArray,
) {
    if (t < SCREEN_LEAVES) {
        drawRect(color)
        return
    }
    for (i in leaves.indices) {
        if (t < leaves[i]) drawRect(color, Offset(i % cols * block, i / cols * block), Size(block, block))
    }
}

private fun DrawScope.drawLogo(
    t: Float,
    colors: List<Color>,
    cell: Int,
    left: Int,
    top: Int,
) {
    val pixel = Size(cell.toFloat(), cell.toFloat())
    for (row in 0 until LOGO_ROWS) {
        for (col in 0 until LOGO_COLS) {
            val key = LOGO_KEYS.indexOf(LOGO[row][col])
            if (key < 0 || t < logoPixelLandsAt(col, row)) continue
            if (t > LOGO_LEAVES + pixelJitter(row * 31 + col * 17) * (SCREEN_LEAVES - LOGO_LEAVES)) continue
            drawRect(colors[key], Offset(left + col * cell * 1f, top + row * cell * 1f), pixel)
        }
    }
}

// Where each sparkle flashes, in logo pixels, and when.
private val SPARKLE_COLS = intArrayOf(24, -3, 26, 1, 24, 12)
private val SPARKLE_ROWS = intArrayOf(-2, 4, 12, 20, -2, -4)
private val SPARKLE_AT = floatArrayOf(0.34f, 0.40f, 0.46f, 0.52f, 0.58f, 0.63f)
private const val SPARKLE_LASTS = 0.10f

private fun DrawScope.drawSparkles(
    t: Float,
    big: Color,
    small: Color,
    cell: Int,
    left: Int,
    top: Int,
) {
    for (i in SPARKLE_AT.indices) {
        val age = (t - SPARKLE_AT[i]) / SPARKLE_LASTS
        if (age !in 0f..1f) continue
        val arm = if (age in 0.25f..0.7f) 2 else 1
        drawPixelSparkle(
            color = if (i % 2 == 0) big else small,
            unit = cell.toFloat(),
            x = left + SPARKLE_COLS[i] * cell * 1f,
            y = top + SPARKLE_ROWS[i] * cell * 1f,
            arm = arm,
        )
    }
}

/** A four-point star with its middle pixel's top left corner at [x], [y]. */
internal fun DrawScope.drawPixelSparkle(
    color: Color,
    unit: Float,
    x: Float,
    y: Float,
    arm: Int,
) {
    val length = (arm * 2 + 1) * unit
    drawRect(color, Offset(x - arm * unit, y), Size(length, unit))
    drawRect(color, Offset(x, y - arm * unit), Size(unit, length))
    drawRect(Color.White, Offset(x, y), Size(unit, unit))
}
