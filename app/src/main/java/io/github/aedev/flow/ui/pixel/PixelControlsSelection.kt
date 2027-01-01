@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.aedev.flow.ui.pixel

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.BadgeDefaults
import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ChipShapes
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingToolbarColors
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButtonColors
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SelectableChipElevation
import androidx.compose.material3.SingleChoiceSegmentedButtonRowScope
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.floor
import kotlin.math.roundToInt
import androidx.compose.material3.FilterChip as MaterialFilterChip
import androidx.compose.material3.HorizontalFloatingToolbar as MaterialHorizontalFloatingToolbar
import androidx.compose.material3.SegmentedButton as MaterialSegmentedButton
import androidx.compose.material3.Slider as MaterialSlider

private val StateLayerSize = 40.dp

/** The square press, focus and hover feedback behind a small control, larger than the control itself. */
@Composable
private fun StateLayer(source: InteractionSource) {
    Spacer(Modifier.requiredSize(StateLayerSize).clip(CircleShape).indication(source, ripple()))
}

private val SwitchWidth = 52.dp
private val SwitchHeight = 32.dp
private val SwitchKnob = 24.dp
private val SwitchKnobInset = 4.dp
private val SwitchOutline = 2.dp
private const val SWITCH_MS = 90
private const val SHINE = 0.6f

/** Drop-in for Material's Switch: a framed track and a square knob that hops across one pixel at a time. */
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    thumbContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    colors: SwitchColors = SwitchDefaults.colors(),
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val travel = animateFloatAsState(if (checked) 1f else 0f, tween(SWITCH_MS, easing = LinearEasing), label = "switchKnob")
    val toggle =
        if (onCheckedChange != null) {
            Modifier.minimumInteractiveComponentSize().toggleable(
                value = checked,
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
        } else {
            Modifier
        }
    val knob = colors.knob(enabled, checked)
    Box(
        modifier
            .then(toggle)
            .wrapContentSize(Alignment.Center)
            .requiredSize(SwitchWidth, SwitchHeight)
            .background(colors.track(enabled, checked), CircleShape)
            .border(SwitchOutline, colors.frame(enabled, checked, MaterialTheme.colorScheme.onSurface), CircleShape),
    ) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset {
                    val pixel = PixelUnit.toPx()
                    val way = (SwitchWidth - SwitchKnob - SwitchKnobInset * 2).toPx() * travel.value
                    val hop = if (travel.value < 1f) floor(way / pixel) * pixel else way
                    IntOffset((SwitchKnobInset.toPx() + hop).roundToInt(), 0)
                }.size(SwitchKnob),
            contentAlignment = Alignment.Center,
        ) {
            if (onCheckedChange != null) StateLayer(source)
            Box(Modifier.fillMaxSize().drawBehind { drawKnob(knob) }, contentAlignment = Alignment.Center) {
                if (thumbContent != null) {
                    CompositionLocalProvider(LocalContentColor provides colors.icon(enabled, checked), content = thumbContent)
                }
            }
        }
    }
}

/** A black-framed square with a small shine in its top left corner. */
private fun DrawScope.drawKnob(color: Color) {
    val frame = 2.dp.toPx()
    drawRect(Color.Black, alpha = color.alpha)
    drawRect(color, Offset(frame, frame), Size(size.width - frame * 2, size.height - frame * 2))
    drawRect(Color.White, Offset(frame, frame), Size(6.dp.toPx(), 2.dp.toPx()), alpha = SHINE * color.alpha)
    drawRect(Color.White, Offset(frame, frame * 2), Size(2.dp.toPx(), 2.dp.toPx()), alpha = SHINE * color.alpha)
}

private fun SwitchColors.knob(
    enabled: Boolean,
    checked: Boolean,
) = when {
    enabled -> if (checked) checkedThumbColor else uncheckedThumbColor
    else -> if (checked) disabledCheckedThumbColor else disabledUncheckedThumbColor
}

private fun SwitchColors.track(
    enabled: Boolean,
    checked: Boolean,
) = when {
    enabled -> if (checked) checkedTrackColor else uncheckedTrackColor
    else -> if (checked) disabledCheckedTrackColor else disabledUncheckedTrackColor
}

/** Material leaves a switch that is on unframed; here it gets the [text] colour unless the caller set one. */
private fun SwitchColors.frame(
    enabled: Boolean,
    checked: Boolean,
    text: Color,
) = when {
    enabled -> if (checked) checkedBorderColor.takeIf { it.alpha > 0f } ?: text else uncheckedBorderColor
    else -> if (checked) disabledCheckedBorderColor else disabledUncheckedBorderColor
}

