package com.example.feature.transfer

import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.common.FormatUtils
import com.example.core.designsystem.AirLinkBackground
import com.example.core.designsystem.AirLinkThemeTokens
import com.example.core.designsystem.AirLinkTopBar
import com.example.core.designsystem.CelebrationBadge
import com.example.core.designsystem.FileTypeBadge
import com.example.core.designsystem.GradientPillButton
import com.example.core.designsystem.NeumorphicCard
import com.example.core.designsystem.SecondaryPillButton
import com.example.domain.models.ActiveTransferState
import com.example.domain.models.TransferDirection

@Composable
fun TransferCompleteScreen(
    transfer: ActiveTransferState?,
    darkTheme: Boolean,
    onDone: () -> Unit,
    onShareAgain: () -> Unit
) {
    val context = LocalContext.current
    val isReceived = transfer?.direction == TransferDirection.RECEIVED
    val title = if (isReceived) "Received" else "Sent"
    val fileCount = transfer?.files?.size ?: 0
    val totalBytes = transfer?.totalBytes ?: 0L
    val verifiedAll = transfer?.files?.all { it.verified } == true

    val tokens = AirLinkThemeTokens.current
    AirLinkBackground(darkTheme = darkTheme) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AirLinkTopBar(title = title, onBack = onDone)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CelebrationBadge(modifier = Modifier.size(164.dp))
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Transfer Complete",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$fileCount file${if (fileCount == 1) "" else "s"} ${if (isReceived) "received" else "sent"} (${FormatUtils.formatBytes(totalBytes)})",
                    style = MaterialTheme.typography.bodyLarge,
                    color = tokens.textSecondary
                )
                if (verifiedAll && fileCount > 0) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = tokens.statusSuccess, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "SHA-256 Integrity Verified",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.statusSuccess
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                NeumorphicCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    cornerRadius = 22.dp
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(transfer?.files.orEmpty(), key = { it.fileId }) { file ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FileTypeBadge(
                                    fileName = file.fileName,
                                    mimeType = file.mimeType,
                                    modifier = Modifier.size(46.dp)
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
                                    Text(
                                        text = FormatUtils.formatBytes(file.totalBytes),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.textSecondary
                                    )
                                }
                                val uriStr = file.localPathOrUri ?: file.previewUri
                                if (!uriStr.isNullOrBlank()) {
                                    IconButton(
                                        onClick = {
                                            runCatching {
                                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(Uri.parse(uriStr), file.mimeType)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(intent)
                                            }
                                        },
                                        modifier = Modifier.testTag("open_file_${file.fileId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = "Open file",
                                            tint = tokens.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val hasReceivedApk = isReceived && transfer?.files?.any {
                    it.mimeType == "application/vnd.android.package-archive" || it.fileName.endsWith(".apk", true)
                } == true
                if (hasReceivedApk) {
                    Spacer(Modifier.height(10.dp))
                    NeumorphicCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 16.dp
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                text = "APK Install Instructions",
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.accentSecondary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Tap the open button beside any verified APK to launch Android's package installer with your explicit approval. Split/bundle apps may require all splits.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SecondaryPillButton(
                        text = "Open Folder",
                        onClick = {
                            runCatching {
                                val downloadsUri = Uri.parse(
                                    "content://com.android.externalstorage.documents/document/primary%3A${Environment.DIRECTORY_DOWNLOADS}%2FAirLink"
                                )
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(downloadsUri, DocumentsContract.Document.MIME_TYPE_DIR)
                                }
                                context.startActivity(intent)
                            }.onFailure {
                                onShareAgain()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "complete_open_folder_button"
                    )
                    GradientPillButton(
                        text = "Done",
                        onClick = onDone,
                        modifier = Modifier.weight(1f),
                        testTag = "complete_done_button"
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
