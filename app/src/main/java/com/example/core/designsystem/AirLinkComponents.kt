package com.example.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.common.FormatUtils
import com.example.domain.models.DiscoveredDevice
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Rich textured dark obsidian-navy background with:
 * - Subtle procedural micro-dot anodized texture
 * - Breathing ambient aurora orbs (electric blue + royal violet)
 * - Optional undulating luminous silk wave ribbons for the Splash screen
 */
@Composable
fun AirLinkBackground(
    modifier: Modifier = Modifier,
    showSplashWaves: Boolean = false,
    darkTheme: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "ambientBg")
    val orbDrift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbDrift"
    )
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    val tokens = AirLinkThemeTokens.current
    val bgBrush = Brush.verticalGradient(colors = listOf(tokens.bgTop, tokens.bgMid, tokens.bgBottom))

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .drawBehind {
                val w = size.width
                val h = size.height

                // Procedural micro-dot metallic/frosted grain texture (lightweight grid)
                val step = 28.dp.toPx()
                val dotColor = tokens.textureDot
                var y = step * 0.5f
                while (y < h) {
                    var x = step * 0.5f
                    while (x < w) {
                        drawCircle(color = dotColor, radius = 1.1f, center = Offset(x, y))
                        x += step
                    }
                    y += step
                }

                // Upper-right breathing indigo-violet aurora bloom
                val c1 = Offset(
                    x = w * 0.84f + cos(orbDrift) * w * 0.06f,
                    y = h * 0.14f + sin(orbDrift) * h * 0.03f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tokens.auroraPrimary, Color.Transparent),
                        center = c1,
                        radius = w * 0.88f
                    ),
                    center = c1,
                    radius = w * 0.88f
                )
                // Lower-left electric blue ambient bloom
                val c2 = Offset(
                    x = w * 0.12f - sin(orbDrift) * w * 0.05f,
                    y = h * 0.78f + cos(orbDrift) * h * 0.04f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tokens.auroraSecondary, Color.Transparent),
                        center = c2,
                        radius = w * 0.72f
                    ),
                    center = c2,
                    radius = w * 0.72f
                )

                if (showSplashWaves && tokens.isDark) {
                        val dy1 = sin(wavePhase) * h * 0.018f
                        val dy2 = cos(wavePhase) * h * 0.022f
                        val wave1 = Path().apply {
                            moveTo(0f, h * 0.17f + dy1)
                            cubicTo(
                                w * 0.32f, h * 0.07f - dy2,
                                w * 0.66f, h * 0.34f + dy1,
                                w, h * 0.21f - dy1
                            )
                            lineTo(w, h * 0.43f + dy2)
                            cubicTo(
                                w * 0.62f, h * 0.51f - dy1,
                                w * 0.28f, h * 0.26f + dy2,
                                0f, h * 0.37f - dy1
                            )
                            close()
                        }
                        drawPath(
                            path = wave1,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0x363B6BFF),
                                    Color(0x4B844FFF),
                                    Color(0x2E4361EE)
                                )
                            )
                        )
                        // Subtle glowing silk ridge line
                        val ridge = Path().apply {
                            moveTo(0f, h * 0.27f + dy2 * 0.6f)
                            cubicTo(
                                w * 0.36f, h * 0.18f - dy1,
                                w * 0.68f, h * 0.41f + dy2,
                                w, h * 0.30f - dy1
                            )
                        }
                        drawPath(
                            path = ridge,
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, Color(0x668DA8FF), Color(0x55A77BFF), Color.Transparent)
                            ),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                        val wave2 = Path().apply {
                            moveTo(0f, h * 0.68f + dy2 * 0.5f)
                            cubicTo(
                                w * 0.38f, h * 0.57f - dy1 * 0.8f,
                                w * 0.67f, h * 0.85f + dy2 * 0.7f,
                                w, h * 0.71f - dy1 * 0.5f
                            )
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                        drawPath(
                            path = wave2,
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0x2A6856FF), Color(0x0B0E1E))
                            )
                        )
                    }
            },
        content = content
    )
}

/**
 * Tactile 3D neumorphic frosted glass card with:
 * - Diagonal specular bevel edge highlight
 * - Inner top luminous sheen gradient
 * - Micro diagonal texture stripe sheen
 * - Optional spring-driven 3D press tilt + haptic click feedback
 */
