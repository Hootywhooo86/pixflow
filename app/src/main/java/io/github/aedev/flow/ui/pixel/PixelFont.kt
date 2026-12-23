package io.github.aedev.flow.ui.pixel

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.aedev.flow.R

/** Pixelify Sans, the 128bit family's lettering. Titles and labels wear it; body text stays in the system font. */
val PixelFontFamily =
    FontFamily(
        Font(R.font.pixelify_sans_regular, FontWeight.Normal),
        Font(R.font.pixelify_sans_medium, FontWeight.Medium),
        Font(R.font.pixelify_sans_semibold, FontWeight.SemiBold),
        Font(R.font.pixelify_sans_bold, FontWeight.Bold),
    )
