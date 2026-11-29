package com.snsnursery.landscapein.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Skema warna terang utama (Warm Alabaster + Hairline Minimalist ala Notion).
 */
val StudioLightColorScheme = lightColorScheme(
    primary = SnsForestGreen,
    onPrimary = Color.White,
    primaryContainer = SnsMintGreen,
    onPrimaryContainer = SnsForestGreen,
    secondary = SnsEmeraldGreen,
    onSecondary = Color.White,
    secondaryContainer = SnsMintGreen,
    onSecondaryContainer = SnsForestGreen,
    tertiary = SnsEmeraldGreen,
    background = SnsLightBackground,
    onBackground = SnsTextLightPrimary,
    surface = SnsLightSurface,
    onSurface = SnsTextLightPrimary,
    surfaceVariant = SnsLightSurfaceVariant,
    onSurfaceVariant = SnsTextLightSecondary,
    outline = SnsLightBorder
)

/**
 * Skema warna Studio Gelap untuk sesi edit foto AI, Kanvas 2.5D, dan AR
 * agar kontras daun dan pencahayaan tampil akurat tanpa silau.
 */
val StudioDarkColorScheme = darkColorScheme(
    primary = SnsLightSage,
    onPrimary = Color(0xFF062015),
    primaryContainer = Color(0xFF173629),
    onPrimaryContainer = SnsMintGreen,
    secondary = SnsLightSage,
    onSecondary = Color(0xFF062015),
    secondaryContainer = SnsDarkSurfaceVariant,
    onSecondaryContainer = SnsTextDarkPrimary,
    tertiary = SnsGold,
    background = SnsDarkBackground,
    onBackground = SnsTextDarkPrimary,
    surface = SnsDarkSurface,
    onSurface = SnsTextDarkPrimary,
    surfaceVariant = SnsDarkSurfaceVariant,
    onSurfaceVariant = SnsTextDarkSecondary,
    outline = SnsDarkBorder
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) StudioDarkColorScheme else StudioLightColorScheme,
        typography = Typography,
        content = content
    )
}

/**
 * Pembungkus khusus Mode Studio Gelap untuk editor foto AI, Kanvas 2.5D,
 * dan pratinjau AR.
 */
@Composable
fun StudioGelapTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = StudioDarkColorScheme,
        typography = Typography,
        content = content
    )
}
