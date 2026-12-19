package com.example.feature.history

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.common.FormatUtils
import com.example.core.designsystem.AirLinkBackground
import com.example.core.designsystem.AirLinkBottomNav
import com.example.core.designsystem.AirLinkPillActiveGradient
import com.example.core.designsystem.AirLinkThemeTokens
import com.example.core.designsystem.AirLinkTopBar
import com.example.core.designsystem.NeumorphicCard
import com.example.domain.models.DevicePlatform
import com.example.domain.models.TransferDirection
import com.example.domain.models.TransferHistoryItem
import com.example.domain.models.TransferStatus

@Composable
fun HistoryScreen(
    items: List<TransferHistoryItem>,
    selectedFilter: String,
    darkTheme: Boolean,
    hasActiveTransfer: Boolean = false,
    discoveredDeviceCount: Int = 0,
    onSelectFilter: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onClearAll: () -> Unit,
    onOpenSettings: () -> Unit,
    onNavigateBottom: (String) -> Unit
) {
    val filtered = remember(items, selectedFilter) {
        when (selectedFilter) {
            "Sent" -> items.filter { it.direction == TransferDirection.SENT }
            "Received" -> items.filter { it.direction == TransferDirection.RECEIVED }
            else -> items
        }
    }
    val grouped = remember(filtered) {
        filtered.groupBy { FormatUtils.formatDateGroup(it.timestampMillis) }
    }

    val tokens = AirLinkThemeTokens.current
    AirLinkBackground(darkTheme = darkTheme) {
        Column(modifier = Modifier.fillMaxSize()) {
            AirLinkTopBar(
                title = "History",
                leadingIcon = Icons.Rounded.Menu,
                onLeadingClick = onOpenSettings,
                trailing = {
                    if (items.isNotEmpty()) {
                        IconButton(
                            onClick = onClearAll,
                            modifier = Modifier.testTag("history_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Clear history",
                                tint = tokens.textSecondary
                            )
                        }
                    } else {
                        Spacer(Modifier.size(48.dp))
                    }
                }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 20.dp)
            ) {
                // Segmented pill selector matching reference
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .background(tokens.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(999.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("All", "Sent", "Received").forEach { tab ->
                        val active = selectedFilter == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (active) AirLinkPillActiveGradient
                                    else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                )
                                .testTag("history_tab_${tab.lowercase()}")
                                .clickable { onSelectFilter(tab) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) Color.White else tokens.textSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "No transfer history yet",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Completed and attempted peer-to-peer transfers are saved locally in Room.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        grouped.forEach { (header, groupItems) ->
                            item(key = "hdr-$header") {
                                Text(
                                    text = header,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textSecondary,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                )
                            }
                            items(groupItems, key = { it.id }) { record ->
                                HistoryRowCard(
                                    record = record,
                                    onDelete = { onDeleteItem(record.id) }
                                )
                            }
                        }
                        item { Spacer(Modifier.height(12.dp)) }
                    }
                }
            }

            AirLinkBottomNav(
                currentRoute = "history",
                onNavigate = onNavigateBottom,
                hasActiveTransfer = hasActiveTransfer,
                discoveredDeviceCount = discoveredDeviceCount
            )
        }
    }
}

@Composable
private fun HistoryRowCard(
    record: TransferHistoryItem,
    onDelete: () -> Unit
) {
    val tokens = AirLinkThemeTokens.current
    NeumorphicCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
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
                    imageVector = if (record.peerPlatform == DevicePlatform.WINDOWS || record.peerPlatform == DevicePlatform.LINUX) {
                        Icons.Rounded.Computer
                    } else {
                        Icons.Rounded.Smartphone
                    },
                    contentDescription = record.peerPlatform.label,
                    tint = tokens.iconTintMuted,
                    modifier = Modifier.size(23.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                val prefix = if (record.direction == TransferDirection.SENT) "To" else "From"
                Text(
                    text = "$prefix ${record.peerName}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${record.fileCount} file${if (record.fileCount == 1) "" else "s"} • ${FormatUtils.formatBytes(record.totalBytes)} • ${record.transport.displayName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = FormatUtils.formatTime(record.timestampMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (record.status == TransferStatus.COMPLETED) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(tokens.statusSuccess),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = "Completed", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    } else {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = record.status.name, tint = tokens.statusDanger, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete entry", tint = tokens.textSecondary.copy(alpha = 0.78f), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
