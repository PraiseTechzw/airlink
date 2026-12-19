package com.example.feature.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.common.FormatUtils
import com.example.core.database.DiagnosticLogEntity
import com.example.core.database.TrustedDeviceEntity
import com.example.core.designsystem.AirLinkBackground
import com.example.core.designsystem.AirLinkThemeTokens
import com.example.core.designsystem.AirLinkTopBar
import com.example.core.designsystem.JetBrainsMono
import com.example.core.designsystem.NeumorphicCard
import com.example.core.permissions.PermissionManager
import com.example.domain.models.HardwareCapabilities
import com.example.domain.models.UserSettings
import com.example.domain.models.VisibilityMode

@Composable
fun SettingsScreen(
    settings: UserSettings,
    capabilities: HardwareCapabilities,
    trustedDevices: List<TrustedDeviceEntity>,
    logs: List<DiagnosticLogEntity>,
    onBack: () -> Unit,
    onUpdateDeviceName: (String) -> Unit,
    onUpdateVisibility: (VisibilityMode) -> Unit,
    onUpdateAutoReceive: (Boolean) -> Unit,
    onUpdateEncryption: (Boolean) -> Unit,
    onUpdateSaveLocation: (String?, String) -> Unit,
    onUpdateTransportPrefs: (Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    onUpdateDarkTheme: (Boolean) -> Unit,
    onUpdateHapticFeedback: (Boolean) -> Unit = {},
    onUpdateReducedMotion: (Boolean) -> Unit = {},
    onOpenTestLab: () -> Unit = {},
    onInviteFriends: () -> Unit = {},
    onShareAirLinkApk: () -> Unit = {},
    onRemoveTrusted: (String) -> Unit,
    onClearLogs: () -> Unit
) {
    val context = LocalContext.current
    var showNameDialog by remember { mutableStateOf(false) }
    var showVisibilityDialog by remember { mutableStateOf(false) }
    var showTransportsDialog by remember { mutableStateOf(false) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var showTrustedDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            val label = uri.lastPathSegment?.substringAfter(':') ?: "Custom Folder"
            onUpdateSaveLocation(uri.toString(), label)
        }
    }

    AirLinkBackground(darkTheme = settings.darkTheme) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AirLinkTopBar(title = "Settings", onBack = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsSectionLabel("DEVICE & DISCOVERY")
                SettingsRowCard(
                    icon = Icons.Rounded.Smartphone,
                    title = "Device Name",
                    trailingValue = settings.deviceName,
                    onClick = { showNameDialog = true },
                    testTag = "settings_device_name"
                )
                SettingsRowCard(
                    icon = Icons.Rounded.WifiTethering,
                    title = "Visibility",
                    trailingValue = settings.visibility.label,
                    onClick = { showVisibilityDialog = true },
                    testTag = "settings_visibility"
                )
                SettingsRowCard(
                    icon = Icons.Rounded.Folder,
                    title = "Default Save Location",
                    subtitle = settings.customSaveLabel,
                    onClick = { folderPicker.launch(null) },
                    testTag = "settings_save_location"
                )
                Spacer(Modifier.height(4.dp))
                SettingsSectionLabel("TRANSFERS & SECURITY")
                SettingsSwitchCard(
                    icon = Icons.Rounded.Sync,
                    title = "Auto Receive",
                    subtitle = "Receive files automatically",
                    checked = settings.autoReceive,
                    onCheckedChange = onUpdateAutoReceive,
                    testTag = "settings_auto_receive"
                )
                SettingsSwitchCard(
                    icon = Icons.Rounded.Lock,
                    title = "Encryption",
                    subtitle = "Secure transfers (AES-256-GCM)",
                    checked = settings.encryptionEnabled,
                    onCheckedChange = onUpdateEncryption,
                    testTag = "settings_encryption"
                )
                SettingsRowCard(
                    icon = Icons.Rounded.Tune,
                    title = "Connection Preferences",
                    subtitle = "Wi-Fi Direct, Local Wi-Fi, BLE, RFCOMM",
                    onClick = { showTransportsDialog = true },
                    testTag = "settings_transports"
                )
                SettingsRowCard(
                    icon = Icons.Rounded.VerifiedUser,
                    title = "Trusted Devices",
                    trailingValue = "${trustedDevices.size}",
                    onClick = { showTrustedDialog = true },
                    testTag = "settings_trusted"
                )
                Spacer(Modifier.height(4.dp))
                SettingsSectionLabel("APPEARANCE & SYSTEM")
                SettingsSwitchCard(
                    icon = Icons.Rounded.DarkMode,
                    title = "Dark Theme",
                    subtitle = "AirLink signature dark navy UI",
                    checked = settings.darkTheme,
                    onCheckedChange = onUpdateDarkTheme,
                    testTag = "settings_dark_theme"
                )
                SettingsSwitchCard(
                    icon = Icons.Rounded.Vibration,
                    title = "Haptic Feedback",
                    subtitle = "Tactile response on buttons and tabs",
                    checked = settings.hapticFeedbackEnabled,
                    onCheckedChange = onUpdateHapticFeedback,
                    testTag = "settings_haptics"
                )
                SettingsSwitchCard(
                    icon = Icons.Rounded.SlowMotionVideo,
                    title = "Reduced Motion",
                    subtitle = "Calmer animations for accessibility & battery",
                    checked = settings.reducedMotion,
                    onCheckedChange = onUpdateReducedMotion,
                    testTag = "settings_reduced_motion"
                )
                val batteryOk = PermissionManager.isBatteryOptimizationIgnored(context)
                SettingsRowCard(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = "Battery Optimization",
                    subtitle = if (batteryOk) "Unrestricted (recommended)" else "Tap to keep background transfers alive",
                    onClick = {
                        runCatching {
                            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            context.startActivity(intent)
                        }.onFailure {
                            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            context.startActivity(fallback)
                        }
                    },
                    testTag = "settings_battery"
                )
                SettingsRowCard(
                    icon = Icons.Rounded.Science,
                    title = "Hardware Test Lab",
                    subtitle = "Live capability dashboard & real self-tests",
                    onClick = onOpenTestLab,
                    testTag = "settings_test_lab"
                )
                SettingsRowCard(
                    icon = Icons.Rounded.Memory,
                    title = "Diagnostics & Logs",
                    subtitle = "Radio status, IP, Keystore, live logs",
                    onClick = { showDiagnosticsDialog = true },
                    testTag = "settings_diagnostics"
                )
                SettingsSectionLabel("INVITE & UPDATES")
                SettingsRowCard(
                    icon = Icons.Rounded.WifiTethering,
                    title = "Invite Nearby Friends (QR)",
                    subtitle = "Host AirLink APK over Wi-Fi for instant offline install",
                    onClick = onInviteFriends,
                    testTag = "settings_invite_qr"
                )
                SettingsRowCard(
                    icon = Icons.Rounded.Smartphone,
                    title = "Share AirLink APK",
                    subtitle = "Send installer via Bluetooth, Quick Share, or messaging",
                    onClick = onShareAirLinkApk,
                    testTag = "settings_share_apk"
                )
                SettingsRowCard(
                    icon = Icons.Rounded.Info,
                    title = "About AirLink",
                    subtitle = "v1.0.0 • Protocol v1 • No ads or trackers",
                    onClick = { showAboutDialog = true },
                    testTag = "settings_about"
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showNameDialog) {
        var input by remember { mutableStateOf(settings.deviceName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Device Name") },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.take(40) },
                    singleLine = true,
                    label = { Text("Visible name") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateDeviceName(input)
                    showNameDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showVisibilityDialog) {
        AlertDialog(
            onDismissRequest = { showVisibilityDialog = false },
            title = { Text("Nearby Visibility") },
            text = {
                Column {
                    VisibilityMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateVisibility(mode)
                                    showVisibilityDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.visibility == mode,
                                onClick = {
                                    onUpdateVisibility(mode)
                                    showVisibilityDialog = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(mode.label, style = MaterialTheme.typography.titleMedium)
                                Text(mode.subtitle, style = MaterialTheme.typography.bodySmall, color = AirLinkThemeTokens.current.textSecondary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVisibilityDialog = false }) { Text("Close") }
            }
        )
    }

    if (showTransportsDialog) {
        AlertDialog(
            onDismissRequest = { showTransportsDialog = false },
            title = { Text("Connection Preferences") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TransportToggle("Wi-Fi Direct (P2P)", settings.preferWifiDirect) { onUpdateTransportPrefs(it, null, null, null) }
                    TransportToggle("Local Wi-Fi (TCP/UDP)", settings.preferLocalNetwork) { onUpdateTransportPrefs(null, it, null, null) }
                    TransportToggle("BLE Discovery", settings.preferBleDiscovery) { onUpdateTransportPrefs(null, null, it, null) }
                    TransportToggle("Bluetooth RFCOMM Fallback", settings.allowBluetoothFallback) { onUpdateTransportPrefs(null, null, null, it) }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTransportsDialog = false }) { Text("Done") }
            }
        )
    }

    if (showTrustedDialog) {
        AlertDialog(
            onDismissRequest = { showTrustedDialog = false },
            title = { Text("Trusted Devices (${trustedDevices.size})") },
            text = {
                if (trustedDevices.isEmpty()) {
                    Text("No paired devices saved yet. Pair via QR code to verify and trust a device.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        trustedDevices.forEach { dev ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(dev.name, style = MaterialTheme.typography.titleMedium)
                                    Text("SAS ${dev.fingerprint}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono), color = AirLinkThemeTokens.current.statusSuccess)
                                }
                                IconButton(onClick = { onRemoveTrusted(dev.deviceId) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove trusted device")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTrustedDialog = false }) { Text("Close") }
            }
        )
    }

    if (showDiagnosticsDialog) {
        AlertDialog(
            onDismissRequest = { showDiagnosticsDialog = false },
            title = { Text("Hardware & Diagnostics") },
            text = {
                Column(modifier = Modifier.height(360.dp)) {
                    DiagLine("Android", "${capabilities.androidVersion} (API ${capabilities.sdkInt})", true)
                    DiagLine("Bluetooth LE", if (capabilities.bleScanSupported) "Ready" else if (capabilities.bluetoothEnabled) "Classic only" else "Off/Unavailable", capabilities.bleScanSupported)
                    DiagLine("Wi-Fi Direct", if (capabilities.wifiDirectSupported) "Supported" else "Unavailable", capabilities.wifiDirectSupported)
                    DiagLine("Local IPv4", capabilities.localIpAddress ?: "Disconnected", capabilities.localIpAddress != null)
                    DiagLine("Play Services", if (capabilities.nearbyPlayServicesAvailable) "Installed (native fallback active)" else "Not present (native mode)", true)
                    DiagLine("Android Keystore", if (capabilities.keystoreAvailable) "Hardware-backed / Ready" else "Unavailable", capabilities.keystoreAvailable)
                    DiagLine("Free Storage", FormatUtils.formatBytes(capabilities.availableStorageBytes), capabilities.availableStorageBytes > 0)
                    Spacer(Modifier.height(10.dp))
                    Text("Recent Logs (${logs.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(logs.take(40)) { log ->
                            Text(
                                text = "[${log.tag}] ${log.message}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = if (log.level == "ERROR") AirLinkThemeTokens.current.statusWarning else AirLinkThemeTokens.current.textSecondary,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onClearLogs) { Text("Clear Logs") }
            },
            confirmButton = {
                TextButton(onClick = { showDiagnosticsDialog = false }) { Text("Close") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About AirLink") },
            text = {
                Text(
                    "AirLink v1.0.0 — Protocol v1\n\n" +
                        "Offline-capable peer-to-peer file sharing using Wi-Fi Direct, Local Network TCP/UDP + NSD, Bluetooth LE discovery, Bluetooth RFCOMM fallback, and token-authenticated Web Share.\n\n" +
                        "Security: Ephemeral ECDH P-256 key exchange, HKDF-SHA256, AES-256-GCM replay-protected framing, and SHA-256 integrity checks.\n\n" +
                        "Note: Direct Apple AirDrop protocol access is restricted on Android; macOS and iOS share cleanly via Web Share."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("OK") }
            }
        )
    }
}

@Composable
private fun SettingsRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailingValue: String? = null,
    onClick: () -> Unit,
    testTag: String
) {
    val tokens = AirLinkThemeTokens.current
    NeumorphicCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        onClick = onClick,
        testTag = testTag
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.iconBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tokens.iconTintMuted, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                }
            }
            if (!trailingValue.isNullOrBlank()) {
                Text(trailingValue, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                Spacer(Modifier.width(4.dp))
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = tokens.textSecondary)
        }
    }
}

@Composable
private fun SettingsSwitchCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val tokens = AirLinkThemeTokens.current
    NeumorphicCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        testTag = testTag
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.iconBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tokens.iconTintMuted, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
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
private fun TransportToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun DiagLine(label: String, value: String, ok: Boolean) {
    val tokens = AirLinkThemeTokens.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
        Text(
            value,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
            color = if (ok) tokens.statusSuccess else tokens.statusWarning
        )
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = AirLinkThemeTokens.current.textSecondary.copy(alpha = 0.85f),
        modifier = Modifier.padding(start = 6.dp, top = 4.dp, bottom = 0.dp)
    )
}
