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

private val PastelLightColorScheme = lightColorScheme(
    primary = PinkPrimary,
    onPrimary = Color.White,
    primaryContainer = PinkContainer,
    onPrimaryContainer = OnPinkContainer,
    secondary = LavenderSecondary,
    onSecondary = Color.White,
    secondaryContainer = LavenderContainer,
    onSecondaryContainer = OnLavenderContainer,
    tertiary = MintTertiary,
    onTertiary = Color.White,
    tertiaryContainer = MintContainer,
    onTertiaryContainer = OnMintContainer,
    background = CreamCanvas,
    onBackground = PlumInk,
    surface = CreamSurface,
    onSurface = PlumInk,
    surfaceVariant = SoftBlushSurface,
    onSurfaceVariant = PlumMuted,
    outline = OutlinePastel,
    outlineVariant = Color(0xFFF3E2ED),
    error = ErrorBerry,
    onError = Color.White,
    errorContainer = ErrorBerryContainer,
    onErrorContainer = Color(0xFF5A0B20)
)

private val PastelDarkColorScheme = darkColorScheme(
    primary = NightPinkPrimary,
    onPrimary = Color(0xFF4B0A28),
    primaryContainer = Color(0xFF6B2044),
    onPrimaryContainer = Color(0xFFFFDCEB),
    secondary = NightLavender,
    onSecondary = Color(0xFF2F1461),
    secondaryContainer = Color(0xFF492C85),
    onSecondaryContainer = Color(0xFFEDE4FF),
    tertiary = NightMint,
    onTertiary = Color(0xFF043B29),
    tertiaryContainer = Color(0xFF0E5E44),
    onTertiaryContainer = Color(0xFFD5FCEE),
    background = NightPlumBg,
    onBackground = NightCreamText,
    surface = NightPlumSurface,
    onSurface = NightCreamText,
    surfaceVariant = NightPlumElevated,
    onSurfaceVariant = NightMutedText,
    outline = NightOutline,
    outlineVariant = Color(0xFF42294B),
    error = Color(0xFFFF8AA3),
    onError = Color(0xFF56071D),
    errorContainer = Color(0xFF7B1932),
    onErrorContainer = Color(0xFFFFDCE4)
)

val SnapComelShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun SnapComelTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Kekalkan estetika Pastel Y2K yang konsisten dan mudah dibaca
    val colorScheme = if (darkTheme) PastelDarkColorScheme else PastelLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = SnapComelShapes,
        content = content
    )
}
