@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.aedev.flow.ui.pixel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButtonShapes
import androidx.compose.material3.IconToggleButtonColors
import androidx.compose.material3.IconToggleButtonShapes
import androidx.compose.material3.OutlinedToggleButtonDefaults
import androidx.compose.material3.SplitButtonShapes
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonElevation
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.material3.Button as MaterialButton
import androidx.compose.material3.FilledIconButton as MaterialFilledIconButton
import androidx.compose.material3.FilledIconToggleButton as MaterialFilledIconToggleButton
import androidx.compose.material3.FilledTonalButton as MaterialFilledTonalButton
import androidx.compose.material3.FilledTonalIconButton as MaterialFilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton as MaterialFilledTonalIconToggleButton
import androidx.compose.material3.FilledTonalToggleButton as MaterialFilledTonalToggleButton
import androidx.compose.material3.IconButton as MaterialIconButton
import androidx.compose.material3.IconToggleButton as MaterialIconToggleButton
import androidx.compose.material3.OutlinedButton as MaterialOutlinedButton
import androidx.compose.material3.OutlinedIconButton as MaterialOutlinedIconButton
import androidx.compose.material3.OutlinedToggleButton as MaterialOutlinedToggleButton
import androidx.compose.material3.TextButton as MaterialTextButton
import androidx.compose.material3.ToggleButton as MaterialToggleButton

private fun ButtonShapes.pixel() = ButtonShapes(shape.pixelState(), pressedShape.pixelState())

private fun IconButtonShapes.pixel() = IconButtonShapes(shape.pixelState(), pressedShape.pixelState())

private fun IconToggleButtonShapes.pixel() =
    IconToggleButtonShapes(shape.pixelState(), pressedShape.pixelState(), checkedShape.pixelState())

private fun ToggleButtonShapes.pixel() = ToggleButtonShapes(shape.pixelState(), pressedShape.pixelState(), checkedShape.pixelState())

/** The halves of a split button, whose defaults live in an object no import swap can reach. */
fun SplitButtonShapes.pixel() = SplitButtonShapes(shape.pixelState(), pressedShape?.pixelState(), checkedShape?.pixelState())

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    WithButtonFace(modifier, colors.containerColor, enabled, interactionSource) { face, source, unwrapped ->
        MaterialButton(
            onClick = onClick,
            shape = shape.pixel(),
            modifier = face,
            enabled = enabled,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = source,
        ) { unwrapped { content() } }
    }
}

@Composable
fun Button(
    onClick: () -> Unit,
    shapes: ButtonShapes,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.contentPaddingFor(ButtonDefaults.MinHeight),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    WithButtonFace(modifier, colors.containerColor, enabled, interactionSource) { face, source, unwrapped ->
        MaterialButton(
            onClick = onClick,
            shapes = shapes.pixel(),
            modifier = face,
            enabled = enabled,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = source,
        ) { unwrapped { content() } }
    }
}

@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(),
    elevation: ButtonElevation? = ButtonDefaults.filledTonalButtonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    WithButtonFace(modifier, colors.containerColor, enabled, interactionSource) { face, source, unwrapped ->
        MaterialFilledTonalButton(
            onClick = onClick,
            shape = shape.pixel(),
            modifier = face,
            enabled = enabled,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = source,
        ) { unwrapped { content() } }
    }
}

@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    shapes: ButtonShapes,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(),
    elevation: ButtonElevation? = ButtonDefaults.filledTonalButtonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.contentPaddingFor(ButtonDefaults.MinHeight),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    WithButtonFace(modifier, colors.containerColor, enabled, interactionSource) { face, source, unwrapped ->
        MaterialFilledTonalButton(
            onClick = onClick,
            shapes = shapes.pixel(),
            modifier = face,
            enabled = enabled,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = source,
        ) { unwrapped { content() } }
    }
}

@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) = MaterialOutlinedButton(
    onClick = onClick,
    shape = shape.pixel(),
    modifier = modifier,
    enabled = enabled,
    colors = colors,
    elevation = elevation,
    border = border,
    contentPadding = contentPadding,
    interactionSource = interactionSource,
    content = content,
)

@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    shapes: ButtonShapes,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
    contentPadding: PaddingValues = ButtonDefaults.contentPaddingFor(ButtonDefaults.MinHeight),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) = MaterialOutlinedButton(
    onClick = onClick,
    shapes = shapes.pixel(),
    modifier = modifier,
    enabled = enabled,
    colors = colors,
    elevation = elevation,
    border = border,
    contentPadding = contentPadding,
    interactionSource = interactionSource,
    content = content,
)

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) = MaterialTextButton(
    onClick = onClick,
    shape = shape.pixel(),
    modifier = modifier,
    enabled = enabled,
    colors = colors,
    elevation = elevation,
    border = border,
    contentPadding = contentPadding,
    interactionSource = interactionSource,
    content = content,
)