@Composable
fun NeumorphicCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.965f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cardScale"
    )
    val tiltX by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 4.5f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "cardTiltX"
    )

    val tokens = AirLinkThemeTokens.current
    val bevelBorder = remember(borderColor, tokens) {
        Brush.linearGradient(
            colors = listOf(
                tokens.surfaceBorderLight,
                borderColor,
                tokens.surfaceBorderDark
            )
        )
    }

    val surfaceSheen = remember(containerColor, tokens) {
        Brush.verticalGradient(
            colors = listOf(
                if (tokens.isDark) Color.White.copy(alpha = 0.055f) else Color.White.copy(alpha = 0.65f),
                Color.Transparent,
                if (tokens.isDark) Color.Black.copy(alpha = 0.16f) else tokens.neumorphicDarkShadow.copy(alpha = 0.08f)
            )
        )
    }

    val baseModifier = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            rotationX = tiltX
            cameraDistance = 12f * density.density
        }
        .shadow(
            elevation = if (pressed) 4.dp else 14.dp,
            shape = shape,
            ambientColor = tokens.neumorphicLightShadow,
            spotColor = tokens.neumorphicDarkShadow
        )
        .clip(shape)
        .background(containerColor)
        .background(surfaceSheen)
        .border(width = 1.dp, brush = bevelBorder, shape = shape)
        .let { if (testTag != null) it.testTag(testTag) else it }
        .let {
            if (onClick != null) {
                it.clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(color = GlowLavender.copy(alpha = 0.25f)),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                )
            } else it
        }

    Box(modifier = baseModifier, content = content)
}

/**
 * Primary electric-blue-to-violet glowing pill button with continuous subtle shimmer sheen,
 * 3D bevel highlight, and spring press physics.
 */
@Composable
fun GradientPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showArrow: Boolean = false,
    leadingIcon: ImageVector? = null,
    testTag: String? = null
) {
    val shape = RoundedCornerShape(999.dp)
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "btnScale"
    )

    val shimmerTransition = rememberInfiniteTransition(label = "btnShimmer")
    val shimmerX by shimmerTransition.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing, delayMillis = 800),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )

    val bgBrush = if (enabled) {
        AirLinkPrimaryGradient
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF282F47), Color(0xFF282F47)))
    }

    Box(
        modifier = modifier
            .height(54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (enabled) (if (pressed) 8.dp else 18.dp) else 0.dp,
                shape = shape,
                ambientColor = IndigoCore.copy(alpha = 0.65f),
                spotColor = RoyalViolet.copy(alpha = 0.65f)
            )
            .clip(shape)
            .background(bgBrush)
            .drawWithContent {
                drawContent()
                if (enabled) {
                    val startX = size.width * shimmerX
                    val bandWidth = size.width * 0.34f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0x36FFFFFF),
                                Color.Transparent
                            ),
                            start = Offset(startX - bandWidth, 0f),
                            end = Offset(startX + bandWidth, size.height)
                        )
                    )
                }
            }
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color(0x66FFFFFF), Color(0x14FFFFFF))
                ),
                shape = shape
            )
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.White.copy(alpha = 0.3f)),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = if (enabled) 1f else 0.5f),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White.copy(alpha = if (enabled) 1f else 0.5f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showArrow) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = if (enabled) 1f else 0.5f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun SecondaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    testTag: String? = null
) {
    val shape = RoundedCornerShape(999.dp)
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "secBtnScale"
    )
    val tokens = AirLinkThemeTokens.current
    Box(
        modifier = modifier
            .height(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (pressed) 2.dp else 8.dp,
                shape = shape,
                ambientColor = tokens.neumorphicLightShadow,
                spotColor = tokens.neumorphicDarkShadow
            )
            .clip(shape)
            .background(tokens.secondaryButtonGradient)
            .border(
                1.dp,
                Brush.linearGradient(listOf(tokens.surfaceBorderLight, tokens.surfaceBorderDark)),
                shape
            )
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = GlowLavender.copy(alpha = 0.25f)),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AirLinkTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    leadingIcon: ImageVector? = null,
    onLeadingClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            onBack != null -> {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("top_bar_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Navigate back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            leadingIcon != null && onLeadingClick != null -> {
                IconButton(
                    onClick = onLeadingClick,
                    modifier = Modifier.testTag("top_bar_menu_button")
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = "Open menu",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            else -> Spacer(Modifier.size(48.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (trailing != null) {
            trailing()
        } else {
            Spacer(Modifier.size(48.dp))
        }
    }
}

/**
 * 3D floating glowing AirLink emblem with subtle vertical bob,
 * pulsing outer aura, and glossy glass reflection.
 */
@Composable
fun AirLinkLogoBadge(
    size: Dp = 84.dp,
    modifier: Modifier = Modifier,
    floating: Boolean = false
) {
    val infinite = rememberInfiniteTransition(label = "logoFloat")
    val bobY by infinite.animateFloat(
        initialValue = if (floating) -4f else 0f,
        targetValue = if (floating) 4f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bobY"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = bobY * density
            }
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x7A5E74FF).copy(alpha = 0.48f * glowPulse), Color.Transparent),
                        radius = this.size.maxDimension * 0.98f
                    ),
                    radius = this.size.maxDimension * 0.98f
                )
            }
            .shadow(
                elevation = 22.dp,
                shape = RoundedCornerShape(size * 0.28f),
                ambientColor = IndigoCore.copy(alpha = 0.75f),
                spotColor = RoyalViolet.copy(alpha = 0.75f)
            )
            .clip(RoundedCornerShape(size * 0.28f))
            .background(AirLinkLogoGradient)
            .drawWithContent {
                drawContent()
                // Crisp diagonal glass gloss reflection
                val gloss = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(this@drawWithContent.size.width * 0.85f, 0f)
                    lineTo(0f, this@drawWithContent.size.height * 0.65f)
                    close()
                }
                drawPath(
                    path = gloss,
                    brush = Brush.verticalGradient(listOf(Color(0x36FFFFFF), Color.Transparent))
                )
            }
            .border(
                1.5.dp,
                Brush.linearGradient(listOf(Color(0x99FFFFFF), Color(0x22FFFFFF))),
                RoundedCornerShape(size * 0.28f)
            ),
        contentAlignment = Alignment.Center
    ) {
        PaperPlaneCanvasIcon(
            modifier = Modifier.size(size * 0.54f),
            tint = Color.White
        )
    }
}

