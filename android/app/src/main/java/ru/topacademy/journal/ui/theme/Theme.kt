package ru.topacademy.journal.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

data class JournalColors(
    val isDark: Boolean,
    val bg: Color,
    val header: Color,
    val surface: Color,
    val card: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color
)

private val DarkJournalColors = JournalColors(
    isDark = true,
    bg = BgDark,
    header = HeaderDark,
    surface = SurfaceDark,
    card = CardDark,
    border = BorderDark,
    textPrimary = TextPrimaryDark,
    textSecondary = TextSecondaryDark,
    textMuted = TextMutedDark
)

private val LightJournalColors = JournalColors(
    isDark = false,
    bg = BgLight,
    header = HeaderLight,
    surface = SurfaceLight,
    card = CardLight,
    border = BorderLight,
    textPrimary = TextPrimaryLight,
    textSecondary = TextSecondaryLight,
    textMuted = TextMutedLight
)

val LocalJournalColors = compositionLocalOf { DarkJournalColors }

private val DarkColorScheme = darkColorScheme(
    primary = BlueAccent,
    onPrimary = Color.White,
    secondary = CyanAccent,
    background = BgDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = CardDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = BorderDark
)

private val LightColorScheme = lightColorScheme(
    primary = BlueAccent,
    onPrimary = Color.White,
    secondary = CyanAccent,
    background = BgLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = Color(0xFFEEF2F7),
    onSurfaceVariant = TextSecondaryLight,
    outline = BorderLight
)

@Composable
fun JournalTheme(isDark: Boolean = true, content: @Composable () -> Unit) {
    val journalColors = if (isDark) DarkJournalColors else LightJournalColors
    CompositionLocalProvider(LocalJournalColors provides journalColors) {
        MaterialTheme(
            colorScheme = if (isDark) DarkColorScheme else LightColorScheme,
            content = content
        )
    }
}
