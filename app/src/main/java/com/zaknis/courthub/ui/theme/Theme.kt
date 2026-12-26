package com.zaknis.courthub.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Teks di atas oranye memakai netral gelap, karena putih di atas #E8590C kontrasnya di bawah 4,5:1.
// Teks oranye kecil (tautan) memakai `secondary` dengan alasan yang sama.
private val LightColorScheme = lightColorScheme(
    primary = Orange,
    onPrimary = Neutral950,
    primaryContainer = OrangePale,
    onPrimaryContainer = OrangeShade,
    secondary = OrangeDeep,
    onSecondary = Color.White,
    secondaryContainer = OrangePale,
    onSecondaryContainer = OrangeShade,
    background = Neutral50,
    onBackground = Neutral900,
    surface = Neutral50,
    onSurface = Neutral900,
    surfaceVariant = Neutral200,
    onSurfaceVariant = Neutral600,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Neutral100,
    surfaceContainerHigh = Neutral100,
    surfaceContainerHighest = Neutral200,
    outline = Neutral500,
    outlineVariant = Neutral300,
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
        typography = Typography,
        content = content,
    )
}