@Composable
fun PaperPlaneCanvasIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Subtle 3D drop shadow under plane
        val shadowPlane = Path().apply {
            moveTo(w * 0.92f, h * 0.14f)
            lineTo(w * 0.09f, h * 0.52f)
            lineTo(w * 0.43f, h * 0.64f)
            lineTo(w * 0.78f, h * 0.28f)
            lineTo(w * 0.50f, h * 0.70f)
            lineTo(w * 0.59f, h * 0.96f)
            close()
        }
        drawPath(path = shadowPlane, color = Color(0x3004081A))
        val plane = Path().apply {
            moveTo(w * 0.92f, h * 0.10f)
            lineTo(w * 0.08f, h * 0.48f)
            lineTo(w * 0.42f, h * 0.60f)
            lineTo(w * 0.78f, h * 0.24f)
            lineTo(w * 0.49f, h * 0.66f)
            lineTo(w * 0.58f, h * 0.94f)
            close()
        }
        drawPath(path = plane, color = tint)
    }
}

@Composable
fun PulsingStatusDot(
    color: Color = SignalGreen,
    size: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "statusDot")
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 2.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )
    val alpha by infinite.animateFloat(
        initialValue = 0.65f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )
    Box(modifier = modifier.size(size * 2.4f), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                    this.alpha = alpha
                }
                .clip(CircleShape)
                .background(color)
        )
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color)
        )
    }
}

/**
 * Upgraded animated 3D depth radar with:
 * - Expanding glowing sonar shockwave pulse rings
 * - Subtle degree tick markers
 * - Phosphor sweep trail cone
 * - Pulsating glowing real discovered device beacons
 */
