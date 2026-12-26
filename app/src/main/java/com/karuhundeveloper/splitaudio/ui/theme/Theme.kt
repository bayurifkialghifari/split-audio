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

// Matte studio patchbay palette: cool slate neutral base paired with Studio Cobalt.
// Distinct from CameraTransfer (Signal Vermilion), TeddyGuard (Warm Orange), and ToneDrop (Teal).
val LightSplitAudioPalette = SplitAudioPalette(
    background = Color(0xFFF4F5F7),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFE8EAEF),
    text = Color(0xFF111318),
    muted = Color(0xFF5A606D),
    accent = Color(0xFF1B4FD8),
    accentSoft = Color(0xFFE7EEFC),
    accentPressed = Color(0xFF153FB0),
    onAccent = Color(0xFFFFFFFF),
    border = Color(0x14111318),
    divider = Color(0x12111318),
    warningBackground = Color(0xFFFCF3DF),
    warningText = Color(0xFF7A4800),
    success = Color(0xFF127347),
    successSoft = Color(0xFFE6F4ED),
    error = Color(0xFFB42318),
    errorSoft = Color(0xFFFCEBE9),
)

val DarkSplitAudioPalette = SplitAudioPalette(
    background = Color(0xFF0B0D11),
    surface = Color(0xFF14171E),
    surfaceMuted = Color(0xFF1E222C),
    text = Color(0xFFF2F4F8),
    muted = Color(0xFF9AA2B1),
    accent = Color(0xFF5A8BFF),
    accentSoft = Color(0xFF17223B),
    accentPressed = Color(0xFF4576EB),
    onAccent = Color(0xFF07122B),
    border = Color(0x22FFFFFF),
    divider = Color(0x18FFFFFF),
    warningBackground = Color(0xFF2A2112),
    warningText = Color(0xFFF5BE69),
    success = Color(0xFF3CCB88),
    successSoft = Color(0xFF12261E),
    error = Color(0xFFF97066),
    errorSoft = Color(0xFF2D1615),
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
