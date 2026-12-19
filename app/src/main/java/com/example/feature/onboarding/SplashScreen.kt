package com.example.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.designsystem.AirLinkBackground
import com.example.core.designsystem.AirLinkLogoBadge
import com.example.core.designsystem.AirLinkPillActiveGradient
import com.example.core.designsystem.AirLinkThemeTokens
import com.example.core.designsystem.AndroidBotIcon
import com.example.core.designsystem.ElectricBlue
import com.example.core.designsystem.GradientPillButton
import com.example.core.designsystem.LinuxLogoIcon
import com.example.core.designsystem.LocalAirLinkReducedMotion
import com.example.core.designsystem.PulsingStatusDot
import com.example.core.designsystem.RoyalViolet
import com.example.core.designsystem.SignalGreen
import com.example.core.designsystem.WebGlobeIcon
import com.example.core.designsystem.WindowsLogoIcon
import com.example.domain.models.HardwareCapabilities
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@Composable
fun SplashScreen(
    capabilities: HardwareCapabilities,
    darkTheme: Boolean,
    onGetStarted: () -> Unit
) {
    val reducedMotion = LocalAirLinkReducedMotion.current
    var showSplashIntro by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(if (reducedMotion) 450L else 1900L)
        showSplashIntro = false
    }

    AirLinkBackground(showSplashWaves = true, darkTheme = darkTheme) {
        AnimatedContent(
            targetState = showSplashIntro,
            transitionSpec = {
                (fadeIn(tween(520, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.96f, animationSpec = tween(520, easing = FastOutSlowInEasing)))
                    .togetherWith(fadeOut(tween(340, easing = FastOutSlowInEasing)))
            },
            label = "splashToWelcome"
        ) { isIntro ->
            if (isIntro) {
                AnimatedSplashIntro(
                    reducedMotion = reducedMotion,
                    onSkipIntro = { showSplashIntro = false }
                )
            } else {
                WelcomeCarouselContent(
                    capabilities = capabilities,
                    onGetStarted = onGetStarted
                )
            }
        }
    }
}

@Composable
private fun AnimatedSplashIntro(
    reducedMotion: Boolean,
    onSkipIntro: () -> Unit
) {
    val tokens = AirLinkThemeTokens.current
    val logoScale = remember { Animatable(if (reducedMotion) 1f else 0.48f) }
    val logoAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val titleAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val tracking = remember { Animatable(if (reducedMotion) 0.5f else 8f) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            launch { logoAlpha.animateTo(1f, tween(380)) }
            launch {
                logoScale.animateTo(
                    1f,
                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
                )
            }
            delay(260L)
            launch { titleAlpha.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }
            launch { tracking.animateTo(0.5f, tween(680, easing = FastOutSlowInEasing)) }
        }
    }

    val infinite = rememberInfiniteTransition(label = "introPulse")
    val ringPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label = "introRings"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSkipIntro
            ),
        contentAlignment = Alignment.Center
    ) {
        // Expanding concentric energy waves
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.46f)
            val baseR = size.minDimension * 0.14f
            val maxSpread = size.minDimension * 0.48f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        RoyalViolet.copy(alpha = 0.40f),
                        ElectricBlue.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxSpread * 0.95f
                ),
                radius = maxSpread * 0.95f,
                center = center
            )

            if (!reducedMotion) {
                repeat(3) { i ->
                    val p = (ringPhase + i / 3f) % 1f
                    val r = baseR + p * maxSpread
                    val a = (1f - p).coerceIn(0f, 1f) * 0.52f
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(
                                ElectricBlue.copy(alpha = a),
                                RoyalViolet.copy(alpha = a),
                                ElectricBlue.copy(alpha = a)
                            ),
                            center = center
                        ),
                        radius = r,
                        center = center,
                        style = Stroke(width = (2.4f - p * 1.4f).dp.toPx())
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .graphicsLayer { translationY = (-18).dp.toPx() },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.graphicsLayer {
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                    alpha = logoAlpha.value
                }
            ) {
                AirLinkLogoBadge(size = 112.dp, floating = !reducedMotion)
            }
            Spacer(Modifier.height(28.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = tracking.value.sp
                ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.graphicsLayer { alpha = titleAlpha.value }
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.textSecondary,
                modifier = Modifier.graphicsLayer { alpha = titleAlpha.value }
            )
        }
    }
}

@Composable
private fun WelcomeCarouselContent(
    capabilities: HardwareCapabilities,
    onGetStarted: () -> Unit
) {
    val tokens = AirLinkThemeTokens.current
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Minimal top chrome with Skip affordance
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = if (pagerState.currentPage == 0) 0f else 1f
                }
            ) {
                AirLinkLogoBadge(size = 28.dp, floating = false)
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            if (pagerState.currentPage < 2) {
                TextButton(
                    onClick = onGetStarted,
                    modifier = Modifier.testTag("welcome_skip_button")
                ) {
                    Text(
                        text = stringResource(R.string.cta_skip),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textSecondary
                    )
                }
            } else {
                Spacer(Modifier.size(48.dp))
            }
        }

        // 3-page parallax welcome pager
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
            val parallaxShift = pageOffset * 48f
            val contentAlpha = (1f - pageOffset.absoluteValue * 0.55f).coerceIn(0.35f, 1f)
            val artScale = (1f - pageOffset.absoluteValue * 0.14f).coerceIn(0.84f, 1f)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 26.dp, vertical = 6.dp)
                    .widthIn(max = 520.dp)
                    .graphicsLayer { alpha = contentAlpha },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.graphicsLayer {
                        translationX = -parallaxShift
                        scaleX = artScale
                        scaleY = artScale
                    },
                    contentAlignment = Alignment.Center
                ) {
                    when (page) {
                        0 -> NearbyRadarHeroArtwork()
                        1 -> CrossPlatformConstellationArtwork()
                        else -> EncryptedShieldHeroArtwork()
                    }
                }

                Spacer(Modifier.height(16.dp))

                when (page) {
                    0 -> WelcomePageIdentity(capabilities = capabilities)
                    1 -> WelcomePageCrossPlatform()
                    else -> WelcomePageSecurity()
                }
            }
        }

        // Bottom dock: morphing indicator + primary CTA
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 28.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MorphingPageIndicator(
                pageCount = 3,
                currentPage = pagerState.currentPage,
                onDotClick = { target ->
                    scope.launch { pagerState.animateScrollToPage(target) }
                }
            )
            Spacer(Modifier.height(20.dp))
            if (pagerState.currentPage < 2) {
                GradientPillButton(
                    text = stringResource(R.string.cta_continue),
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    },
                    showArrow = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "welcome_continue_button"
                )
            } else {
                GradientPillButton(
                    text = stringResource(R.string.cta_get_started),
                    onClick = onGetStarted,
                    showArrow = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "splash_get_started_button"
                )
            }
        }
    }
}

