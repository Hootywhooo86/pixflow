package io.github.aedev.flow.ui.pixel

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PictureInPicture
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import io.github.aedev.flow.R

private val KeyOrange = Color(0xFFFF9F1C)
private val KeyOrangeEdge = Color(0xFFA85F00)
private val KeyOrangeContent = Color(0xFF0B0B16)

/** Sends the video to Android's floating window, over the home screen and every other app. Orange, to stand out on video. */
@Composable
internal fun PixelPipKey(
    onClick: () -> Unit,
    size: Dp,
    iconSize: Dp,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onClick, modifier = modifier.size(size).pixelKeyFace(KeyOrange, KeyOrangeEdge)) {
        Icon(
            imageVector = Icons.Rounded.PictureInPicture,
            contentDescription = stringResource(R.string.pip_mode),
            tint = KeyOrangeContent,
            modifier = Modifier.size(iconSize),
        )
    }
}
