package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = BrandCobalt,
    onPrimary = Color.White,
    primaryContainer = BrandCobaltSoft,
    onPrimaryContainer = BrandCobaltDark,
    secondary = FreshEmerald,
    onSecondary = Color.White,
    secondaryContainer = FreshEmeraldSoft,
    onSecondaryContainer = FreshEmeraldDark,
    tertiary = ExpressYellow,
    onTertiary = OnExpressYellow,
    tertiaryContainer = ExpressYellowSoft,
    onTertiaryContainer = OnExpressYellow,
    background = SurfaceCanvas,
    onBackground = InkPrimary,
    surface = SurfacePure,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = InkSecondary,
    outline = BorderHairline,
    outlineVariant = BorderHairline,
    error = HarvestCoral,
    onError = Color.White,
    errorContainer = HarvestCoralSoft,
    onErrorContainer = HarvestCoral,
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF5D92FF),
    onPrimary = Color(0xFF001C5C),
    primaryContainer = Color(0xFF0A328B),
    onPrimaryContainer = Color(0xFFD9E5FF),
    secondary = Color(0xFF38D487),
    onSecondary = Color(0xFF00391B),
    secondaryContainer = Color(0xFF0B4F2C),
    onSecondaryContainer = Color(0xFFC2F5D8),
    tertiary = ExpressYellow,
    onTertiary = OnExpressYellow,
    tertiaryContainer = Color(0xFF4F4200),
    onTertiaryContainer = Color(0xFFFFEA80),
    background = DarkCanvas,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF4A0000),
)

val GgiShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun GgiCartTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = GgiShapes,
        content = content
    )
}
