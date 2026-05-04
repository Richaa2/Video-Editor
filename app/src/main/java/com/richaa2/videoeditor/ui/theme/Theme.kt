package com.richaa2.videoeditor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = White,
    onPrimary = Black,
    primaryContainer = Gray700,
    onPrimaryContainer = Gray100,

    secondary = Gray300,
    onSecondary = Black,
    secondaryContainer = Gray600,
    onSecondaryContainer = Gray100,

    tertiary = Gray400,
    onTertiary = White,
    tertiaryContainer = Gray700,
    onTertiaryContainer = Gray100,

    background = Black,
    onBackground = White,

    surface = Gray900,
    onSurface = White,
    surfaceVariant = Gray800,
    onSurfaceVariant = Gray200,

    surfaceTint = White,
    inverseSurface = Gray100,
    inverseOnSurface = Black,

    error = Gray300,
    onError = Black,
    errorContainer = Gray600,
    onErrorContainer = Gray100,

    outline = Gray600,
    outlineVariant = Gray700,
    scrim = Black
)

private val LightColorScheme = lightColorScheme(
    primary = Black,
    onPrimary = White,
    primaryContainer = Gray200,
    onPrimaryContainer = Gray900,

    secondary = Gray600,
    onSecondary = White,
    secondaryContainer = Gray100,
    onSecondaryContainer = Gray900,

    tertiary = Gray500,
    onTertiary = White,
    tertiaryContainer = Gray200,
    onTertiaryContainer = Gray900,

    background = White,
    onBackground = Black,

    surface = Gray50,
    onSurface = Black,
    surfaceVariant = Gray100,
    onSurfaceVariant = Gray700,

    surfaceTint = Black,
    inverseSurface = Gray800,
    inverseOnSurface = White,

    error = Gray600,
    onError = White,
    errorContainer = Gray200,
    onErrorContainer = Gray900,

    outline = Gray300,
    outlineVariant = Gray200,
    scrim = Black
)

@Composable
fun VideoEditorTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = VideoEditorShapes,
        content = content
    )
}
