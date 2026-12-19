package com.example.feature.transfer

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.common.FormatUtils
import com.example.core.designsystem.AirLinkBackground
import com.example.core.designsystem.AirLinkThemeTokens
import com.example.core.designsystem.AirLinkTopBar
import com.example.core.designsystem.ElectricBlue
import com.example.core.designsystem.FileTypeBadge
import com.example.core.designsystem.GradientPillButton
import com.example.core.designsystem.JetBrainsMono
import com.example.core.designsystem.NeumorphicCard
import com.example.core.designsystem.RoyalViolet
import com.example.core.designsystem.SecondaryPillButton
import com.example.core.designsystem.TransferProgressRing
import com.example.domain.models.ActiveTransferState
import com.example.domain.models.TransferDirection
import com.example.domain.models.TransferFileProgress
import com.example.domain.models.TransferStatus

@Composable
fun TransferScreen(
    transfer: ActiveTransferState?,
    darkTheme: Boolean,
    onBack: () -> Unit,
    onTogglePause: () -> Unit,
    onCancel: () -> Unit,
    onTransferCompleted: () -> Unit,
    onStartNewTransfer: () -> Unit
) {
    LaunchedEffect(transfer?.status) {
        if (transfer?.status == TransferStatus.COMPLETED) {
            onTransferCompleted()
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
                title = when (transfer?.status) {
                    TransferStatus.PAUSED -> "Paused"
                    TransferStatus.FAILED -> "Transfer Failed"
                    TransferStatus.CANCELLED -> "Cancelled"
                    else -> "Transferring"
                },
                onBack = onBack
            )

            if (transfer == null) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "No active transfer",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Select files and a nearby device to start a real encrypted transfer.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(22.dp))
                    GradientPillButton(
                        text = "Send Files",
                        onClick = onStartNewTransfer,
                        showArrow = true,
                        modifier = Modifier.widthIn(min = 200.dp),
                        testTag = "transfer_empty_send_button"
                    )
                }
                return@Column
            }

            val fraction = if (transfer.totalBytes <= 0L) 0f else {
                (transfer.bytesTransferred.toFloat() / transfer.totalBytes.toFloat()).coerceIn(0f, 1f)
            }
            val remainingBytes = (transfer.totalBytes - transfer.bytesTransferred).coerceAtLeast(0L)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(6.dp))
                TransferProgressRing(
                    progressFraction = fraction,
                    percent = transfer.progressPercent,
                    modifier = Modifier.size(196.dp)
                )
                Spacer(Modifier.height(10.dp))
                val verb = if (transfer.direction == TransferDirection.SENT) "Sending" else "Receiving"
                Text(
                    text = "$verb ${transfer.files.size} file${if (transfer.files.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${FormatUtils.formatBytes(transfer.bytesTransferred)} / ${FormatUtils.formatBytes(transfer.totalBytes)}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                    color = tokens.textSecondary
                )

                if (transfer.encrypted && transfer.verificationCode != null) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(tokens.statusSuccess.copy(alpha = 0.14f))
                            .border(1.dp, tokens.statusSuccess.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = tokens.statusSuccess, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "AES-256-GCM • SAS ${transfer.verificationCode}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = tokens.statusSuccess
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Real telemetry bar matching reference
                NeumorphicCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (transfer.status == TransferStatus.ACTIVE) {
                                com.example.core.designsystem.PulsingStatusDot(color = ElectricBlue, size = 6.dp)
                                Spacer(Modifier.width(4.dp))
                            } else {
                                Icon(
                                    imageVector = if (transfer.direction == TransferDirection.SENT) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                    contentDescription = null,
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = FormatUtils.formatSpeed(transfer.speedBytesPerSec),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = if (transfer.status == TransferStatus.PAUSED) "Paused"
                            else if (transfer.status == TransferStatus.FAILED || transfer.status == TransferStatus.CANCELLED) transfer.status.name
                            else FormatUtils.formatEta(remainingBytes, transfer.speedBytesPerSec),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                }

                if (transfer.errorMessage != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = transfer.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.statusDanger,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(14.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(transfer.files, key = { it.fileId }) { file ->
                        TransferFileRow(file)
                    }
                }

                Spacer(Modifier.height(12.dp))
                val isFinished = transfer.status == TransferStatus.FAILED || transfer.status == TransferStatus.CANCELLED
                if (isFinished) {
                    GradientPillButton(
                        text = "Back to Home",
                        onClick = onBack,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "transfer_done_error_button"
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SecondaryPillButton(
                            text = if (transfer.status == TransferStatus.PAUSED) "Resume" else "Pause",
                            leadingIcon = if (transfer.status == TransferStatus.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            onClick = onTogglePause,
                            modifier = Modifier.weight(1f),
                            testTag = "transfer_pause_button"
                        )
                        SecondaryPillButton(
                            text = "Cancel",
                            onClick = onCancel,
                            modifier = Modifier.weight(1f),
                            testTag = "transfer_cancel_button"
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun TransferFileRow(file: TransferFileProgress) {
    val tokens = AirLinkThemeTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FileTypeBadge(
            fileName = file.fileName,
            mimeType = file.mimeType,
            modifier = Modifier.size(44.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = file.fileName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            when (file.status) {
                TransferStatus.ACTIVE -> {
                    LinearProgressIndicator(
                        progress = { file.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = RoyalViolet,
                        trackColor = tokens.surfaceElevated
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${FormatUtils.formatBytes(file.transferredBytes)} / ${FormatUtils.formatBytes(file.totalBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }
                TransferStatus.PENDING -> {
                    Text(
                        text = "${FormatUtils.formatBytes(file.totalBytes)} • Waiting…",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }
                TransferStatus.COMPLETED -> {
                    Text(
                        text = "${FormatUtils.formatBytes(file.totalBytes)}${if (file.verified) " • SHA-256 verified" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.statusSuccess
                    )
                }
                else -> {
                    Text(
                        text = file.errorMessage ?: file.status.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.statusDanger,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        when (file.status) {
            TransferStatus.COMPLETED -> {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(tokens.statusSuccess),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = "Verified", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            TransferStatus.ACTIVE -> {
                Text(
                    text = "${(file.progressFraction * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            TransferStatus.FAILED -> {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = "Failed", tint = tokens.statusDanger, modifier = Modifier.size(22.dp))
            }
            else -> Unit
        }
    }
}
