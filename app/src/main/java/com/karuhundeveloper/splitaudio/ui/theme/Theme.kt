package com.karuhundeveloper.splitaudio.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

data class SplitAudioPalette(
    val background: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentPressed: Color,
    val onAccent: Color,
    val border: Color,
    val divider: Color,
    val warningBackground: Color,
    val warningText: Color,
    val success: Color,
    val successSoft: Color,
    val error: Color,
    val errorSoft: Color,
)

// Matte monochrome audio hardware palette (Braun / Leica inspired) paired with restrained Signal Crimson.
val LightSplitAudioPalette = SplitAudioPalette(
    background = Color(0xFFF3F3F1),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFE6E6E2),
    text = Color(0xFF121214),
    muted = Color(0xFF57575C),
    accent = Color(0xFFC81E1E),
    accentSoft = Color(0xFFFBEAEA),
    accentPressed = Color(0xFFA61818),
    onAccent = Color(0xFFFFFFFF),
    border = Color(0x16121214),
    divider = Color(0x12121214),
    warningBackground = Color(0xFFF7F1E3),
    warningText = Color(0xFF784A00),
    success = Color(0xFF166534),
    successSoft = Color(0xFFE8F3EC),
    error = Color(0xFFB91C1C),
    errorSoft = Color(0xFFFBEAEA),
)

val DarkSplitAudioPalette = SplitAudioPalette(
    background = Color(0xFF0B0B0C),
    surface = Color(0xFF141416),
    surfaceMuted = Color(0xFF1E1E22),
    text = Color(0xFFF5F5F4),
    muted = Color(0xFF9B9BA3),
    accent = Color(0xFFFF5A52),
    accentSoft = Color(0xFF2B1615),
    accentPressed = Color(0xFFE54840),
    onAccent = Color(0xFF180807),
    border = Color(0x22FFFFFF),
    divider = Color(0x16FFFFFF),
    warningBackground = Color(0xFF261F13),
    warningText = Color(0xFFF2C16E),
    success = Color(0xFF3CCB88),
    successSoft = Color(0xFF12261E),
    error = Color(0xFFFF6B63),
    errorSoft = Color(0xFF2B1615),
)

val LocalSplitAudioPalette = staticCompositionLocalOf { LightSplitAudioPalette }

object SplitAudioThemeTokens {
    val palette: SplitAudioPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalSplitAudioPalette.current
}

val SplitAudioTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 31.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.7).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        fontFeatureSettings = "tnum",
    ),
)

@Composable
fun SplitAudioTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val palette = if (dark) DarkSplitAudioPalette else LightSplitAudioPalette

    val colorScheme = if (dark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surfaceMuted,
            onSurfaceVariant = palette.muted,
            outline = palette.muted,
            error = palette.error,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surfaceMuted,
            onSurfaceVariant = palette.muted,
            outline = palette.muted,
            error = palette.error,
        )
    }

    CompositionLocalProvider(LocalSplitAudioPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SplitAudioTypography,
            content = content,
        )
    }
}