@Composable
private fun WelcomePageIdentity(capabilities: HardwareCapabilities) {
    val tokens = AirLinkThemeTokens.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.tagline),
            style = MaterialTheme.typography.bodyLarge,
            color = tokens.textSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))

        // 4 authentic platform marks
        Row(
            horizontalArrangement = Arrangement.spacedBy(22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val iconTint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.9f)
            AndroidBotIcon(modifier = Modifier.size(24.dp), tint = iconTint)
            WindowsLogoIcon(modifier = Modifier.size(21.dp), tint = iconTint)
            LinuxLogoIcon(
                modifier = Modifier.size(24.dp),
                bodyColor = iconTint,
                bellyColor = MaterialTheme.colorScheme.background,
                accentColor = ElectricBlue
            )
            WebGlobeIcon(modifier = Modifier.size(23.dp), tint = iconTint)
        }
        Spacer(Modifier.height(22.dp))

        Column(
            modifier = Modifier.fillMaxWidth(0.92f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WelcomeFeaturePill(Icons.Rounded.Check, stringResource(R.string.badge_fast_offline), ElectricBlue)
            WelcomeFeaturePill(Icons.Rounded.Check, stringResource(R.string.badge_cross_platform), RoyalViolet)
            WelcomeFeaturePill(Icons.Rounded.Check, stringResource(R.string.badge_secure_encrypted), SignalGreen)
        }

        Spacer(Modifier.height(16.dp))
        val readyRadios = buildList {
            if (capabilities.wifiDirectSupported) add("Wi-Fi Direct")
            if (capabilities.bleScanSupported) add("BLE")
            if (capabilities.localIpAddress != null) add("LAN")
            if (capabilities.keystoreAvailable) add("Keystore")
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(tokens.surface.copy(alpha = 0.72f))
                .border(1.dp, tokens.surfaceBorderLight.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            PulsingStatusDot(
                color = if (readyRadios.isNotEmpty()) tokens.statusSuccess else ElectricBlue,
                size = 7.dp
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (readyRadios.isNotEmpty()) {
                    "Ready: ${readyRadios.joinToString(" • ")}"
                } else {
                    "Android ${capabilities.androidVersion} • Enable Wi-Fi/BT next"
                },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = if (readyRadios.isNotEmpty()) tokens.statusSuccess else tokens.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun WelcomePageCrossPlatform() {
    val tokens = AirLinkThemeTokens.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.welcome_page2_title),
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 32.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.welcome_page2_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(22.dp))
        Column(
            modifier = Modifier.fillMaxWidth(0.95f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WelcomeFeaturePill(Icons.Rounded.HighQuality, stringResource(R.string.welcome_bullet_lossless), ElectricBlue)
            WelcomeFeaturePill(Icons.Rounded.Apps, stringResource(R.string.welcome_bullet_media), RoyalViolet)
            WelcomeFeaturePill(Icons.Rounded.Language, stringResource(R.string.welcome_bullet_web), SignalGreen)
        }
    }
}

@Composable
private fun WelcomePageSecurity() {
    val tokens = AirLinkThemeTokens.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.welcome_page3_title),
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 32.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.welcome_page3_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(22.dp))
        Column(
            modifier = Modifier.fillMaxWidth(0.95f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WelcomeFeaturePill(Icons.Rounded.Lock, stringResource(R.string.welcome_bullet_e2e), SignalGreen)
            WelcomeFeaturePill(Icons.Rounded.Speed, stringResource(R.string.welcome_bullet_sha), ElectricBlue)
            WelcomeFeaturePill(Icons.Rounded.VerifiedUser, stringResource(R.string.welcome_bullet_privacy), RoyalViolet)
        }
    }
}

@Composable
private fun WelcomeFeaturePill(
    icon: ImageVector,
    label: String,
    accent: Color
) {
    val tokens = AirLinkThemeTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.surface.copy(alpha = 0.86f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = tokens.textPrimary
        )
    }
}

@Composable
private fun MorphingPageIndicator(
    pageCount: Int,
    currentPage: Int,
    onDotClick: (Int) -> Unit
) {
    val tokens = AirLinkThemeTokens.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val selected = index == currentPage
            val width by animateDpAsState(
                targetValue = if (selected) 28.dp else 8.dp,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                label = "indicatorWidth"
            )
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(
                        if (selected) AirLinkPillActiveGradient
                        else Brush.horizontalGradient(
                            listOf(tokens.textSecondary.copy(alpha = 0.35f), tokens.textSecondary.copy(alpha = 0.35f))
                        )
                    )
                    .clickable { onDotClick(index) }
            )
        }
    }
}
