package com.zaknis.courthub.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Teks oranye kecil (tautan) memakai `secondary`, karena `primary` di atas latar kontrasnya di bawah
// 4,5:1.
private val LightColorScheme = lightColorScheme(
    primary = OrangeStrong,
    onPrimary = Color.White,
    primaryContainer = OrangePale,
    onPrimaryContainer = OrangeShade,
    secondary = OrangeDeep,
    onSecondary = Color.White,
    secondaryContainer = OrangePale,
    onSecondaryContainer = OrangeShade,
    background = Sand50,
    onBackground = Neutral900,
    surface = Sand50,
    onSurface = Neutral900,
    surfaceVariant = Sand200,
    onSurfaceVariant = Neutral600,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Sand100,
    inverseSurface = Neutral900,
    inverseOnSurface = Neutral50,
    inversePrimary = OrangeLight,
    outline = Neutral500,
    outlineVariant = Sand300,
)

private val DarkColorScheme = darkColorScheme(
    primary = OrangeLight,
    onPrimary = Neutral950,
    primaryContainer = OrangeShade,
    onPrimaryContainer = OrangePale,
    secondary = OrangeSoft,
    onSecondary = Neutral950,
    secondaryContainer = OrangeShade,
    onSecondaryContainer = OrangePale,
    background = Neutral950,
    onBackground = Neutral100,
    surface = Neutral950,
    onSurface = Neutral100,
    surfaceVariant = Neutral700,
    onSurfaceVariant = Neutral300,
    surfaceContainerLowest = Neutral950,
    surfaceContainerLow = Neutral900,
    surfaceContainer = Neutral900,
    surfaceContainerHigh = Neutral800,
    surfaceContainerHighest = Neutral700,
    inverseSurface = Neutral100,
    inverseOnSurface = Neutral900,
    inversePrimary = OrangeStrong,
    outline = Neutral500,
    outlineVariant = Neutral700,
)

@Composable
fun CourtHubTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        shapes = Shapes,
        typography = Typography,
        content = content,
    )
}

/** Skema gelap untuk sebagian layar, mis. kartu berlatar gelap di mode terang. */
@Composable
fun TemaGelap(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = DarkColorScheme, content = content)
