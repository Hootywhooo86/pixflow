package io.github.aedev.flow.ui.pixel

import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationItemColors
import androidx.compose.material3.NavigationItemIconPosition
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.WideNavigationRailItemDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/*
 * Material hard-codes a pill for a navigation item's indicator and ripple and takes no shape. These are
 * drop-ins with the same names, parameters, sizes and semantics that draw a notched square instead.
 */

private val MinItemSize = 48.dp
private val TopIndicator = DpSize(56.dp, 32.dp)
private val TopLabelGap = 4.dp
private val StartIndicatorPadding = 16.dp
private val BarStartIndicatorHeight = 40.dp
private val BarStartLabelGap = 4.dp
private val RailStartIndicatorHeight = 56.dp
private val RailStartLabelGap = 8.dp
private val RailItemStartPadding = 20.dp

/** Drop-in for `androidx.compose.material3.ShortNavigationBarItem`. */
@Composable
internal fun ShortNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: @Composable (() -> Unit)?,
    modifier: Modifier = Modifier,
    iconPosition: NavigationItemIconPosition = NavigationItemIconPosition.Top,
) {
    PixelNavItem(
        selected = selected,
        onClick = onClick,
        icon = icon,
        label = label,
        labelBeside = iconPosition == NavigationItemIconPosition.Start,
        colors = ShortNavigationBarItemDefaults.colors(),
        besideHeight = BarStartIndicatorHeight,
        besideGap = BarStartLabelGap,
        besideStyle = MaterialTheme.typography.labelMedium,
        modifier = modifier,
    )
}

/** Drop-in for `androidx.compose.material3.WideNavigationRailItem`. */
@Composable
internal fun WideNavigationRailItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: @Composable (() -> Unit)?,
    railExpanded: Boolean,
    modifier: Modifier = Modifier,
) {
    PixelNavItem(
        selected = selected,
        onClick = onClick,
        icon = icon,
        label = label,
        labelBeside = railExpanded,
        colors = WideNavigationRailItemDefaults.colors(),
        besideHeight = RailStartIndicatorHeight,
        besideGap = RailStartLabelGap,
        besideStyle = MaterialTheme.typography.labelLarge,
        // The rail lays items out from its start edge: collapsed they span it, expanded they are inset.
        modifier = if (railExpanded) modifier.padding(start = RailItemStartPadding) else modifier.fillMaxWidth(),
    )
}

@Composable
private fun PixelNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: @Composable (() -> Unit)?,
    labelBeside: Boolean,
    colors: NavigationItemColors,
    besideHeight: Dp,
    besideGap: Dp,
    besideStyle: TextStyle,
    modifier: Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val iconColor = if (selected) colors.selectedIconColor else colors.unselectedIconColor
    // The whole item takes the press; only the square shows it, and the focus ring for a remote.
    val square =
        Modifier
            .clip(CircleShape)
            .background(if (selected) colors.selectedIndicatorColor else Color.Transparent)
            .indication(interactionSource, ripple(focusRingShape = CircleShape))
    Box(
        modifier =
            modifier
                .selectable(
                    selected = selected,
                    onClick = onClick,
                    role = Role.Tab,
                    interactionSource = interactionSource,
                    indication = null,
                ).defaultMinSize(minWidth = MinItemSize, minHeight = MinItemSize),
        contentAlignment = Alignment.Center,
    ) {
        if (labelBeside && label != null) {
            Row(
                modifier = square.height(besideHeight).padding(horizontal = StartIndicatorPadding),
                horizontalArrangement = Arrangement.spacedBy(besideGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompositionLocalProvider(LocalContentColor provides iconColor, content = icon)
                NavLabel(if (selected) colors.selectedTextColorStartIconPosition else colors.unselectedTextColor, besideStyle, label)
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(TopLabelGap)) {
                Box(modifier = square.size(TopIndicator), contentAlignment = Alignment.Center) {
                    CompositionLocalProvider(LocalContentColor provides iconColor, content = icon)
                }
                if (label != null) {
                    NavLabel(
                        color = if (selected) colors.selectedTextColorTopIconPosition else colors.unselectedTextColor,
                        style = MaterialTheme.typography.labelMedium,
                        label = label,
                    )
                }
            }
        }
    }
}

@Composable
private fun NavLabel(
    color: Color,
    style: TextStyle,
    label: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides color) { ProvideTextStyle(style, label) }
}

/** A hard line one [PixelUnit] thick along the top edge, over the content. [inset] keeps it out of a notched box's corners. */
internal fun Modifier.pixelTopLine(
    color: Color,
    inset: Dp = 0.dp,
): Modifier =
    drawWithContent {
        drawContent()
        drawRect(color, Offset(inset.toPx(), 0f), Size(size.width - 2 * inset.toPx(), PixelUnit.toPx()))
    }

/** The same line down the end edge, where a rail meets the page. */
internal fun Modifier.pixelEndLine(color: Color): Modifier =
    drawWithContent {
        drawContent()
        val width = PixelUnit.toPx()
        drawRect(color, Offset(if (layoutDirection == LayoutDirection.Rtl) 0f else size.width - width, 0f), Size(width, size.height))
    }
