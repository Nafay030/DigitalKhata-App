package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class KhataColors(
    val isDark: Boolean,
    val peachTint: Color,
    val peachSoft: Color,
    val redSoft: Color,
    val greenSoft: Color,
    val amberSoft: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val subtle: Color,
    val chipBg: Color,
    val chipBorder: Color,
    val avatarWarm: Color,
    val avatarCool: Color
)

private val LightKhataColors = KhataColors(
    isDark = false,
    peachTint = BrandPeachTint,
    peachSoft = BrandPeachSoft,
    redSoft = KhataRedSoft,
    greenSoft = KhataGreenSoft,
    amberSoft = KhataAmberSoft,
    divider = DividerLight,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    textMuted = TextMuted,
    subtle = SurfaceSubtle,
    chipBg = Color(0xFFF3F4F6),
    chipBorder = Color(0xFFE5E7EB),
    avatarWarm = Color(0xFFF4EFEA),
    avatarCool = Color(0xFFEAF3FB)
)

private val DarkKhataColors = KhataColors(
    isDark = true,
    peachTint = DarkPeachTint,
    peachSoft = DarkPeachSoft,
    redSoft = DarkRedSoft,
    greenSoft = DarkGreenSoft,
    amberSoft = DarkAmberSoft,
    divider = DarkDivider,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textMuted = DarkTextMuted,
    subtle = DarkSubtle,
    chipBg = Color(0xFF262932),
    chipBorder = Color(0xFF393E4A),
    avatarWarm = DarkAvatarWarm,
    avatarCool = DarkAvatarCool
)

val LocalKhataColors = staticCompositionLocalOf { LightKhataColors }

val MaterialTheme.khataColors: KhataColors
    @Composable
    @ReadOnlyComposable
    get() = LocalKhataColors.current

private val LightColors = lightColorScheme(
    primary = BrandOrange,
    onPrimary = SurfaceWhite,
    primaryContainer = BrandPeachTint,
    onPrimaryContainer = BrandOrangeDark,
    secondary = KhataGreen,
    onSecondary = SurfaceWhite,
    secondaryContainer = KhataGreenSoft,
    onSecondaryContainer = KhataGreenDark,
    tertiary = KhataNavy,
    onTertiary = SurfaceWhite,
    error = KhataRed,
    onError = SurfaceWhite,
    errorContainer = KhataRedSoft,
    onErrorContainer = KhataRedDark,
    background = SurfaceCanvas,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = TextSecondary,
    outline = DividerLight,
    outlineVariant = DividerLight
)

private val DarkColors = darkColorScheme(
    primary = BrandOrangeBright,
    onPrimary = SurfaceWhite,
    primaryContainer = DarkPeachTint,
    onPrimaryContainer = BrandPeachTint,
    secondary = KhataGreenBright,
    onSecondary = DarkSurface,
    secondaryContainer = DarkGreenSoft,
    onSecondaryContainer = KhataGreenBright,
    tertiary = BrandTabAmber,
    onTertiary = DarkSurface,
    error = KhataRedBright,
    onError = SurfaceWhite,
    errorContainer = DarkRedSoft,
    onErrorContainer = KhataRedBright,
    background = DarkSurface,
    onBackground = DarkTextPrimary,
    surface = DarkCard,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSubtle,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkDivider,
    outlineVariant = DarkDivider
)

val KhataShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun DigitalKhataTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val khataPalette = if (darkTheme) DarkKhataColors else LightKhataColors
    CompositionLocalProvider(LocalKhataColors provides khataPalette) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = Typography,
            shapes = KhataShapes,
            content = content
        )
    }
}