@Composable
fun RadarCanvas(
    devices: List<DiscoveredDevice>,
    isScanning: Boolean,
    modifier: Modifier = Modifier,
    onDeviceTap: (DiscoveredDevice) -> Unit = {}
) {
    val transition = rememberInfiniteTransition(label = "radar")
    val sweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarSweep"
    )
    val shockwave1 by transition.animateFloat(
        initialValue = 0.18f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shock1"
    )
    val shockwave2 by transition.animateFloat(
        initialValue = 0.18f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing, delayMillis = 1400),
            repeatMode = RepeatMode.Restart
        ),
        label = "shock2"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = minOf(size.width, size.height) / 2f - 8f

            // Ambient radial glow core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x3D6D55FF), Color(0x144C8BFF), Color.Transparent),
                    center = center,
                    radius = maxR
                ),
                center = center,
                radius = maxR
            )

            // Crosshair guides
            drawLine(Color(0x1A8AA2FF), Offset(center.x - maxR, center.y), Offset(center.x + maxR, center.y), 1f)
            drawLine(Color(0x1A8AA2FF), Offset(center.x, center.y - maxR), Offset(center.x, center.y + maxR), 1f)

            // Expanding sonar pulse shockwaves
            if (isScanning) {
                listOf(shockwave1, shockwave2).forEach { progress ->
                    val alpha = (1f - progress).coerceIn(0f, 1f) * 0.55f
                    drawCircle(
                        color = ElectricBlue.copy(alpha = alpha),
                        radius = maxR * progress,
                        center = center,
                        style = Stroke(width = 2.5f)
                    )
                }
            }

            // 4 concentric rings
            listOf(0.28f, 0.52f, 0.76f, 0.98f).forEachIndexed { idx, fraction ->
                drawCircle(
                    color = Color(0x466E7AFF).copy(alpha = if (idx == 3) 0.55f else 0.30f),
                    radius = maxR * fraction,
                    center = center,
                    style = Stroke(width = if (idx == 3) 2f else 1.4f)
                )
            }

            // Subtle compass tick marks on outer ring
            for (deg in 0 until 360 step 15) {
                val rad = deg * (PI / 180.0)
                val inner = if (deg % 45 == 0) maxR * 0.91f else maxR * 0.945f
                drawLine(
                    color = Color(0x44A2B5FF),
                    start = Offset(center.x + (cos(rad) * inner).toFloat(), center.y + (sin(rad) * inner).toFloat()),
                    end = Offset(center.x + (cos(rad) * maxR * 0.98f).toFloat(), center.y + (sin(rad) * maxR * 0.98f).toFloat()),
                    strokeWidth = if (deg % 45 == 0) 2f else 1f
                )
            }

            // Rotating phosphor sweep cone
            if (isScanning) {
                rotate(degrees = sweepAngle, pivot = center) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            0.0f to Color.Transparent,
                            0.70f to Color.Transparent,
                            0.91f to Color(0x5A7C5CFF),
                            1.0f to Color(0xD46FA4FF),
                            center = center
                        ),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = true,
                        topLeft = Offset(center.x - maxR, center.y - maxR),
                        size = Size(maxR * 2f, maxR * 2f)
                    )
                    drawLine(
                        color = Color(0xFFC2D2FF),
                        start = center,
                        end = Offset(center.x + maxR, center.y),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Real discovered devices positioned deterministically by index & RSSI
            devices.take(8).forEachIndexed { idx, device ->
                val angleDeg = (idx * 67 + 28) % 360
                val angleRad = angleDeg * (PI / 180.0)
                val distFrac = when (FormatUtils.rssiToBars(device.rssi)) {
                    4 -> 0.42f
                    3 -> 0.58f
                    2 -> 0.74f
                    else -> 0.86f
                }
                val dx = (cos(angleRad) * maxR * distFrac).toFloat()
                val dy = (sin(angleRad) * maxR * distFrac).toFloat()
                val pt = Offset(center.x + dx, center.y + dy)
                val nodeColor = if (device.isConnected) SignalGreen else ElectricBlue
                drawCircle(color = nodeColor.copy(alpha = 0.25f), radius = 24f, center = pt)
                drawCircle(color = nodeColor.copy(alpha = 0.55f), radius = 14f, center = pt)
                drawCircle(color = Color.White, radius = 6f, center = pt)
            }
        }

        // Floating center glowing AirLink badge
        AirLinkLogoBadge(size = 58.dp, floating = isScanning)
    }
}

/**
 * Multi-layer 3D glowing progress ring with spring-interpolated sweep,
 * subtle inner tick ring, ambient bloom, and glowing tip spark bead.
 */