@Composable
fun TextButton(
    onClick: () -> Unit,
    shapes: ButtonShapes,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.contentPaddingFor(ButtonDefaults.MinHeight),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) = MaterialTextButton(
    onClick = onClick,
    shapes = shapes.pixel(),
    modifier = modifier,
    enabled = enabled,
    colors = colors,
    elevation = elevation,
    border = border,
    contentPadding = contentPadding,
    interactionSource = interactionSource,
    content = content,
)

@Composable
fun IconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    shape: Shape = CircleShape,
    content: @Composable () -> Unit,
) = MaterialIconButton(
    onClick = onClick,
    shape = shape.pixel(),
    modifier = modifier,
    enabled = enabled,
    colors = colors,
    interactionSource = interactionSource,
    content = content,
)

@Composable
fun IconButton(
    onClick: () -> Unit,
    shapes: IconButtonShapes,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) = MaterialIconButton(
    onClick = onClick,
    shapes = shapes.pixel(),
    modifier = modifier,
    enabled = enabled,
    colors = colors,
    interactionSource = interactionSource,
    content = content,
)

@Composable
fun FilledIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    colors: IconButtonColors = IconButtonDefaults.filledIconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    WithButtonFace(modifier, colors.containerColor, enabled, interactionSource) { face, source, unwrapped ->
        MaterialFilledIconButton(
            onClick = onClick,
            shape = shape.pixel(),
            modifier = face,
            enabled = enabled,
            colors = colors,
            interactionSource = source,
        ) { unwrapped(content) }
    }
}

@Composable
fun FilledIconButton(
    onClick: () -> Unit,
    shapes: IconButtonShapes,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.filledIconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    WithButtonFace(modifier, colors.containerColor, enabled, interactionSource) { face, source, unwrapped ->
        MaterialFilledIconButton(
            onClick = onClick,
            shapes = shapes.pixel(),
            modifier = face,
            enabled = enabled,
            colors = colors,
            interactionSource = source,
        ) { unwrapped(content) }
    }
}

@Composable
fun FilledTonalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    colors: IconButtonColors = IconButtonDefaults.filledTonalIconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    WithButtonFace(modifier, colors.containerColor, enabled, interactionSource) { face, source, unwrapped ->
        MaterialFilledTonalIconButton(
            onClick = onClick,
            shape = shape.pixel(),
            modifier = face,
            enabled = enabled,
            colors = colors,
            interactionSource = source,
        ) { unwrapped(content) }
    }
}

@Composable
fun FilledTonalIconButton(
    onClick: () -> Unit,
    shapes: IconButtonShapes,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.filledTonalIconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    WithButtonFace(modifier, colors.containerColor, enabled, interactionSource) { face, source, unwrapped ->
        MaterialFilledTonalIconButton(
            onClick = onClick,
            shapes = shapes.pixel(),
            modifier = face,
            enabled = enabled,
            colors = colors,
            interactionSource = source,
        ) { unwrapped(content) }
    }
}

@Composable
fun OutlinedIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    colors: IconButtonColors = IconButtonDefaults.outlinedIconButtonColors(),
    border: BorderStroke? = IconButtonDefaults.outlinedIconButtonBorder(enabled),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) = MaterialOutlinedIconButton(
    onClick = onClick,
    shape = shape.pixel(),
    modifier = modifier,
    enabled = enabled,
    colors = colors,
    border = border,
    interactionSource = interactionSource,
    content = content,
)

@Composable
fun OutlinedIconButton(
    onClick: () -> Unit,
    shapes: IconButtonShapes,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.outlinedIconButtonColors(),
    border: BorderStroke? = IconButtonDefaults.outlinedIconButtonBorder(enabled),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) = MaterialOutlinedIconButton(
    onClick = onClick,
    shapes = shapes.pixel(),
    modifier = modifier,
    enabled = enabled,
    colors = colors,
    border = border,
    interactionSource = interactionSource,
    content = content,
)

@Composable
fun IconToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconToggleButtonColors = IconButtonDefaults.iconToggleButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    shape: Shape = CircleShape,
    content: @Composable () -> Unit,
) = MaterialIconToggleButton(
    checked = checked,
    onCheckedChange = onCheckedChange,
    shape = shape.pixel(),
    modifier = modifier,
    enabled = enabled,
    colors = colors,
    interactionSource = interactionSource,
    content = content,
)

@Composable
fun IconToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    shapes: IconToggleButtonShapes,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconToggleButtonColors = IconButtonDefaults.iconToggleButtonVibrantColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) = MaterialIconToggleButton(
    checked = checked,
    onCheckedChange = onCheckedChange,
    shapes = shapes.pixel(),
    modifier = modifier,
    enabled = enabled,
    colors = colors,
    interactionSource = interactionSource,
    content = content,
)

@Composable
fun FilledIconToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    colors: IconToggleButtonColors = IconButtonDefaults.filledIconToggleButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    val container = if (checked) colors.checkedContainerColor else colors.containerColor
    WithButtonFace(modifier, container, enabled, interactionSource) { face, source, unwrapped ->
        MaterialFilledIconToggleButton(
            checked = checked,
            onCheckedChange = onCheckedChange,
            shape = shape.pixel(),
            modifier = face,
            enabled = enabled,
            colors = colors,
            interactionSource = source,
        ) { unwrapped(content) }
    }
}

