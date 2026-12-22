package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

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
    primaryContainer = BrandOrangeDark,
    onPrimaryContainer = BrandPeachTint,
    secondary = KhataGreenBright,
    onSecondary = DarkSurface,
    secondaryContainer = KhataGreenDark,
    onSecondaryContainer = KhataGreenSoft,
    tertiary = BrandTabAmber,
    onTertiary = DarkSurface,
    error = KhataRedBright,
    onError = SurfaceWhite,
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
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        shapes = KhataShapes,
        content = content
    )
}