@Composable
fun TransferProgressRing(
    progressFraction: Float,
    percent: Int,
    modifier: Modifier = Modifier
) {
    val animatedFraction by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "ringProgress"
    )
    val infinite = rememberInfiniteTransition(label = "ringGlow")
    val beadPulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beadPulse"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 15.dp.toPx()
            val inset = strokeWidth / 2f + 10.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = arcSize.width / 2f

            // Inner ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x285B6BFF), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r * 1.15f
                ),
                center = Offset(cx, cy),
                radius = r * 1.15f
            )

            // Recessed groove track
            drawArc(
                color = Color(0xFF171D33),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth + 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Subtle inner dashed tick ring
            val innerR = r - 18.dp.toPx()
            for (deg in 0 until 360 step 10) {
                val rad = deg * (PI / 180.0)
                val isLit = deg <= animatedFraction * 360f
                drawCircle(
                    color = if (isLit) ElectricBlue.copy(alpha = 0.65f) else Color(0x229EA8C7),
                    radius = if (deg % 30 == 0) 2.2.dp.toPx() else 1.3.dp.toPx(),
                    center = Offset(cx + (cos(rad) * innerR).toFloat(), cy + (sin(rad) * innerR).toFloat())
                )
            }

            // Active glowing gradient arc
            val sweep = animatedFraction * 360f
            if (sweep > 0.5f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(ElectricBlue, RoyalViolet, GlowLavender, ElectricBlue)
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                // Glowing tip spark bead
                val endRad = (-90.0 + sweep) * (PI / 180.0)
                val tip = Offset(cx + (cos(endRad) * r).toFloat(), cy + (sin(endRad) * r).toFloat())
                drawCircle(color = GlowLavender.copy(alpha = 0.38f), radius = 14.dp.toPx() * beadPulse, center = tip)
                drawCircle(color = Color.White, radius = 5.dp.toPx(), center = tip)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = if (percent in 1..99) "ENCRYPTED" else if (percent >= 100) "VERIFIED" else "READY",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                color = ElectricBlue.copy(alpha = 0.85f)
            )
        }
    }
}

/**
 * Celebratory bouncy 3D badge with animated floating confetti particles.
 */
