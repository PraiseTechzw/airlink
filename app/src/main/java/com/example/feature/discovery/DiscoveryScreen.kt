package com.example.feature.discovery

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.core.designsystem.AirLinkBackground
import com.example.core.designsystem.AirLinkThemeTokens
import com.example.core.designsystem.AirLinkTopBar
import com.example.core.designsystem.ElectricBlue
import com.example.core.designsystem.GradientPillButton
import com.example.core.designsystem.NeumorphicCard
import com.example.core.designsystem.RadarCanvas
import com.example.core.designsystem.SecondaryPillButton
import com.example.core.designsystem.SignalBars
import com.example.core.permissions.PermissionManager
import com.example.domain.models.ConnectionState
import com.example.domain.models.DevicePlatform
import com.example.domain.models.DiscoveredDevice
import com.example.domain.models.HardwareCapabilities

@Composable
fun DiscoveryScreen(
    connectionState: ConnectionState,
    devices: List<DiscoveredDevice>,
    capabilities: HardwareCapabilities,
    statusMessage: String,
    darkTheme: Boolean,
    onBack: () -> Unit,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onRequestPermissions: () -> Unit,
    onDeviceSelected: (DiscoveredDevice) -> Unit,
    onOpenQrPairing: () -> Unit
) {
    val context = LocalContext.current
    val missingPerms = PermissionManager.missingDiscoveryPermissions(context)
    val isScanning = connectionState == ConnectionState.DISCOVERING || connectionState == ConnectionState.DEVICE_FOUND

    LaunchedEffect(Unit) {
        if (missingPerms.isEmpty()) {
            onStartDiscovery()
        }
    }

    val tokens = AirLinkThemeTokens.current
    AirLinkBackground(darkTheme = darkTheme) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AirLinkTopBar(
                title = "Send Files",
                onBack = onBack,
                trailing = {
                    Row {
                        IconButton(
                            onClick = onOpenQrPairing,
                            modifier = Modifier.testTag("discovery_qr_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = "Pair with QR",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(
                            onClick = {
                                if (isScanning) onStopDiscovery() else onStartDiscovery()
                            },
                            modifier = Modifier.testTag("discovery_toggle_scan_button")
                        ) {
                            Icon(
                                imageVector = if (isScanning) Icons.Rounded.Stop else Icons.Rounded.Refresh,
                                contentDescription = if (isScanning) "Stop discovery" else "Refresh discovery",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                RadarCanvas(
                    devices = devices,
                    isScanning = isScanning,
                    modifier = Modifier
                        .size(248.dp)
                        .padding(vertical = 4.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isScanning) {
                        com.example.core.designsystem.PulsingStatusDot(color = ElectricBlue, size = 7.dp)
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = if (isScanning) "Discovering nearby devices…" else connectionState.label,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Keep both devices open and nearby.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                    textAlign = TextAlign.Center
                )

                if (missingPerms.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    NeumorphicCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 16.dp,
                        containerColor = if (tokens.isDark) Color(0xFF282038) else tokens.statusWarning.copy(alpha = 0.12f),
                        borderColor = tokens.statusWarning.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = tokens.statusWarning)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Permissions needed",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    "${missingPerms.size} Bluetooth / Wi-Fi permission(s) missing.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary
                                )
                            }
                            Text(
                                text = "Grant",
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.statusWarning,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onRequestPermissions)
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Nearby Devices Panel
                NeumorphicCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    cornerRadius = 24.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Nearby Devices (${devices.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Refresh",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricBlue,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .testTag("discovery_refresh_button")
                                    .clickable(onClick = onStartDiscovery)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))

                        if (devices.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "No nearby AirLink devices detected yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = statusMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(14.dp))
                                // Honest, actionable hardware radio status pills
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    RadioStatusChip(
                                        icon = Icons.Rounded.Wifi,
                                        label = if (capabilities.localIpAddress != null) "LAN Ready" else "Enable Wi-Fi",
                                        active = capabilities.localIpAddress != null,
                                        onClick = {
                                            runCatching {
                                                val intent = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                                                    android.content.Intent(android.provider.Settings.Panel.ACTION_WIFI)
                                                } else {
                                                    android.content.Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)
                                                }
                                                context.startActivity(intent)
                                            }
                                        }
                                    )
                                    RadioStatusChip(
                                        icon = Icons.Rounded.Bluetooth,
                                        label = if (capabilities.bluetoothEnabled) "BLE On" else "Enable BT",
                                        active = capabilities.bluetoothEnabled,
                                        onClick = {
                                            runCatching {
                                                context.startActivity(android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
                                            }
                                        }
                                    )
                                }
                                Spacer(Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SecondaryPillButton(
                                        text = "Pair via QR",
                                        leadingIcon = Icons.Rounded.QrCode2,
                                        onClick = onOpenQrPairing,
                                        modifier = Modifier.weight(1f),
                                        testTag = "discovery_empty_qr_button"
                                    )
                                    GradientPillButton(
                                        text = "Scan Again",
                                        onClick = onStartDiscovery,
                                        modifier = Modifier.weight(1f),
                                        testTag = "discovery_empty_scan_button"
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(devices, key = { it.id }) { device ->
                                    DeviceRow(device = device, onClick = { onDeviceSelected(device) })
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun DeviceRow(device: DiscoveredDevice, onClick: () -> Unit) {
    val tokens = com.example.core.designsystem.AirLinkThemeTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.surfaceElevated)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .testTag("discovered_device_${device.id}")
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.iconBadgeBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (device.platform == DevicePlatform.WINDOWS || device.platform == DevicePlatform.LINUX) {
                    Icons.Rounded.Computer
                } else {
                    Icons.Rounded.Smartphone
                },
                contentDescription = device.platform.label,
                tint = tokens.iconTintMuted,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (device.isTrusted) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Trusted",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.statusSuccess
                    )
                }
            }
            val transportLabel = device.primaryTransport.displayName
            val meta = listOfNotNull(
                device.platform.label,
                transportLabel,
                device.ipAddress
            ).joinToString(" • ")
            Text(
                text = meta,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        SignalBars(rssi = device.rssi)
    }
}

@Composable
private fun RadioStatusChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit = {}
) {
    val tokens = com.example.core.designsystem.AirLinkThemeTokens.current
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) tokens.statusSuccess.copy(alpha = 0.14f) else tokens.surfaceElevated)
            .border(1.dp, if (active) tokens.statusSuccess.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (active) tokens.statusSuccess else tokens.textSecondary, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) tokens.statusSuccess else tokens.textSecondary
        )
    }
}
