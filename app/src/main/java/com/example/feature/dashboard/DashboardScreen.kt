package com.example.feature.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.common.FormatUtils
import com.example.core.designsystem.AirLinkBackground
import com.example.core.designsystem.AirLinkBottomNav
import com.example.core.designsystem.AirLinkLogoBadge
import com.example.core.designsystem.AirLinkThemeTokens
import com.example.core.designsystem.AirLinkTileActiveGradient
import com.example.core.designsystem.ElectricBlue
import com.example.core.designsystem.IndigoCore
import com.example.core.designsystem.NeumorphicCard
import com.example.core.designsystem.PaperPlaneCanvasIcon
import com.example.core.designsystem.PulsingStatusDot
import com.example.core.designsystem.RoyalViolet
import com.example.core.designsystem.SignalGreen
import com.example.domain.models.HardwareCapabilities
import com.example.domain.models.TransferDirection
import com.example.domain.models.TransferHistoryItem
import com.example.domain.models.TransferStatus
import com.example.domain.models.UserSettings

@Composable
fun DashboardScreen(
    settings: UserSettings,
    capabilities: HardwareCapabilities,
    statusMessage: String,
    hasIncomingAlert: Boolean,
    recentTransfer: TransferHistoryItem? = null,
    hasActiveTransfer: Boolean = false,
    discoveredDeviceCount: Int = 0,
    onSendFiles: () -> Unit,
    onReceiveFiles: () -> Unit,
    onShareApps: () -> Unit,
    onShareFolder: () -> Unit,
    onToggleNearbySharing: (Boolean) -> Unit,
    onOpenQrPairing: () -> Unit,
    onOpenCrossPlatform: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAlerts: () -> Unit,
    onNavigateBottom: (String) -> Unit
) {
    val tokens = AirLinkThemeTokens.current
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    AirLinkBackground(darkTheme = settings.darkTheme) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Refined Branded Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("dashboard_menu_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(tokens.surface)
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(listOf(tokens.surfaceBorderLight, tokens.surfaceBorderDark)),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Open settings menu",
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    AirLinkLogoBadge(size = 28.dp, floating = false)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = tokens.textPrimary
                    )
                }

                IconButton(
                    onClick = onOpenAlerts,
                    modifier = Modifier.testTag("dashboard_notifications_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        RoyalViolet.copy(alpha = if (tokens.isDark) 0.34f else 0.16f),
                                        IndigoCore.copy(alpha = if (tokens.isDark) 0.24f else 0.10f)
                                    )
                                )
                            )
                            .border(
                                1.dp,
                                RoyalViolet.copy(alpha = if (tokens.isDark) 0.55f else 0.32f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = stringResource(R.string.cd_notifications),
                            tint = if (tokens.isDark) Color.White else tokens.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        if (hasIncomingAlert) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(tokens.statusSuccess)
                                    .border(1.5.dp, tokens.bgMid, CircleShape)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                Spacer(Modifier.height(6.dp))

                // Greeting + live hardware readiness chip
                AnimatedVisibility(
                    visible = entered,
                    enter = fadeIn(tween(260)) + slideInVertically(tween(280, easing = FastOutSlowInEasing)) { -18 }
                ) {
                    Column {
                        val greeting = FormatUtils.greetingForCurrentHour()
                        Text(
                            text = "$greeting, ${settings.deviceName.substringBefore(" ").take(18)}",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(8.dp))
                        val isOnlineReady = capabilities.localIpAddress != null || capabilities.bluetoothEnabled
                        val pillText = when {
                            discoveredDeviceCount > 0 -> "$discoveredDeviceCount nearby device${if (discoveredDeviceCount == 1) "" else "s"} found"
                            capabilities.localIpAddress != null -> "Ready • Wi-Fi ${capabilities.localIpAddress}"
                            capabilities.wifiDirectSupported && capabilities.bluetoothEnabled -> "Ready • Wi-Fi Direct & BLE"
                            capabilities.bluetoothEnabled -> "BLE Ready • Turn on Wi-Fi for speed"
                            else -> "Enable Wi-Fi or Bluetooth to share"
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isOnlineReady) tokens.statusSuccess.copy(alpha = if (tokens.isDark) 0.14f else 0.11f)
                                    else tokens.surfaceElevated
                                )
                                .border(
                                    1.dp,
                                    if (isOnlineReady) tokens.statusSuccess.copy(alpha = 0.35f)
                                    else MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable(onClick = onSendFiles)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PulsingStatusDot(
                                color = if (isOnlineReady) tokens.statusSuccess else tokens.statusWarning,
                                size = 7.dp
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = pillText,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = if (isOnlineReady) tokens.statusSuccess else tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))

                // 2x2 Action Bento Grid with staggered entry
                AnimatedVisibility(
                    visible = entered,
                    enter = fadeIn(tween(300, delayMillis = 50)) + slideInVertically(tween(320, delayMillis = 50, easing = FastOutSlowInEasing)) { 26 }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            HeroSendTile(
                                title = stringResource(R.string.action_send_files),
                                subtitle = if (discoveredDeviceCount > 0) "$discoveredDeviceCount ready nearby" else "Tap to scan nearby",
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.02f),
                                onClick = onSendFiles
                            )
                            ActionTileCard(
                                title = stringResource(R.string.action_receive_files),
                                subtitle = "Show QR code",
                                icon = Icons.Rounded.Download,
                                accentTint = ElectricBlue,
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.02f),
                                testTag = "dashboard_receive_files_card",
                                onClick = onReceiveFiles
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ActionTileCard(
                                title = stringResource(R.string.action_share_apps),
                                subtitle = "Installed APKs",
                                icon = Icons.Outlined.Inventory2,
                                accentTint = RoyalViolet,
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.02f),
                                testTag = "dashboard_share_apps_card",
                                onClick = onShareApps
                            )
                            ActionTileCard(
                                title = stringResource(R.string.action_share_folder),
                                subtitle = "Pick directory",
                                icon = Icons.Outlined.Folder,
                                accentTint = IndigoCore,
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.02f),
                                testTag = "dashboard_share_folder_card",
                                onClick = onShareFolder
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Nearby Sharing toggle card + Quick Launch row
                AnimatedVisibility(
                    visible = entered,
                    enter = fadeIn(tween(300, delayMillis = 120)) + slideInVertically(tween(320, delayMillis = 120, easing = FastOutSlowInEasing)) { 24 }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        NearbySharingCard(
                            enabled = settings.nearbySharingEnabled,
                            localIp = capabilities.localIpAddress,
                            onToggle = onToggleNearbySharing
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickChipButton(
                                icon = Icons.Rounded.QrCode2,
                                label = "QR Pair",
                                accent = RoyalViolet,
                                modifier = Modifier.weight(1f),
                                testTag = "dashboard_qr_shortcut",
                                onClick = onOpenQrPairing
                            )
                            QuickChipButton(
                                icon = Icons.Rounded.Share,
                                label = "Web Share",
                                accent = ElectricBlue,
                                modifier = Modifier.weight(1f),
                                testTag = "dashboard_cross_platform_shortcut",
                                onClick = onOpenCrossPlatform
                            )
                            QuickChipButton(
                                icon = Icons.Rounded.Settings,
                                label = "Settings",
                                accent = IndigoCore,
                                modifier = Modifier.weight(1f),
                                testTag = "dashboard_settings_shortcut",
                                onClick = onOpenSettings
                            )
                        }

                        // Real last transfer teaser card (only rendered when real Room history exists)
                        if (recentTransfer != null) {
                            RecentTransferTeaserCard(
                                record = recentTransfer,
                                onClick = { onNavigateBottom("history") }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                if (statusMessage.isNotBlank()) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
            }

            AirLinkBottomNav(
                currentRoute = "dashboard",
                onNavigate = onNavigateBottom,
                hasActiveTransfer = hasActiveTransfer,
                discoveredDeviceCount = discoveredDeviceCount
            )
        }
    }
}

@Composable
private fun HeroSendTile(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "heroScale"
    )
    val tilt by animateFloatAsState(
        targetValue = if (pressed) 5f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "heroTilt"
    )
    val infinite = rememberInfiniteTransition(label = "heroFx")
    val shimmerX by infinite.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing, delayMillis = 900),
            repeatMode = RepeatMode.Restart
        ),
        label = "heroShimmerX"
    )
    val ringPulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "heroRingPulse"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationX = tilt
                cameraDistance = 12f * density.density
            }
            .shadow(
                elevation = if (pressed) 10.dp else 24.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = IndigoCore.copy(alpha = 0.72f),
                spotColor = RoyalViolet.copy(alpha = 0.78f)
            )
            .clip(RoundedCornerShape(26.dp))
            .background(AirLinkTileActiveGradient)
            .drawWithContent {
                // Subtle decorative concentric signal rings from top-right
                val origin = Offset(size.width * 0.88f, size.height * 0.14f)
                val r1 = size.width * (0.28f + ringPulse * 0.55f)
                val r2 = size.width * 0.42f
                drawCircle(
                    color = Color.White.copy(alpha = (1f - ringPulse) * 0.22f),
                    radius = r1,
                    center = origin,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = r2,
                    center = origin,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawContent()
                val sx = size.width * shimmerX
                val bw = size.width * 0.34f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color(0x38FFFFFF), Color.Transparent),
                        start = Offset(sx - bw, 0f),
                        end = Offset(sx + bw, size.height)
                    )
                )
            }
            .border(
                1.4.dp,
                Brush.linearGradient(listOf(Color(0xAAFFFFFF), Color(0x28FFFFFF))),
                RoundedCornerShape(26.dp)
            )
            .testTag("dashboard_send_files_card")
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = Color.White.copy(alpha = 0.3f)),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.20f))
                        .border(1.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    PaperPlaneCanvasIcon(modifier = Modifier.size(30.dp))
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.84f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ActionTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentTint: Color,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    val tokens = AirLinkThemeTokens.current
    NeumorphicCard(
        modifier = modifier,
        cornerRadius = 26.dp,
        containerColor = tokens.surface,
        borderColor = MaterialTheme.colorScheme.outline,
        onClick = onClick,
        testTag = testTag
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accentTint.copy(alpha = if (tokens.isDark) 0.28f else 0.16f),
                                accentTint.copy(alpha = if (tokens.isDark) 0.12f else 0.08f)
                            )
                        )
                    )
                    .border(
                        1.dp,
                        accentTint.copy(alpha = if (tokens.isDark) 0.42f else 0.25f),
                        RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (tokens.isDark) Color.White else accentTint,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.5.sp
                    ),
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun NearbySharingCard(
    enabled: Boolean,
    localIp: String?,
    onToggle: (Boolean) -> Unit
) {
    val tokens = AirLinkThemeTokens.current
    val pulseTransition = rememberInfiniteTransition(label = "nearbyHalo")
    val haloScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "haloScale"
    )
    val haloAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "haloAlpha"
    )

    NeumorphicCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        testTag = "dashboard_nearby_toggle_card"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(46.dp),
                contentAlignment = Alignment.Center
            ) {
                if (enabled) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = SignalGreen.copy(alpha = haloAlpha * 0.65f),
                            radius = (size.minDimension / 2f) * haloScale
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (enabled) tokens.accentPrimary.copy(alpha = if (tokens.isDark) 0.30f else 0.16f)
                            else tokens.surfaceElevated
                        )
                        .border(
                            1.dp,
                            if (enabled) tokens.accentSecondary.copy(alpha = 0.4f) else Color.Transparent,
                            RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiTethering,
                        contentDescription = null,
                        tint = if (enabled) {
                            if (tokens.isDark) Color.White else tokens.accentPrimary
                        } else tokens.textSecondary,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.nearby_sharing),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textPrimary
                    )
                    if (enabled) {
                        Spacer(Modifier.width(7.dp))
                        PulsingStatusDot(color = tokens.statusSuccess, size = 6.dp)
                    }
                }
                Text(
                    text = if (enabled) {
                        localIp?.let { "Discoverable • LAN $it" }
                            ?: stringResource(R.string.make_discoverable)
                    } else {
                        "Hidden from nearby devices"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("dashboard_nearby_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = tokens.accentGlow,
                    uncheckedThumbColor = tokens.textSecondary,
                    uncheckedTrackColor = tokens.surfaceElevated
                )
            )
        }
    }
}

@Composable
private fun QuickChipButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    val tokens = AirLinkThemeTokens.current
    NeumorphicCard(
        modifier = modifier.height(58.dp),
        cornerRadius = 18.dp,
        containerColor = tokens.surface,
        borderColor = MaterialTheme.colorScheme.outline,
        onClick = onClick,
        testTag = testTag
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = if (tokens.isDark) 0.24f else 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (tokens.isDark) Color.White.copy(alpha = 0.92f) else accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentTransferTeaserCard(
    record: TransferHistoryItem,
    onClick: () -> Unit
) {
    val tokens = AirLinkThemeTokens.current
    val isOk = record.status == TransferStatus.COMPLETED
    val prefix = if (record.direction == TransferDirection.SENT) "Sent to" else "Received from"

    NeumorphicCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        onClick = onClick,
        testTag = "dashboard_recent_transfer_card"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isOk) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = record.status.name,
                tint = if (isOk) tokens.statusSuccess else tokens.statusDanger,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$prefix ${record.peerName}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${record.fileCount} file${if (record.fileCount == 1) "" else "s"} • ${FormatUtils.formatBytes(record.totalBytes)} • ${FormatUtils.formatTime(record.timestampMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open history",
                tint = tokens.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