@Composable
fun CelebrationBadge(modifier: Modifier = Modifier) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    val badgeScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.45f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessLow),
        label = "celebrateScale"
    )
    val infinite = rememberInfiniteTransition(label = "confetti")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confettiDrift"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            // Ambient glow halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x665E6EFF), Color(0x1F2FE38D), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = size.minDimension * 0.50f
                ),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.50f
            )
            // Drifting confetti particles
            val dots = listOf(
                Triple(-0.34f, -0.32f, Color(0xFF56C2FF)),
                Triple(0.34f, -0.28f, Color(0xFFA77BFF)),
                Triple(-0.42f, 0.04f, Color(0xFF2FE38D)),
                Triple(0.42f, 0.08f, Color(0xFFFFB547)),
                Triple(-0.26f, 0.34f, Color(0xFF6B8BFF)),
                Triple(0.28f, 0.33f, Color(0xFF56C2FF)),
                Triple(0.06f, -0.44f, Color(0xFFFF6E91))
            )
            dots.forEachIndexed { idx, (fx, fy, c) ->
                val ox = cos(drift + idx) * 6.dp.toPx()
                val oy = sin(drift + idx * 1.3f) * 6.dp.toPx()
                drawCircle(
                    color = c,
                    radius = 5.dp.toPx(),
                    center = Offset(cx + fx * size.width + ox, cy + fy * size.height + oy)
                )
            }
            val lines = listOf(
                Triple(-0.22f, -0.40f, Color(0xFFA77BFF)),
                Triple(0.36f, -0.14f, Color(0xFF2FE38D)),
                Triple(-0.36f, 0.22f, Color(0xFFFFB547))
            )
            lines.forEachIndexed { idx, (fx, fy, c) ->
                val ox = sin(drift + idx * 2f) * 5.dp.toPx()
                val p = Offset(cx + fx * size.width + ox, cy + fy * size.height)
                drawLine(c, p, Offset(p.x + 12.dp.toPx(), p.y - 9.dp.toPx()), strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        Box(
            modifier = Modifier
                .size(88.dp)
                .graphicsLayer {
                    scaleX = badgeScale
                    scaleY = badgeScale
                }
                .shadow(22.dp, RoundedCornerShape(26.dp), ambientColor = RoyalViolet, spotColor = ElectricBlue)
                .clip(RoundedCornerShape(26.dp))
                .background(AirLinkLogoGradient)
                .border(2.dp, Brush.linearGradient(listOf(Color(0xCCFFFFFF), Color(0x44FFFFFF))), RoundedCornerShape(26.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Completed",
                tint = Color.White,
                modifier = Modifier.size(48.dp)
            )
        }
    }
}

/**
 * 3D-layered laptop + monitor + phone cluster with animated glowing data orbs
 * orbiting along wireless transfer arcs.
 */
@Composable
fun CrossPlatformHeroArt(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "crossPlatformArt")
    val orbT by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbT"
    )
    val floatY by infinite.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatY"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val fy = floatY * density

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x4D636AFF), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.48f),
                    radius = h * 0.72f
                ),
                center = Offset(w * 0.5f, h * 0.48f),
                radius = h * 0.72f
            )

            // Wireless transfer arc trails
            val leftArc = Path().apply {
                moveTo(w * 0.22f, h * 0.45f)
                quadraticTo(w * 0.36f, h * 0.08f, w * 0.50f, h * 0.24f)
            }
            val rightArc = Path().apply {
                moveTo(w * 0.50f, h * 0.24f)
                quadraticTo(w * 0.67f, h * 0.06f, w * 0.82f, h * 0.36f)
            }
            drawPath(leftArc, color = Color(0x4D6AA5FF), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            drawPath(rightArc, color = Color(0x4DA77BFF), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))

            // Animated data packets along arcs
            fun quadPoint(p0: Offset, p1: Offset, p2: Offset, t: Float): Offset {
                val u = 1f - t
                return Offset(
                    u * u * p0.x + 2 * u * t * p1.x + t * t * p2.x,
                    u * u * p0.y + 2 * u * t * p1.y + t * t * p2.y
                )
            }
            val pt1 = quadPoint(Offset(w * 0.22f, h * 0.45f), Offset(w * 0.36f, h * 0.08f), Offset(w * 0.50f, h * 0.24f), orbT)
            val pt2 = quadPoint(Offset(w * 0.50f, h * 0.24f), Offset(w * 0.67f, h * 0.06f), Offset(w * 0.82f, h * 0.36f), (orbT + 0.45f) % 1f)
            drawCircle(ElectricBlue.copy(alpha = 0.45f), 8.dp.toPx(), pt1)
            drawCircle(Color.White, 3.5.dp.toPx(), pt1)
            drawCircle(GlowLavender.copy(alpha = 0.45f), 8.dp.toPx(), pt2)
            drawCircle(Color.White, 3.5.dp.toPx(), pt2)

            // Center desktop monitor
            val monW = w * 0.44f
            val monH = h * 0.58f
            val monLeft = (w - monW) / 2f
            val monTop = h * 0.16f + fy * 0.5f
            drawRoundRect(
                brush = AirLinkLogoGradient,
                topLeft = Offset(monLeft, monTop),
                size = Size(monW, monH),
                cornerRadius = CornerRadius(12.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xBBFFFFFF),
                topLeft = Offset(monLeft, monTop),
                size = Size(monW, monH),
                cornerRadius = CornerRadius(12.dp.toPx()),
                style = Stroke(width = 2.dp.toPx())
            )
            drawRect(color = Color(0xFF9EB5FF), topLeft = Offset(w * 0.47f, monTop + monH), size = Size(w * 0.06f, h * 0.10f))
            drawRoundRect(color = Color(0xFF7B93F5), topLeft = Offset(w * 0.40f, monTop + monH + h * 0.08f), size = Size(w * 0.20f, h * 0.05f), cornerRadius = CornerRadius(4.dp.toPx()))

            // Left laptop
            val lapW = w * 0.29f
            val lapH = h * 0.40f
            val lapTop = h * 0.38f - fy * 0.6f
            drawRoundRect(color = Color(0xFF233876), topLeft = Offset(w * 0.08f, lapTop), size = Size(lapW, lapH), cornerRadius = CornerRadius(9.dp.toPx()))
            drawRoundRect(color = Color(0xAA8BB4FF), topLeft = Offset(w * 0.08f, lapTop), size = Size(lapW, lapH), cornerRadius = CornerRadius(9.dp.toPx()), style = Stroke(width = 1.5.dp.toPx()))
            drawRoundRect(color = Color(0xFF7B93F5), topLeft = Offset(w * 0.05f, lapTop + lapH + 1.dp.toPx()), size = Size(lapW + w * 0.06f, h * 0.05f), cornerRadius = CornerRadius(4.dp.toPx()))

            // Right phone
            val phW = w * 0.16f
            val phH = h * 0.48f
            val phTop = h * 0.33f + fy * 0.8f
            drawRoundRect(color = Color(0xFF2D2574), topLeft = Offset(w * 0.74f, phTop), size = Size(phW, phH), cornerRadius = CornerRadius(10.dp.toPx()))
            drawRoundRect(color = Color(0xAAAE98FF), topLeft = Offset(w * 0.74f, phTop), size = Size(phW, phH), cornerRadius = CornerRadius(10.dp.toPx()), style = Stroke(width = 1.5.dp.toPx()))
        }
        PaperPlaneCanvasIcon(modifier = Modifier.size(34.dp).graphicsLayer { translationY = (floatY * 0.5f) * density }.padding(bottom = 8.dp))
    }
}