@Composable
fun FilledIconToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    shapes: IconToggleButtonShapes,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconToggleButtonColors = IconButtonDefaults.filledIconToggleButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    val container = if (checked) colors.checkedContainerColor else colors.containerColor
    WithButtonFace(modifier, container, enabled, interactionSource) { face, source, unwrapped ->
        MaterialFilledIconToggleButton(
            checked = checked,
            onCheckedChange = onCheckedChange,
            shapes = shapes.pixel(),
            modifier = face,
            enabled = enabled,
            colors = colors,
            interactionSource = source,
        ) { unwrapped(content) }
    }
}

@Composable
fun FilledTonalIconToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    colors: IconToggleButtonColors = IconButtonDefaults.filledTonalIconToggleButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    val container = if (checked) colors.checkedContainerColor else colors.containerColor
    WithButtonFace(modifier, container, enabled, interactionSource) { face, source, unwrapped ->
        MaterialFilledTonalIconToggleButton(
            checked = checked,
            onCheckedChange = onCheckedChange,
            shape = shape.pixel(),
            modifier = face,
            enabled = enabled,
            colors = colors,
            interactionSource = source,
        ) { unwrapped(content) }
    }
}

@Composable
fun FilledTonalIconToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    shapes: IconToggleButtonShapes,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconToggleButtonColors = IconButtonDefaults.filledTonalIconToggleButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    val container = if (checked) colors.checkedContainerColor else colors.containerColor
    WithButtonFace(modifier, container, enabled, interactionSource) { face, source, unwrapped ->
        MaterialFilledTonalIconToggleButton(
            checked = checked,
            onCheckedChange = onCheckedChange,
            shapes = shapes.pixel(),
            modifier = face,
            enabled = enabled,
            colors = colors,
            interactionSource = source,
        ) { unwrapped(content) }
    }
}

@Composable
fun ToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: ToggleButtonSize = ToggleButtonDefaults.size,
    enabled: Boolean = true,
    icon: @Composable (() -> Unit)? = null,
    shapes: ToggleButtonShapes = ToggleButtonDefaults.shapesFor(buttonSize),
    colors: ToggleButtonColors = ToggleButtonDefaults.colors(),
    elevation: ToggleButtonElevation? = ToggleButtonDefaults.elevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ToggleButtonDefaults.contentPaddingFor(buttonSize, hasStartIcon = icon != null),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val container = if (checked) colors.checkedContainerColor else colors.containerColor
    WithButtonFace(modifier, container, enabled, interactionSource) { face, source, unwrapped ->
        MaterialToggleButton(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = face,
            buttonSize = buttonSize,
            enabled = enabled,
            icon = icon?.let { glyph -> { unwrapped(glyph) } },
            shapes = shapes.pixel(),
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = source,
        ) { unwrapped { content() } }
    }
}

@Composable
fun FilledTonalToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: ToggleButtonSize = FilledTonalToggleButtonDefaults.size,
    enabled: Boolean = true,
    icon: @Composable (() -> Unit)? = null,
    shapes: ToggleButtonShapes = FilledTonalToggleButtonDefaults.shapesFor(buttonSize),
    colors: ToggleButtonColors = FilledTonalToggleButtonDefaults.colors(),
    elevation: ToggleButtonElevation? = FilledTonalToggleButtonDefaults.elevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = FilledTonalToggleButtonDefaults.contentPaddingFor(buttonSize, hasStartIcon = icon != null),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val container = if (checked) colors.checkedContainerColor else colors.containerColor
    WithButtonFace(modifier, container, enabled, interactionSource) { face, source, unwrapped ->
        MaterialFilledTonalToggleButton(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = face,
            buttonSize = buttonSize,
            enabled = enabled,
            icon = icon?.let { glyph -> { unwrapped(glyph) } },
            shapes = shapes.pixel(),
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = source,
        ) { unwrapped { content() } }
    }
}

@Composable
fun OutlinedToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: ToggleButtonSize = OutlinedToggleButtonDefaults.size,
    enabled: Boolean = true,
    icon: @Composable (() -> Unit)? = null,
    shapes: ToggleButtonShapes = OutlinedToggleButtonDefaults.shapesFor(buttonSize),
    colors: ToggleButtonColors = OutlinedToggleButtonDefaults.colors(),
    elevation: ToggleButtonElevation? = null,
    border: BorderStroke? = OutlinedToggleButtonDefaults.border(enabled, checked),
    contentPadding: PaddingValues = OutlinedToggleButtonDefaults.contentPaddingFor(buttonSize, hasStartIcon = icon != null),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) = MaterialOutlinedToggleButton(
    checked = checked,
    onCheckedChange = onCheckedChange,
    modifier = modifier,
    buttonSize = buttonSize,
    enabled = enabled,
    icon = icon,
    shapes = shapes.pixel(),
    colors = colors,
    elevation = elevation,
    border = border,
    contentPadding = contentPadding,
    interactionSource = interactionSource,
    content = content,
)
