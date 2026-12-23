@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.aedev.flow.ui.components.musicplayer.mini

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.graphics.shapes.RoundedPolygon
import io.github.aedev.flow.data.local.CoverShape
import io.github.aedev.flow.ui.components.shared.fittedToCircle
import io.github.aedev.flow.ui.pixel.pixelated
import androidx.compose.material3.MaterialShapes as RoundShapes

/** The library shape behind each [CoverShape]: Material's own, so that every choice stays distinct once pixelated. */
internal fun CoverShape.materialShape(): RoundedPolygon =
    when (this) {
        CoverShape.CIRCLE -> RoundShapes.Circle
        CoverShape.SQUARE -> RoundShapes.Square
        CoverShape.SLANTED -> RoundShapes.Slanted
        CoverShape.ARCH -> RoundShapes.Arch
        CoverShape.FAN -> RoundShapes.Fan
        CoverShape.ARROW -> RoundShapes.Arrow
        CoverShape.SEMI_CIRCLE -> RoundShapes.SemiCircle
        CoverShape.OVAL -> RoundShapes.Oval
        CoverShape.PILL -> RoundShapes.Pill
        CoverShape.TRIANGLE -> RoundShapes.Triangle
        CoverShape.DIAMOND -> RoundShapes.Diamond
        CoverShape.CLAM_SHELL -> RoundShapes.ClamShell
        CoverShape.PENTAGON -> RoundShapes.Pentagon
        CoverShape.GEM -> RoundShapes.Gem
        CoverShape.SUNNY -> RoundShapes.Sunny
        CoverShape.VERY_SUNNY -> RoundShapes.VerySunny
        CoverShape.COOKIE_4 -> RoundShapes.Cookie4Sided
        CoverShape.COOKIE_6 -> RoundShapes.Cookie6Sided
        CoverShape.COOKIE_7 -> RoundShapes.Cookie7Sided
        CoverShape.COOKIE_9 -> RoundShapes.Cookie9Sided
        CoverShape.COOKIE_12 -> RoundShapes.Cookie12Sided
        CoverShape.GHOSTISH -> RoundShapes.Ghostish
        CoverShape.CLOVER_4 -> RoundShapes.Clover4Leaf
        CoverShape.CLOVER_8 -> RoundShapes.Clover8Leaf
        CoverShape.BURST -> RoundShapes.Burst
        CoverShape.SOFT_BURST -> RoundShapes.SoftBurst
        CoverShape.BOOM -> RoundShapes.Boom
        CoverShape.SOFT_BOOM -> RoundShapes.SoftBoom
        CoverShape.FLOWER -> RoundShapes.Flower
        CoverShape.PUFFY -> RoundShapes.Puffy
        CoverShape.PUFFY_DIAMOND -> RoundShapes.PuffyDiamond
        CoverShape.PIXEL_CIRCLE -> RoundShapes.PixelCircle
        CoverShape.PIXEL_TRIANGLE -> RoundShapes.PixelTriangle
        CoverShape.BUN -> RoundShapes.Bun
        CoverShape.HEART -> RoundShapes.Heart
    }

private val fitted = HashMap<CoverShape, RoundedPolygon>()

/** The shape fitted to a circle so it can turn and morph inside the cover's slot; made once per shape. */
internal fun CoverShape.coverPolygon(): RoundedPolygon = fitted.getOrPut(this) { materialShape().pixelated().fittedToCircle() }