private fun SwitchColors.icon(
    enabled: Boolean,
    checked: Boolean,
) = when {
    enabled -> if (checked) checkedIconColor else uncheckedIconColor
    else -> if (checked) disabledCheckedIconColor else disabledUncheckedIconColor
}

private val SelectorSize = 20.dp
private val SelectorPadding = 2.dp

/** Checkbox and radio button are drawn on a grid of this many cells a side, so 2 dp each. */
private const val CELLS = 10

/** Fills the cells from [left], [top] up to but not including [right], [bottom], edges on whole pixels. */
private fun DrawScope.cells(
    color: Color,
    left: Int,
    top: Int,
    right: Int,
    bottom: Int,
) {
    val x = (size.width * left / CELLS).roundToInt()
    val y = (size.height * top / CELLS).roundToInt()
    val endX = (size.width * right / CELLS).roundToInt()
    val endY = (size.height * bottom / CELLS).roundToInt()
    drawRect(color, Offset(x.toFloat(), y.toFloat()), Size((endX - x).toFloat(), (endY - y).toFloat()))
}

/** The tick's cells, as column and row in turn: the same mark as 128bitPlay's PixelCheck. */
private val Tick = intArrayOf(2, 5, 3, 6, 4, 6, 4, 5, 5, 4, 6, 3, 7, 2)

/** Drop-in for Material's Checkbox: a square box with a stair-stepped tick. */
@Composable
fun Checkbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: CheckboxColors = CheckboxDefaults.colors(),
    interactionSource: MutableInteractionSource? = null,
) = TriStateCheckbox(
    state = ToggleableState(checked),
    onClick = onCheckedChange?.let { change -> { change(!checked) } },
    modifier = modifier,
    enabled = enabled,
    colors = colors,
    interactionSource = interactionSource,
)

@Composable
fun TriStateCheckbox(
    state: ToggleableState,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: CheckboxColors = CheckboxDefaults.colors(),
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val toggle =
        if (onClick != null) {
            Modifier.minimumInteractiveComponentSize().triStateToggleable(
                state = state,
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Checkbox,
                onClick = onClick,
            )
        } else {
            Modifier
        }
    val box = colors.box(enabled, state)
    val outline = colors.outline(enabled, state)
    val mark = if (enabled) colors.checkedCheckmarkColor else colors.disabledCheckmarkColor
    Selector(modifier.then(toggle), source, interactive = onClick != null) {
        cells(box, 1, 1, CELLS - 1, CELLS - 1)
        cells(outline, 0, 0, CELLS, 1)
        cells(outline, 0, CELLS - 1, CELLS, CELLS)
        cells(outline, 0, 1, 1, CELLS - 1)
        cells(outline, CELLS - 1, 1, CELLS, CELLS - 1)
        when (state) {
            ToggleableState.On -> {
                for (i in Tick.indices step 2) cells(mark, Tick[i], Tick[i + 1], Tick[i] + 1, Tick[i + 1] + 1)
            }

            ToggleableState.Indeterminate -> {
                cells(mark, 2, 4, CELLS - 2, CELLS - 4)
            }

            ToggleableState.Off -> {}
        }
    }
}

private fun CheckboxColors.box(
    enabled: Boolean,
    state: ToggleableState,
) = when (state) {
    ToggleableState.Off -> if (enabled) uncheckedBoxColor else disabledUncheckedBoxColor
    ToggleableState.On -> if (enabled) checkedBoxColor else disabledCheckedBoxColor
    ToggleableState.Indeterminate -> if (enabled) checkedBoxColor else disabledIndeterminateBoxColor
}

private fun CheckboxColors.outline(
    enabled: Boolean,
    state: ToggleableState,
) = when (state) {
    ToggleableState.Off -> if (enabled) uncheckedBorderColor else disabledUncheckedBorderColor
    ToggleableState.On -> if (enabled) checkedBorderColor else disabledBorderColor
    ToggleableState.Indeterminate -> if (enabled) checkedBorderColor else disabledIndeterminateBorderColor
}