@Composable
fun SignalBars(rssi: Int?, modifier: Modifier = Modifier) {
    val activeBars = FormatUtils.rssiToBars(rssi)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(6.dp, 10.dp, 14.dp, 18.dp).forEachIndexed { idx, height ->
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(height)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (rssi == null || idx < activeBars) {
                            if (rssi == null) TextTertiary.copy(alpha = 0.5f) else SignalGreen
                        } else {
                            TextTertiary.copy(alpha = 0.3f)
                        }
                    )
            )
        }
    }
}

@Composable
fun FileTypeBadge(
    fileName: String,
    mimeType: String,
    modifier: Modifier = Modifier
) {
    val ext = fileName.substringAfterLast('.', "").lowercase()
    val (bg, label) = when {
        mimeType == "application/pdf" || ext == "pdf" -> BadgePdfRed to "PDF"
        mimeType.contains("word") || ext == "doc" || ext == "docx" -> BadgeDocBlue to "W"
        mimeType.contains("sheet") || mimeType.contains("excel") || ext == "xls" || ext == "xlsx" -> BadgeXlsGreen to "X"
        mimeType.contains("zip") || ext == "zip" || ext == "rar" || ext == "7z" -> BadgeZipAmber to "ZIP"
        mimeType.contains("android.package") || ext == "apk" -> BadgeApkPurple to "APK"
        mimeType.startsWith("audio/") -> BadgeAudioTeal to "MP3"
        mimeType.startsWith("video/") -> IndigoCore to "VID"
        else -> NavySurfaceHigh to (ext.uppercase().take(3).ifEmpty { "FILE" })
    }
    Box(
        modifier = modifier
            .shadow(6.dp, RoundedCornerShape(12.dp), ambientColor = bg.copy(alpha = 0.4f))
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    listOf(bg, bg.copy(alpha = 0.78f))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = if (label.length <= 2) 20.sp else 13.sp
            ),
            maxLines = 1
        )
    }
}

