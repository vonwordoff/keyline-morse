package com.keyline.morse.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class KeylineColors(
    val bg: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val surfaceBorder: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val success: Color,
    val successSoft: Color,
    val error: Color,
    val errorSoft: Color,
    val info: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val lampOff: Color,
    val lampGlow: Color,
    val isDark: Boolean
)

val DarkKeylineColors = KeylineColors(
    bg = Color(0xFF0E1216),
    surface = Color(0xFF161C23),
    surfaceRaised = Color(0xFF1E2630),
    surfaceBorder = Color(0xFF2B3542),
    accent = Color(0xFFF5A623),
    accentSoft = Color(0x28F5A623),
    onAccent = Color(0xFF12100B),
    success = Color(0xFF2FD388),
    successSoft = Color(0x222FD388),
    error = Color(0xFFF06464),
    errorSoft = Color(0x24F06464),
    info = Color(0xFF5BA8F5),
    textPrimary = Color(0xFFF2F5F8),
    textSecondary = Color(0xFFA7B3C2),
    textMuted = Color(0xFF6B7785),
    lampOff = Color(0xFF242D38),
    lampGlow = Color(0xFFFFB733),
    isDark = true
)

val LightKeylineColors = KeylineColors(
    bg = Color(0xFFF6F2EA),
    surface = Color(0xFFFFFFFF),
    surfaceRaised = Color(0xFFEDE7DA),
    surfaceBorder = Color(0xFFDAD1C0),
    accent = Color(0xFFC47300),
    accentSoft = Color(0x1EC47300),
    onAccent = Color(0xFFFFFFFF),
    success = Color(0xFF148A55),
    successSoft = Color(0x1C148A55),
    error = Color(0xFFC73636),
    errorSoft = Color(0x1CC73636),
    info = Color(0xFF1F6FBF),
    textPrimary = Color(0xFF171D24),
    textSecondary = Color(0xFF4F5B68),
    textMuted = Color(0xFF7D8690),
    lampOff = Color(0xFFDFD8C8),
    lampGlow = Color(0xFFF59E0B),
    isDark = false
)

val LocalKeylineColors = staticCompositionLocalOf { DarkKeylineColors }

private val KeylineTypography = Typography(
    displayLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 42.sp,
        lineHeight = 46.sp,
        letterSpacing = (-1).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.4.sp
    )
)

val MorseMono = FontFamily.Monospace

@Composable
fun KeylineTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkKeylineColors else LightKeylineColors
    val m3Scheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.success,
            background = palette.bg,
            surface = palette.surface,
            surfaceVariant = palette.surfaceRaised,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            error = palette.error,
            outline = palette.surfaceBorder
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.success,
            background = palette.bg,
            surface = palette.surface,
            surfaceVariant = palette.surfaceRaised,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            error = palette.error,
            outline = palette.surfaceBorder
        )
    }

    CompositionLocalProvider(LocalKeylineColors provides palette) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = KeylineTypography,
            content = content
        )
    }
}

object Keyline {
    val colors: KeylineColors
        @Composable get() = LocalKeylineColors.current
}