/** Drop-in for Material's RadioButton: stepped corners tell it from a checkbox, and its dot is square. */
@Composable
fun RadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: RadioButtonColors = RadioButtonDefaults.colors(),
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val select =
        if (onClick != null) {
            Modifier.minimumInteractiveComponentSize().selectable(
                selected = selected,
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            )
        } else {
            Modifier
        }
    val color =
        when {
            enabled -> if (selected) colors.selectedColor else colors.unselectedColor
            else -> if (selected) colors.disabledSelectedColor else colors.disabledUnselectedColor
        }
    Selector(modifier.then(select), source, interactive = onClick != null) {
        cells(color, 2, 0, CELLS - 2, 1)
        cells(color, 2, CELLS - 1, CELLS - 2, CELLS)
        cells(color, 0, 2, 1, CELLS - 2)
        cells(color, CELLS - 1, 2, CELLS, CELLS - 2)
        cells(color, 1, 1, 2, 2)
        cells(color, CELLS - 2, 1, CELLS - 1, 2)
        cells(color, 1, CELLS - 2, 2, CELLS - 1)
        cells(color, CELLS - 2, CELLS - 2, CELLS - 1, CELLS - 1)
        if (selected) cells(color, 3, 3, CELLS - 3, CELLS - 3)
    }
}

@Composable
private fun Selector(
    modifier: Modifier,
    source: InteractionSource,
    interactive: Boolean,
    onDraw: DrawScope.() -> Unit,
) {
    Box(
        modifier.padding(SelectorPadding).wrapContentSize(Alignment.Center).requiredSize(SelectorSize),
        contentAlignment = Alignment.Center,
    ) {
        if (interactive) StateLayer(source)
        Spacer(Modifier.fillMaxSize().drawBehind(onDraw))
    }
}

/** Drop-in for Material's Slider: a flat bar and a square knob with a button's face. */
@Composable
fun Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = SliderDefaults.colors(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val state = remember(steps, valueRange) { SliderState(value, steps, valueRange) }
    state.value = value
    Slider(
        state = state,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        colors = colors,
        interactionSource = interactionSource,
    )
}

@Composable
fun Slider(
    state: SliderState,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = SliderDefaults.colors(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    thumb: @Composable (SliderState) -> Unit = { SliderKnob(interactionSource, colors, enabled) },
    track: @Composable (SliderState) -> Unit = { SliderBar(it, colors, enabled) },
) = MaterialSlider(
    state = state,
    onValueChange = onValueChange,
    modifier = modifier,
    enabled = enabled,
    onValueChangeFinished = onValueChangeFinished,
    colors = colors,
    interactionSource = interactionSource,
    thumb = thumb,
    track = track,
)

private val KnobWidth = 15.dp
private val KnobHeight = 24.dp

/** Material's thumb height and track height, so a slider takes the room it always did. */
private val KnobSlot = 44.dp
private val BarSlot = 16.dp
private val BarHeight = 9.dp

@Composable
private fun SliderKnob(
    interactionSource: InteractionSource,
    colors: SliderColors,
    enabled: Boolean,
) {
    val color = if (enabled) colors.thumbColor else colors.disabledThumbColor
    Box(Modifier.size(KnobWidth, KnobSlot), contentAlignment = Alignment.Center) {
        StateLayer(interactionSource)
        Spacer(
            Modifier.size(KnobWidth, KnobHeight).background(color, CircleShape).drawBehind {
                if (enabled) drawFace(strength = color.alpha, pushedIn = false)
            },
        )
    }
}

@Composable
private fun SliderBar(
    state: SliderState,
    colors: SliderColors,
    enabled: Boolean,
) {
    val active = if (enabled) colors.activeTrackColor else colors.disabledActiveTrackColor
    val inactive = if (enabled) colors.inactiveTrackColor else colors.disabledInactiveTrackColor
    val activeTick = if (enabled) colors.activeTickColor else colors.disabledActiveTickColor
    val inactiveTick = if (enabled) colors.inactiveTickColor else colors.disabledInactiveTickColor
    Box(Modifier.fillMaxWidth().height(BarSlot), contentAlignment = Alignment.Center) {
        Spacer(
            Modifier.fillMaxWidth().height(BarHeight).clip(CircleShape).drawBehind {
                val range = state.trackRange
                val span = range.endInclusive - range.start
                val fraction = if (span > 0f) ((state.value - range.start) / span).coerceIn(0f, 1f) else 0f
                val rtl = layoutDirection == LayoutDirection.Rtl
                val filled = size.width * fraction
                drawRect(inactive)
                drawRect(active, Offset(if (rtl) size.width - filled else 0f, 0f), Size(filled, size.height))
                val tick = PixelUnit.toPx()
                for (i in 1..state.steps) {
                    val at = i / (state.steps + 1f)
                    val x = size.width * (if (rtl) 1f - at else at) - tick / 2f
                    drawRect(if (at <= fraction) activeTick else inactiveTick, Offset(x, (size.height - tick) / 2f), Size(tick, tick))
                }
            },
        )
    }
}

private val BadgeSize = 6.dp
private val BadgeLargeSize = 16.dp
private val BadgeLargePadding = 4.dp

/** Drop-in for Material's Badge. Its shape is a token, not a parameter, so the container is drawn here. */
@Composable
fun Badge(
    modifier: Modifier = Modifier,
    containerColor: Color = BadgeDefaults.containerColor,
    contentColor: Color = contentColorFor(containerColor),
    content: @Composable (RowScope.() -> Unit)? = null,
) {
    val size = if (content != null) BadgeLargeSize else BadgeSize
    Row(
        modifier =
            modifier
                .defaultMinSize(minWidth = size, minHeight = size)
                .background(containerColor, CircleShape)
                .padding(horizontal = if (content != null) BadgeLargePadding else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (content != null) {
            CompositionLocalProvider(
                LocalContentColor provides contentColor,
                LocalTextStyle provides LocalTextStyle.current.merge(MaterialTheme.typography.labelSmall),
            ) { content() }
        }
    }
}

@Composable
fun FilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    shape: Shape = FilterChipDefaults.shape,
    colors: SelectableChipColors = FilterChipDefaults.filterChipColors(),
    elevation: SelectableChipElevation? = FilterChipDefaults.filterChipElevation(),
    border: BorderStroke? = FilterChipDefaults.filterChipBorder(enabled, selected),
    horizontalArrangement: Arrangement.Horizontal = FilterChipDefaults.horizontalArrangement(),
    contentPadding: PaddingValues = FilterChipDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
) = MaterialFilterChip(
    selected = selected,
    onClick = onClick,
    label = label,
    modifier = modifier,
    enabled = enabled,
    leadingIcon = leadingIcon,
    trailingIcon = trailingIcon,
    shape = shape.pixel(),
    colors = colors,
    elevation = elevation,
    border = border,
    horizontalArrangement = horizontalArrangement,
    contentPadding = contentPadding,
    interactionSource = interactionSource,
)

@Composable
fun FilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    shapes: ChipShapes,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    colors: SelectableChipColors = FilterChipDefaults.tonalFilterChipColors(),
    elevation: SelectableChipElevation? = FilterChipDefaults.filterChipElevation(),
    border: BorderStroke? = FilterChipDefaults.filterChipBorder(enabled, selected),
    horizontalArrangement: Arrangement.Horizontal =
        FilterChipDefaults.horizontalArrangement(leadingIcon != null, trailingIcon != null),
    contentPadding: PaddingValues = FilterChipDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
) = MaterialFilterChip(
    selected = selected,
    onClick = onClick,
    label = label,
    shapes = ChipShapes(shapes.shape.pixelState(), shapes.selectedShape.pixelState(), shapes.pressedShape.pixelState()),
    modifier = modifier,
    enabled = enabled,
    leadingIcon = leadingIcon,
    trailingIcon = trailingIcon,
    colors = colors,
    elevation = elevation,
    border = border,
    horizontalArrangement = horizontalArrangement,
    contentPadding = contentPadding,
    interactionSource = interactionSource,
)