enum class BottomNavTab(
    val route: String,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
) {
    HOME("dashboard", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    TRANSFERS("transfer", "Transfers", Icons.Rounded.SwapVert, Icons.Outlined.SwapVert),
    DEVICES("discovery", "Devices", Icons.Rounded.Devices, Icons.Outlined.Devices),
    HISTORY("history", "History", Icons.Rounded.History, Icons.Outlined.History)
}

/**
 * Floating frosted bottom navigation dock featuring:
 * - A single morphing purple-to-electric-blue capsule that glides smoothly behind the active tab
 * - Internally-lit radial aura tracking the active tab position
 * - Luminous top rim indicator bar synced to the gliding pill
 * - Crisp filled vs outlined icon states with spring lift & bounce
 * - Optional real live dots for active transfers and discovered nearby devices
 */
@Composable
fun AirLinkBottomNav(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    hasActiveTransfer: Boolean = false,
    discoveredDeviceCount: Int = 0
) {
    val haptic = LocalHapticFeedback.current
    val tokens = AirLinkThemeTokens.current
    val hapticsEnabled = AirLinkThemeTokens.hapticsEnabled
    val reducedMotion = AirLinkThemeTokens.reducedMotion
    val tabs = BottomNavTab.entries
    val selectedIndex = tabs.indexOfFirst { tab ->
        currentRoute == tab.route ||
            (tab == BottomNavTab.TRANSFERS && currentRoute == "transfer_complete")
    }.coerceAtLeast(0)

    val glowTransition = rememberInfiniteTransition(label = "dockGlow")
    val rawGlowPulse by glowTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )
    val glowPulse = if (reducedMotion) 0.90f else rawGlowPulse

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(tokens.dockTopFade, tokens.dockBottomFade)
                )
            )
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = 22.dp,
                    shape = RoundedCornerShape(30.dp),
                    ambientColor = tokens.neumorphicDarkShadow,
                    spotColor = tokens.accentPrimary.copy(alpha = if (tokens.isDark) 0.42f else 0.25f)
                )
                .clip(RoundedCornerShape(30.dp))
                .background(tokens.dockBackground)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(tokens.surfaceBorderLight, tokens.surfaceBorderDark, tokens.surfaceBorderLight)
                    ),
                    shape = RoundedCornerShape(30.dp)
                )
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val tabWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "dockIndicatorOffset"
            )
            val indicatorCenterFraction by animateFloatAsState(
                targetValue = (selectedIndex + 0.5f) / tabs.size,
                animationSpec = spring(
                    dampingRatio = 0.76f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "dockAuraCenter"
            )

            // Ambient radial light bleeding inside the frosted glass dock behind the active tab
            Canvas(modifier = Modifier.fillMaxSize()) {
                val auraCenter = Offset(size.width * indicatorCenterFraction, size.height * 0.5f)
                val auraRadius = size.height * 1.45f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tokens.accentGlow.copy(alpha = (if (tokens.isDark) 0.34f else 0.16f) * glowPulse),
                            tokens.accentSecondary.copy(alpha = (if (tokens.isDark) 0.14f else 0.06f) * glowPulse),
                            Color.Transparent
                        ),
                        center = auraCenter,
                        radius = auraRadius
                    ),
                    center = auraCenter,
                    radius = auraRadius
                )
            }

            // Sliding glowing gradient capsule behind the active tab
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxSize()
                    .padding(horizontal = 2.dp)
                    .shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = tokens.accentPrimary.copy(alpha = 0.55f),
                        spotColor = tokens.accentGlow.copy(alpha = 0.55f)
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(tokens.pillActiveGradient)
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color(0x88FFFFFF), Color(0x22FFFFFF))
                        ),
                        shape = RoundedCornerShape(24.dp)
                    )
            ) {
                // Specular top sheen streak inside the sliding capsule
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 4.dp)
                        .width(26.dp)
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.65f))
                )
            }

            // Interactive tab items layer (minimum 48.dp touch target guaranteed via full 56.dp dock height)
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, tab ->
                    val selected = index == selectedIndex
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.12f else 0.96f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "tabScale_$index"
                    )
                    val iconLift by animateDpAsState(
                        targetValue = if (selected) (-1.5).dp else 0.dp,
                        animationSpec = spring(
                            dampingRatio = 0.68f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "tabLift_$index"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) Color.White else tokens.textSecondary,
                        animationSpec = tween(220),
                        label = "tabTint_$index"
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (selected) Color.White else tokens.textSecondary,
                        animationSpec = tween(220),
                        label = "tabLabel_$index"
                    )
                    val showLiveDot = (tab == BottomNavTab.TRANSFERS && hasActiveTransfer) ||
                        (tab == BottomNavTab.DEVICES && discoveredDeviceCount > 0)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(24.dp))
                            .testTag("bottom_nav_${tab.route}")
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = Color.White.copy(alpha = 0.22f)),
                                onClick = {
                                    if (hapticsEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onNavigate(tab.route)
                                }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier.offset(y = iconLift),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                contentDescription = tab.label,
                                tint = iconTint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            if (showLiveDot) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 5.dp, y = (-3).dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(tokens.statusSuccess)
                                        .border(1.dp, if (selected) tokens.accentPrimary else tokens.dockBackground, CircleShape)
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = if (selected) 11.sp else 10.5.sp,
                                letterSpacing = if (selected) 0.2.sp else 0.sp
                            ),
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

