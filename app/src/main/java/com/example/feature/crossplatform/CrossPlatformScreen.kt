package com.example.feature.crossplatform

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.core.designsystem.AirLinkBackground
import com.example.core.designsystem.AirLinkThemeTokens
import com.example.core.designsystem.AirLinkTopBar
import com.example.core.designsystem.CrossPlatformHeroArt
import com.example.core.designsystem.ElectricBlue
import com.example.core.designsystem.GradientPillButton
import com.example.core.designsystem.JetBrainsMono
import com.example.core.designsystem.NeumorphicCard
import com.example.core.designsystem.SecondaryPillButton
import com.example.core.qr.QrCodeEngine
import com.example.domain.models.WebShareSession

@Composable
fun CrossPlatformScreen(
    webShareSession: WebShareSession,
    selectedFileCount: Int,
    darkTheme: Boolean,
    onBack: () -> Unit,
    onOpenAndroidDiscovery: () -> Unit,
    onStartWebShare: () -> Unit,
    onStopWebShare: () -> Unit,
    onSelectFilesForWebShare: () -> Unit,
    onInviteViaQr: () -> Unit = {},
    onShareAppApk: () -> Unit = {}
) {
    val qrBitmap: Bitmap? = remember(webShareSession.url) {
        webShareSession.url?.let { runCatching { QrCodeEngine.generateQrBitmap(it, 512) }.getOrNull() }
    }

    val tokens = AirLinkThemeTokens.current
    AirLinkBackground(darkTheme = darkTheme) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AirLinkTopBar(title = "Share Across Devices", onBack = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CrossPlatformHeroArt(modifier = Modifier.fillMaxWidth().height(150.dp))
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "More than Android",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Share files between Android, Windows, Linux, macOS, and iOS via native peer-to-peer or authenticated Web Share.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(20.dp))

                // 2x2 Platform Grid with authentic brand/OS vector logos + honest status badges
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PlatformCard(
                        iconContent = { com.example.core.designsystem.WindowsLogoIcon(modifier = Modifier.size(34.dp)) },
                        title = "Windows",
                        subtitle = "PC & Laptop",
                        badge = "Web Share Ready",
                        badgeColor = ElectricBlue,
                        modifier = Modifier.weight(1f),
                        onClick = onStartWebShare
                    )
                    PlatformCard(
                        iconContent = { com.example.core.designsystem.LinuxLogoIcon(modifier = Modifier.size(38.dp)) },
                        title = "Linux",
                        subtitle = "Ubuntu, Mint, etc.",
                        badge = "Web Share Ready",
                        badgeColor = ElectricBlue,
                        modifier = Modifier.weight(1f),
                        onClick = onStartWebShare
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PlatformCard(
                        iconContent = { com.example.core.designsystem.WebGlobeIcon(modifier = Modifier.size(36.dp)) },
                        title = "Web Share",
                        subtitle = "Receive in browser",
                        badge = "Active Now",
                        badgeColor = tokens.statusSuccess,
                        modifier = Modifier.weight(1f),
                        onClick = onStartWebShare
                    )
                    PlatformCard(
                        iconContent = { com.example.core.designsystem.AndroidBotIcon(modifier = Modifier.size(36.dp)) },
                        title = "Android",
                        subtitle = "Phones & Tablets",
                        badge = "Active Now",
                        badgeColor = tokens.statusSuccess,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenAndroidDiscovery
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PlatformCard(
                        iconContent = { Icon(Icons.Rounded.LaptopMac, contentDescription = "macOS", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(34.dp)) },
                        title = "macOS",
                        subtitle = "Browser & Protocol v1",
                        badge = "Via Web Share",
                        badgeColor = tokens.statusWarning,
                        modifier = Modifier.weight(1f),
                        onClick = onStartWebShare
                    )
                    PlatformCard(
                        iconContent = { Icon(Icons.Rounded.PhoneIphone, contentDescription = "iOS", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(34.dp)) },
                        title = "iOS",
                        subtitle = "No AirDrop bypass",
                        badge = "Via Web Share",
                        badgeColor = tokens.statusWarning,
                        modifier = Modifier.weight(1f),
                        onClick = onStartWebShare
                    )
                }

                Spacer(Modifier.height(20.dp))

                // Real embedded authenticated Web Share server card
                NeumorphicCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val clipboard = LocalClipboardManager.current
                        val scope = rememberCoroutineScope()
                        var copied by remember { mutableStateOf(false) }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (webShareSession.isRunning) {
                                com.example.core.designsystem.PulsingStatusDot(color = tokens.statusSuccess, size = 7.dp)
                                Spacer(Modifier.size(4.dp))
                            }
                            Text(
                                text = if (webShareSession.isRunning) "Web Share Server LIVE" else "Authenticated Local Web Share",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (webShareSession.isRunning) tokens.statusSuccess else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        if (webShareSession.isRunning && webShareSession.url != null) {
                            Text(
                                text = "Open this private URL on any computer or phone on the same Wi-Fi:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(10.dp))
                            if (qrBitmap != null) {
                                Box(
                                    modifier = Modifier
                                        .size(180.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color.White)
                                        .padding(10.dp)
                                ) {
                                    Image(
                                        bitmap = qrBitmap.asImageBitmap(),
                                        contentDescription = "Web Share URL QR code",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = webShareSession.url,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                                color = ElectricBlue,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${webShareSession.sharedFileCount} file(s) shared • ${webShareSession.connectedClients} browser view(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SecondaryPillButton(
                                    text = if (copied) "Copied!" else "Copy URL",
                                    leadingIcon = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                    onClick = {
                                        clipboard.setText(AnnotatedString(webShareSession.url))
                                        copied = true
                                        scope.launch {
                                            delay(1800L)
                                            copied = false
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "cross_platform_copy_url"
                                )
                                SecondaryPillButton(
                                    text = "Stop",
                                    onClick = onStopWebShare,
                                    modifier = Modifier.weight(1f),
                                    testTag = "cross_platform_stop_web_share"
                                )
                            }
                        } else {
                            Text(
                                text = webShareSession.error
                                    ?: "$selectedFileCount file(s) queued. Starts a real token-protected local HTTP server over Wi-Fi with zero cloud upload.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (webShareSession.error != null) tokens.statusWarning else tokens.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SecondaryPillButton(
                                    text = "Pick Files",
                                    onClick = onSelectFilesForWebShare,
                                    modifier = Modifier.weight(1f),
                                    testTag = "cross_platform_pick_files"
                                )
                                GradientPillButton(
                                    text = "Start Server",
                                    onClick = onStartWebShare,
                                    modifier = Modifier.weight(1f),
                                    testTag = "cross_platform_start_web_share"
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))

                // Fast Offline Invite & APK Installer card
                NeumorphicCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Invite & Install AirLink Fast",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Let friends install AirLink straight from your phone over Wi-Fi — zero mobile data or app store wait.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SecondaryPillButton(
                                text = "Share APK",
                                onClick = onShareAppApk,
                                modifier = Modifier.weight(1f),
                                testTag = "cross_platform_share_apk"
                            )
                            GradientPillButton(
                                text = "QR Install",
                                onClick = onInviteViaQr,
                                modifier = Modifier.weight(1f),
                                testTag = "cross_platform_invite_qr"
                            )
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun PlatformCard(
    iconContent: @Composable () -> Unit,
    title: String,
    subtitle: String,
    badge: String,
    badgeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    NeumorphicCard(
        modifier = modifier,
        cornerRadius = 20.dp,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                iconContent()
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(badgeColor.copy(alpha = 0.14f))
                    .border(1.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(badge, style = MaterialTheme.typography.labelSmall, color = badgeColor)
            }
        }
    }
}
