package com.example.core.designsystem

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Primary AirLink reference dark palette (strictly faithful to visual reference)
val NavyVoid = Color(0xFF070A14)
val NavyDeep = Color(0xFF0C1020)
val NavySurface = Color(0xFF13182B)
val NavySurfaceHigh = Color(0xFF1B223B)
val NavySurfaceBorder = Color(0x1FFFFFFF)
val NavyInnerShadow = Color(0x8804060E)

val ElectricBlue = Color(0xFF4C8BFF)
val IndigoCore = Color(0xFF6664FF)
val RoyalViolet = Color(0xFF8355FF)
val GlowLavender = Color(0xFFA27BFF)

val SignalGreen = Color(0xFF2FE38D)
val WarningAmber = Color(0xFFFFB547)
val DangerRed = Color(0xFFFF5E73)
val TextPrimary = Color(0xFFF5F7FF)
val TextSecondary = Color(0xFF9EA8C7)
val TextTertiary = Color(0xFF6B7596)

// File type badge colors matching reference
val BadgePdfRed = Color(0xFFE53945)
val BadgeDocBlue = Color(0xFF2D7FF9)
val BadgeXlsGreen = Color(0xFF1F9D55)
val BadgeZipAmber = Color(0xFFF59E0B)
val BadgeApkPurple = Color(0xFF7C4DFF)
val BadgeAudioTeal = Color(0xFF14B8A6)

// Optional Light Theme palette (dark remains primary default)
val LightCanvas = Color(0xFFF2F5FC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceHigh = Color(0xFFE8EDF8)
val LightTextPrimary = Color(0xFF0F1630)
val LightTextSecondary = Color(0xFF56607E)

val AirLinkPrimaryGradient = Brush.horizontalGradient(
    colors = listOf(ElectricBlue, IndigoCore, RoyalViolet)
)

val AirLinkTileActiveGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF53A0FF), Color(0xFF6A64FF), Color(0xFF8457FF))
)

val AirLinkPillActiveGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF5A7FFF), Color(0xFF8B5CFF))
)

val AirLinkLogoGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF468BFF), Color(0xFF6A4DFF), Color(0xFF8E55FF))
)
