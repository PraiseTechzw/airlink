package com.example.feature.onboarding

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.AirLinkLogoBadge
import com.example.core.designsystem.AirLinkThemeTokens
import com.example.core.designsystem.AndroidBotIcon
import com.example.core.designsystem.ElectricBlue
import com.example.core.designsystem.IndigoCore
import com.example.core.designsystem.LinuxLogoIcon
import com.example.core.designsystem.LocalAirLinkReducedMotion
import com.example.core.designsystem.RoyalViolet
import com.example.core.designsystem.SignalGreen
import com.example.core.designsystem.WebGlobeIcon
import com.example.core.designsystem.WindowsLogoIcon
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Hero artwork for Page 1: Concentric radar wave pulses with orbiting wireless peer nodes
 * and glowing photon arcs converging on the 3D AirLink badge.
 */
@Composable
fun NearbyRadarHeroArtwork(
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalAirLinkReducedMotion.current
    val tokens = AirLinkThemeTokens.current
    val infinite = rememberInfiniteTransition(label = "welcomeRadar")

    val waveProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing)),
        label = "radarWave"
    )
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)),
        label = "radarOrbit"
    )
    val breath by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "radarBreath"
    )

    val effectiveWave = if (reducedMotion) 0.45f else waveProgress
    val effectiveAngle = if (reducedMotion) 35f else orbitAngle
    val effectiveBreath = if (reducedMotion) 1f else breath

    Box(
        modifier = modifier.size(260.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension * 0.48f

            // Volumetric ambient aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        RoyalViolet.copy(alpha = 0.34f * effectiveBreath),
                        ElectricBlue.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR * 1.15f
                ),
                radius = maxR * 1.15f,
                center = center
            )

            // 3 staggered expanding ripple rings
            repeat(3) { idx ->
                val p = (effectiveWave + idx / 3f) % 1f
                val radius = maxR * (0.30f + p * 0.72f)
                val alpha = (1f - p).coerceIn(0f, 1f) * 0.55f
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(
                            ElectricBlue.copy(alpha = alpha),
                            RoyalViolet.copy(alpha = alpha * 0.85f),
                            ElectricBlue.copy(alpha = alpha)
                        ),
                        center = center
                    ),
                    radius = radius,
                    center = center,
                    style = Stroke(width = (1.6f + (1f - p) * 1.4f).dp.toPx())
                )
            }

            // Static guide orbit
            drawCircle(
                color = tokens.surfaceBorderLight.copy(alpha = 0.28f),
                radius = maxR * 0.78f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Subtle sweeping radar arc
            rotate(degrees = effectiveAngle, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.72f to Color.Transparent,
                        0.92f to ElectricBlue.copy(alpha = 0.42f),
                        1.0f to Color.White.copy(alpha = 0.65f),
                        center = center
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Orbiting frosted device pills
        val orbitRadiusDp = 100f
        val nodes = listOf(
            Triple(-35f, Icons.Rounded.PhoneAndroid, SignalGreen),
            Triple(115f, Icons.Rounded.Computer, ElectricBlue),
            Triple(225f, Icons.Rounded.Public, RoyalViolet)
        )
        nodes.forEach { (baseAngle, icon, tint) ->
            val rad = ((baseAngle + effectiveAngle * 0.25f) * PI / 180.0)
            val dx = (cos(rad) * orbitRadiusDp).dp
            val dy = (sin(rad) * orbitRadiusDp).dp
            Box(
                modifier = Modifier
                    .offset(x = dx, y = dy)
                    .size(40.dp)
                    .shadow(10.dp, CircleShape, ambientColor = tint.copy(alpha = 0.45f), spotColor = tint.copy(alpha = 0.45f))
                    .clip(CircleShape)
                    .background(tokens.surface.copy(alpha = 0.92f))
                    .border(1.2.dp, tint.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Center floating 3D AirLink emblem
        AirLinkLogoBadge(
            size = 98.dp,
            floating = !reducedMotion
        )
    }
}

/**
 * Hero artwork for Page 2: Cross-platform constellation with authentic Android, Windows,
 * Linux, and Web medallions tethered by pulsing light beams.
 */
@Composable
fun CrossPlatformConstellationArtwork(
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalAirLinkReducedMotion.current
    val tokens = AirLinkThemeTokens.current
    val infinite = rememberInfiniteTransition(label = "welcomeConstellation")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "photonFlow"
    )
    val floatY by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            tween(2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "medallionFloat"
    )
    val effectivePulse = if (reducedMotion) 0.5f else pulse
    val effectiveFloat = if (reducedMotion) 0f else floatY

    Box(
        modifier = modifier.size(260.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val arm = size.minDimension * 0.34f
            val targets = listOf(
                Offset(c.x - arm, c.y - arm * 0.72f),
                Offset(c.x + arm, c.y - arm * 0.72f),
                Offset(c.x - arm, c.y + arm * 0.78f),
                Offset(c.x + arm, c.y + arm * 0.78f)
            )
            val colors = listOf(SignalGreen, Color(0xFF3FA9F5), Color(0xFFFFB547), ElectricBlue)

            drawCircle(
                brush = Brush.radialGradient(
                    listOf(IndigoCore.copy(alpha = 0.28f), RoyalViolet.copy(alpha = 0.14f), Color.Transparent),
                    center = c,
                    radius = size.minDimension * 0.50f
                ),
                radius = size.minDimension * 0.50f,
                center = c
            )

            targets.forEachIndexed { idx, end ->
                drawLine(
                    brush = Brush.linearGradient(
                        listOf(RoyalViolet.copy(alpha = 0.55f), colors[idx].copy(alpha = 0.55f)),
                        start = c,
                        end = end
                    ),
                    start = c,
                    end = end,
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Travelling glowing data packet photon
                val t = (effectivePulse + idx * 0.25f) % 1f
                val px = c.x + (end.x - c.x) * t
                val py = c.y + (end.y - c.y) * t
                drawCircle(
                    color = colors[idx].copy(alpha = 0.35f),
                    radius = 8.dp.toPx(),
                    center = Offset(px, py)
                )
                drawCircle(
                    color = Color.White,
                    radius = 3.2.dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }

        val items = listOf(
            Triple(-84.dp, (-64).dp, 0),
            Triple(84.dp, (-64).dp, 1),
            Triple(-84.dp, 68.dp, 2),
            Triple(84.dp, 68.dp, 3)
        )
        items.forEach { (ox, oy, index) ->
            val drift = if (index % 2 == 0) effectiveFloat else -effectiveFloat
            val accent = when (index) {
                0 -> SignalGreen
                1 -> Color(0xFF3FA9F5)
                2 -> Color(0xFFFFB547)
                else -> ElectricBlue
            }
            Box(
                modifier = Modifier
                    .offset(x = ox, y = oy)
                    .graphicsLayer { translationY = drift * density }
                    .size(58.dp)
                    .shadow(14.dp, RoundedCornerShape(18.dp), ambientColor = accent.copy(alpha = 0.35f), spotColor = accent.copy(alpha = 0.35f))
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.surface.copy(alpha = 0.94f))
                    .border(1.3.dp, accent.copy(alpha = 0.50f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                when (index) {
                    0 -> AndroidBotIcon(modifier = Modifier.size(28.dp), tint = SignalGreen)
                    1 -> WindowsLogoIcon(modifier = Modifier.size(24.dp), tint = Color(0xFF3FA9F5))
                    2 -> LinuxLogoIcon(
                        modifier = Modifier.size(28.dp),
                        bodyColor = MaterialTheme.colorScheme.onSurface,
                        bellyColor = tokens.surface,
                        accentColor = Color(0xFFFFB547)
                    )
                    else -> WebGlobeIcon(modifier = Modifier.size(26.dp), tint = ElectricBlue)
                }
            }
        }

        AirLinkLogoBadge(size = 76.dp, floating = false)
    }
}

/**
 * Hero artwork for Page 3: Encrypted Vault Shield with counter-rotating cryptographic arcs
 * and glowing cyan-to-emerald hardware security aura.
 */
@Composable
fun EncryptedShieldHeroArtwork(
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalAirLinkReducedMotion.current
    val tokens = AirLinkThemeTokens.current
    val infinite = rememberInfiniteTransition(label = "welcomeSecurity")
    val spinCw by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing)),
        label = "spinCw"
    )
    val spinCcw by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "spinCcw"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shieldPulse"
    )

    val effectiveCw = if (reducedMotion) 20f else spinCw
    val effectiveCcw = if (reducedMotion) -30f else spinCcw
    val effectivePulse = if (reducedMotion) 1f else pulse

    Box(
        modifier = modifier.size(260.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * 0.42f

            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        SignalGreen.copy(alpha = 0.24f * effectivePulse),
                        ElectricBlue.copy(alpha = 0.20f),
                        Color.Transparent
                    ),
                    center = c,
                    radius = r * 1.28f
                ),
                radius = r * 1.28f,
                center = c
            )

            // Outer dashed-style segmented arc rotating clockwise
            rotate(degrees = effectiveCw, pivot = c) {
                for (i in 0 until 4) {
                    drawArc(
                        color = if (i % 2 == 0) SignalGreen.copy(alpha = 0.65f) else ElectricBlue.copy(alpha = 0.55f),
                        startAngle = i * 90f + 12f,
                        sweepAngle = 54f,
                        useCenter = false,
                        topLeft = Offset(c.x - r, c.y - r),
                        size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Inner ring counter-rotating
            val innerR = r * 0.78f
            rotate(degrees = effectiveCcw, pivot = c) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            RoyalViolet.copy(alpha = 0.8f),
                            ElectricBlue.copy(alpha = 0.7f),
                            Color.Transparent,
                            RoyalViolet.copy(alpha = 0.8f)
                        ),
                        center = c
                    ),
                    startAngle = 0f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = Offset(c.x - innerR, c.y - innerR),
                    size = androidx.compose.ui.geometry.Size(innerR * 2f, innerR * 2f),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Glassy shield emblem
        Box(
            modifier = Modifier
                .size(104.dp)
                .graphicsLayer {
                    scaleX = effectivePulse
                    scaleY = effectivePulse
                }
                .shadow(24.dp, RoundedCornerShape(30.dp), ambientColor = SignalGreen.copy(alpha = 0.45f), spotColor = ElectricBlue.copy(alpha = 0.5f))
                .clip(RoundedCornerShape(30.dp))
                .background(
                    Brush.linearGradient(
                        listOf(IndigoCore, RoyalViolet, ElectricBlue.copy(alpha = 0.9f))
                    )
                )
                .border(
                    1.5.dp,
                    Brush.linearGradient(listOf(Color(0xBBFFFFFF), SignalGreen.copy(alpha = 0.55f))),
                    RoundedCornerShape(30.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = "Hardware encrypted transfers",
                tint = Color.White,
                modifier = Modifier.size(56.dp)
            )
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = IndigoCore,
                modifier = Modifier
                    .size(22.dp)
                    .offset { IntOffset(0, 2) }
            )
        }

        // Verified badge floating top-right
        Box(
            modifier = Modifier
                .offset(x = 64.dp, y = (-56).dp)
                .size(38.dp)
                .shadow(10.dp, CircleShape, ambientColor = SignalGreen.copy(alpha = 0.5f), spotColor = SignalGreen.copy(alpha = 0.5f))
                .clip(CircleShape)
                .background(tokens.surface.copy(alpha = 0.95f))
                .border(1.3.dp, SignalGreen.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = SignalGreen,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
