package com.example.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Semantic AirLink Design Tokens accessed via [AirLinkThemeTokens.current].
 * Eliminates hardcoded hex values inside Composables so both the flagship
 * deep-navy/black dark theme and the soft-UI light theme render accurately.
 */
@Immutable
data class AirLinkTokens(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceBorderLight: Color,
    val surfaceBorderDark: Color,
    val neumorphicLightShadow: Color,
    val neumorphicDarkShadow: Color,
    val dockBackground: Color,
    val dockTopFade: Color,
    val dockBottomFade: Color,
    val iconTintActive: Color,
    val iconTintMuted: Color,
    val iconBadgeBg: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val accentGlow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val statusSuccess: Color,
    val statusWarning: Color,
    val statusDanger: Color,
    val textureDot: Color,
    val auroraPrimary: Color,
    val auroraSecondary: Color,
    val primaryGradient: Brush,
    val heroTileGradient: Brush,
    val pillActiveGradient: Brush,
    val logoGradient: Brush,
    val secondaryButtonGradient: Brush
)

private val DarkTokens = AirLinkTokens(
    isDark = true,
    bgTop = Color(0xFF0A0E1F),
    bgMid = NavyVoid,
    bgBottom = Color(0xFF070914),
    surface = NavySurface,
    surfaceElevated = NavySurfaceHigh,
    surfaceBorderLight = Color(0x38FFFFFF),
    surfaceBorderDark = Color(0x0BFFFFFF),
    neumorphicLightShadow = Color(0x168BA3FF),
    neumorphicDarkShadow = Color(0xCC01030A),
    dockBackground = Color(0xEB101528),
    dockTopFade = Color.Transparent,
    dockBottomFade = Color(0xEE070914),
    iconTintActive = Color(0xFFFFFFFF),
    iconTintMuted = Color(0xFFAEC0FF),
    iconBadgeBg = Color(0x386664FF),
    accentPrimary = IndigoCore,
    accentSecondary = ElectricBlue,
    accentGlow = RoyalViolet,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    textTertiary = TextTertiary,
    statusSuccess = SignalGreen,
    statusWarning = WarningAmber,
    statusDanger = DangerRed,
    textureDot = Color(0x0BFFFFFF),
    auroraPrimary = Color(0x46515AFF),
    auroraSecondary = Color(0x2F3A7CFF),
    primaryGradient = AirLinkPrimaryGradient,
    heroTileGradient = AirLinkTileActiveGradient,
    pillActiveGradient = AirLinkPillActiveGradient,
    logoGradient = AirLinkLogoGradient,
    secondaryButtonGradient = Brush.verticalGradient(listOf(Color(0xFF222A48), Color(0xFF141A2E)))
)

private val LightTokens = AirLinkTokens(
    isDark = false,
    bgTop = Color(0xFFF4F7FD),
    bgMid = LightCanvas,
    bgBottom = Color(0xFFE7ECF8),
    surface = LightSurface,
    surfaceElevated = LightSurfaceHigh,
    surfaceBorderLight = Color(0xFFFFFFFF),
    surfaceBorderDark = Color(0x1F182452),
    neumorphicLightShadow = Color(0xFFFFFFFF),
    neumorphicDarkShadow = Color(0x331B2552),
    dockBackground = Color(0xF0FFFFFF),
    dockTopFade = Color.Transparent,
    dockBottomFade = Color(0xE8E7ECF8),
    iconTintActive = Color(0xFFFFFFFF),
    iconTintMuted = Color(0xFF4757E0),
    iconBadgeBg = Color(0x1F5666F5),
    accentPrimary = IndigoCore,
    accentSecondary = ElectricBlue,
    accentGlow = RoyalViolet,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textTertiary = Color(0xFF7D88A8),
    statusSuccess = Color(0xFF14A866),
    statusWarning = Color(0xFFD98208),
    statusDanger = Color(0xFFD9364A),
    textureDot = Color(0x0E223069),
    auroraPrimary = Color(0x1E6664FF),
    auroraSecondary = Color(0x1A4C8BFF),
    primaryGradient = AirLinkPrimaryGradient,
    heroTileGradient = AirLinkTileActiveGradient,
    pillActiveGradient = AirLinkPillActiveGradient,
    logoGradient = AirLinkLogoGradient,
    secondaryButtonGradient = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFEAF0FA)))
)

val LocalAirLinkTokens = staticCompositionLocalOf { DarkTokens }
val LocalAirLinkHapticsEnabled = staticCompositionLocalOf { true }
val LocalAirLinkReducedMotion = staticCompositionLocalOf { false }

object AirLinkThemeTokens {
    val current: AirLinkTokens
        @Composable
        get() = LocalAirLinkTokens.current

    val hapticsEnabled: Boolean
        @Composable
        get() = LocalAirLinkHapticsEnabled.current

    val reducedMotion: Boolean
        @Composable
        get() = LocalAirLinkReducedMotion.current
}

private val AirLinkDarkColorScheme = darkColorScheme(
    primary = IndigoCore,
    onPrimary = Color.White,
    primaryContainer = RoyalViolet,
    onPrimaryContainer = Color.White,
    secondary = ElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = NavySurfaceHigh,
    onSecondaryContainer = TextPrimary,
    tertiary = SignalGreen,
    onTertiary = NavyVoid,
    background = NavyVoid,
    onBackground = TextPrimary,
    surface = NavySurface,
    onSurface = TextPrimary,
    surfaceVariant = NavySurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = NavySurfaceBorder,
    error = DangerRed,
    onError = Color.White
)

private val AirLinkLightColorScheme = lightColorScheme(
    primary = IndigoCore,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E5FF),
    onPrimaryContainer = Color(0xFF18205B),
    secondary = ElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceHigh,
    onSecondaryContainer = LightTextPrimary,
    tertiary = Color(0xFF14A866),
    onTertiary = Color.White,
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightTextSecondary,
    outline = Color(0x1F0F1630),
    error = Color(0xFFD9364A),
    onError = Color.White
)

val AirLinkShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun AirLinkTheme(
    darkTheme: Boolean = true,
    hapticsEnabled: Boolean = true,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AirLinkDarkColorScheme else AirLinkLightColorScheme
    val tokens = if (darkTheme) DarkTokens else LightTokens
    CompositionLocalProvider(
        LocalAirLinkTokens provides tokens,
        LocalAirLinkHapticsEnabled provides hapticsEnabled,
        LocalAirLinkReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AirLinkTypography,
            shapes = AirLinkShapes,
            content = content
        )
    }
}