@Composable
fun HorizontalFloatingToolbar(
    expanded: Boolean,
    modifier: Modifier = Modifier,
    colors: FloatingToolbarColors = FloatingToolbarDefaults.standardFloatingToolbarColors(),
    contentPadding: PaddingValues = FloatingToolbarDefaults.ContentPadding,
    scrollBehavior: FloatingToolbarScrollBehavior? = null,
    shape: Shape = CircleShape,
    leadingContent: @Composable (RowScope.() -> Unit)? = null,
    trailingContent: @Composable (RowScope.() -> Unit)? = null,
    expandedShadowElevation: Dp = FloatingToolbarDefaults.ContainerExpandedElevation,
    collapsedShadowElevation: Dp = FloatingToolbarDefaults.ContainerCollapsedElevation,
    content: @Composable RowScope.() -> Unit,
) = MaterialHorizontalFloatingToolbar(
    expanded = expanded,
    modifier = modifier,
    colors = colors,
    contentPadding = contentPadding,
    scrollBehavior = scrollBehavior,
    shape = shape.pixel(),
    leadingContent = leadingContent,
    trailingContent = trailingContent,
    expandedShadowElevation = expandedShadowElevation,
    collapsedShadowElevation = collapsedShadowElevation,
    content = content,
)

/** Material's segment with the notched corners of the other buttons. */
@Composable
fun SingleChoiceSegmentedButtonRowScope.SegmentedButton(
    selected: Boolean,
    onClick: () -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: @Composable () -> Unit = {},
    label: @Composable () -> Unit,
) = MaterialSegmentedButton(
    selected = selected,
    onClick = onClick,
    shape = shape.pixel(),
    modifier = modifier,
    enabled = enabled,
    icon = icon,
    label = label,
)
