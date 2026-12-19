package com.example.feature.testlab

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.common.FormatUtils
import com.example.core.designsystem.AirLinkBackground
import com.example.core.designsystem.AirLinkThemeTokens
import com.example.core.designsystem.AirLinkTopBar
import com.example.core.designsystem.ElectricBlue
import com.example.core.designsystem.GradientPillButton
import com.example.core.designsystem.JetBrainsMono
import com.example.core.designsystem.NeumorphicCard
import com.example.core.designsystem.RoyalViolet
import com.example.domain.models.DiagnosticTestCategory
import com.example.domain.models.DiagnosticTestItem
import com.example.domain.models.DiagnosticTestStatus
import com.example.domain.models.HardwareCapabilities

@Composable
fun HardwareTestLabScreen(
    capabilities: HardwareCapabilities,
    tests: List<DiagnosticTestItem>,
    isRunning: Boolean,
    darkTheme: Boolean,
    onBack: () -> Unit,
    onRunAll: () -> Unit,
    onRunCategory: (DiagnosticTestCategory) -> Unit,
    onRefreshCaps: () -> Unit
) {
    val tokens = AirLinkThemeTokens.current
    val passed = tests.count { it.status == DiagnosticTestStatus.PASSED }
    val failed = tests.count { it.status == DiagnosticTestStatus.FAILED }
    val permReq = tests.count { it.status == DiagnosticTestStatus.PERMISSION_REQUIRED }
    val grouped = tests.groupBy { it.category }

    AirLinkBackground(darkTheme = darkTheme) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AirLinkTopBar(
                title = "Hardware Test Lab",
                onBack = onBack,
                trailing = {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onRefreshCaps)
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh capabilities",
                            tint = tokens.textPrimary
                        )
                    }
                }
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    HardwareDashboardCard(capabilities = capabilities)
                }

                item {
                    NeumorphicCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Real Diagnostic Suite",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = "Physical RF transfers still require 2 devices.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                if (isRunning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.5.dp,
                                        color = ElectricBlue
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SummaryBadge("Passed", "$passed", tokens.statusSuccess, Modifier.weight(1f))
                                SummaryBadge("Failed", "$failed", tokens.statusDanger, Modifier.weight(1f))
                                SummaryBadge("Perm", "$permReq", tokens.statusWarning, Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(14.dp))
                            GradientPillButton(
                                text = if (isRunning) "Running Diagnostics…" else "Run All Real Tests",
                                enabled = !isRunning,
                                leadingIcon = Icons.Rounded.PlayArrow,
                                onClick = onRunAll,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "testlab_run_all_button"
                            )
                        }
                    }
                }

                DiagnosticTestCategory.entries.forEach { category ->
                    val itemsForCat = grouped[category].orEmpty()
                    if (itemsForCat.isNotEmpty()) {
                        item(key = "cat_hdr_${category.name}") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = category.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.textSecondary
                                )
                                Text(
                                    text = "Run",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = ElectricBlue,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = !isRunning) { onRunCategory(category) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        items(itemsForCat, key = { it.id }) { test ->
                            TestResultRow(test)
                        }
                    }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
private fun HardwareDashboardCard(capabilities: HardwareCapabilities) {
    val tokens = AirLinkThemeTokens.current
    val bands = buildList {
        if (capabilities.wifiPresent) add("2.4")
        if (capabilities.wifi5GhzSupported) add("5")
        if (capabilities.wifi6GhzSupported) add("6")
    }.joinToString("/") .ifEmpty { "None" }

    NeumorphicCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.iconBadgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Smartphone, contentDescription = null, tint = tokens.iconTintMuted, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${capabilities.deviceManufacturer} ${capabilities.deviceModel}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Android ${capabilities.androidVersion} (API ${capabilities.sdkInt})",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricMiniCard(
                    icon = Icons.Rounded.Wifi,
                    label = "Wi-Fi Bands",
                    value = if (bands == "None") "Unavailable" else "$bands GHz",
                    tint = ElectricBlue,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniCard(
                    icon = Icons.Rounded.Bluetooth,
                    label = "BLE Adv",
                    value = if (capabilities.bleAdvertiseSupported) "Ready" else if (capabilities.bluetoothPresent) "Limited" else "None",
                    tint = RoyalViolet,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricMiniCard(
                    icon = Icons.Rounded.Memory,
                    label = "RAM Avail",
                    value = if (capabilities.totalRamBytes > 0) {
                        "${FormatUtils.formatBytes(capabilities.availableRamBytes)} / ${FormatUtils.formatBytes(capabilities.totalRamBytes)}"
                    } else "Unknown",
                    tint = tokens.accentPrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniCard(
                    icon = Icons.Rounded.BatteryChargingFull,
                    label = "Battery",
                    value = buildString {
                        append(if (capabilities.batteryPercent >= 0) "${capabilities.batteryPercent}%" else "Unknown")
                        if (capabilities.isCharging) append(" Charging")
                        else if (capabilities.isBatterySaverOn) append(" Saver")
                    },
                    tint = if (capabilities.isBatterySaverOn) tokens.statusWarning else tokens.statusSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricMiniCard(
                    icon = Icons.Rounded.Security,
                    label = "Keystore",
                    value = if (capabilities.keystoreAvailable) "Active" else "Fallback",
                    tint = if (capabilities.keystoreAvailable) tokens.statusSuccess else tokens.statusWarning,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniCard(
                    icon = Icons.Rounded.Wifi,
                    label = "LAN IP",
                    value = capabilities.localIpAddress ?: "Offline",
                    tint = if (capabilities.localIpAddress != null) tokens.statusSuccess else tokens.textSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MetricMiniCard(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val tokens = AirLinkThemeTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.surfaceElevated)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary, maxLines = 1)
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold),
            color = tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SummaryBadge(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val tokens = AirLinkThemeTokens.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = if (tokens.isDark) 0.16f else 0.11f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold), color = color)
    }
}

@Composable
private fun TestResultRow(item: DiagnosticTestItem) {
    val tokens = AirLinkThemeTokens.current
    val targetColor = when (item.status) {
        DiagnosticTestStatus.PASSED -> tokens.statusSuccess
        DiagnosticTestStatus.FAILED -> tokens.statusDanger
        DiagnosticTestStatus.PERMISSION_REQUIRED -> tokens.statusWarning
        DiagnosticTestStatus.UNSUPPORTED -> tokens.textSecondary
        DiagnosticTestStatus.NOT_TESTED -> tokens.textTertiary
    }
    val statusColor by animateColorAsState(targetColor, label = "testStatusColor")
    val statusIcon = when (item.status) {
        DiagnosticTestStatus.PASSED -> Icons.Rounded.CheckCircle
        DiagnosticTestStatus.FAILED -> Icons.Rounded.ErrorOutline
        DiagnosticTestStatus.PERMISSION_REQUIRED -> Icons.Rounded.WarningAmber
        else -> Icons.Rounded.RemoveCircleOutline
    }

    NeumorphicCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(statusIcon, contentDescription = item.status.label, tint = statusColor, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.textPrimary
                )
                Text(
                    text = item.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(statusColor.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(item.status.label, style = MaterialTheme.typography.labelSmall, color = statusColor)
                }
                if (item.elapsedMs != null) {
                    Spacer(Modifier.height(2.dp))
                    Text("${item.elapsedMs} ms", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono), color = tokens.textTertiary)
                }
            }
        }
    }
}
