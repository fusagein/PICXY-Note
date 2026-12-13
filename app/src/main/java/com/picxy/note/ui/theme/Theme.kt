package com.picxy.note.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object PicxyColors {
    val PureBlack = Color(0xFF000000)
    val SurfaceDark = Color(0xFF0B0B0B)
    val SurfaceElevated = Color(0xFF141414)
    val SurfacePressed = Color(0xFF1F1F1F)
    val Hairline = Color(0xFF222222)
    val SubtleBorder = Color(0xFF2D2D2D)
    val PureWhite = Color(0xFFFFFFFF)
    val OffWhite = Color(0xFFE5E5E5)
    val TextSecondary = Color(0xFF8C8C8C)
    val TextMuted = Color(0xFF555555)
}

private val PicxyColorScheme = darkColorScheme(
    primary = PicxyColors.PureWhite,
    onPrimary = PicxyColors.PureBlack,
    secondary = PicxyColors.OffWhite,
    onSecondary = PicxyColors.PureBlack,
    background = PicxyColors.PureBlack,
    onBackground = PicxyColors.PureWhite,
    surface = PicxyColors.SurfaceDark,
    onSurface = PicxyColors.PureWhite,
    surfaceVariant = PicxyColors.SurfaceElevated,
    onSurfaceVariant = PicxyColors.TextSecondary,
    outline = PicxyColors.Hairline,
    outlineVariant = PicxyColors.SubtleBorder
)

@Composable
fun PicxyNoteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PicxyColorScheme,
        typography = PicxyTypography,
        content = content
    )
}
