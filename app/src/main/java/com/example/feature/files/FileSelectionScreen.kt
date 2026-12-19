package com.example.feature.files

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.common.FormatUtils
import com.example.core.designsystem.AirLinkBackground
import com.example.core.designsystem.AirLinkPillActiveGradient
import com.example.core.designsystem.AirLinkThemeTokens
import com.example.core.designsystem.AirLinkTopBar
import com.example.core.designsystem.FileTypeBadge
import com.example.core.designsystem.GradientPillButton
import com.example.core.designsystem.InstalledAppIcon
import com.example.core.designsystem.NeumorphicCard
import com.example.core.designsystem.RoyalViolet
import com.example.domain.models.DiscoveredDevice
import com.example.domain.models.FileCategory
import com.example.domain.models.SharedFileItem

@Composable
fun FileSelectionScreen(
    selectedCategory: FileCategory,
    allFiles: List<SharedFileItem>,
    selectedIds: Set<String>,
    targetPeer: DiscoveredDevice?,
    discoveredDevices: List<DiscoveredDevice> = emptyList(),
    darkTheme: Boolean,
    onBack: () -> Unit,
    onSelectCategory: (FileCategory) -> Unit,
    onAddPickedUris: (List<Uri>) -> Unit,
    onShareTextNote: (title: String?, text: String) -> Unit = { _, _ -> },
    onRefreshApps: () -> Unit = {},
    onToggleFile: (SharedFileItem) -> Unit,
    onClearSelection: () -> Unit = {},
    onQuickSendToPeer: ((DiscoveredDevice) -> Unit)? = null,
    onSendAction: () -> Unit
) {
    var appSearchQuery by remember { mutableStateOf("") }
    var appFilter by remember { mutableStateOf("All") }
    var showNoteDialog by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker (Play-policy compliant)
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddPickedUris(uris)
            if (selectedCategory != FileCategory.RECENT) onSelectCategory(FileCategory.IMAGES)
        }
    }
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddPickedUris(uris)
            if (selectedCategory != FileCategory.RECENT) onSelectCategory(FileCategory.VIDEOS)
        }
    }

    // Zero-permission Storage Access Framework multi-document pickers
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddPickedUris(uris)
            onSelectCategory(FileCategory.AUDIO)
        }
    }
    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddPickedUris(uris)
            onSelectCategory(FileCategory.DOCS)
        }
    }

    val categoryCounts = remember(allFiles) {
        mapOf(
            FileCategory.RECENT to allFiles.count { !it.isAppApk },
            FileCategory.IMAGES to allFiles.count { it.category == FileCategory.IMAGES },
            FileCategory.VIDEOS to allFiles.count { it.category == FileCategory.VIDEOS },
            FileCategory.DOCS to allFiles.count { it.category == FileCategory.DOCS },
            FileCategory.APPS to allFiles.count { it.category == FileCategory.APPS },
            FileCategory.AUDIO to allFiles.count { it.category == FileCategory.AUDIO }
        )
    }

    val allApps = remember(allFiles) { allFiles.filter { it.category == FileCategory.APPS } }
    val readyAppsCount = remember(allApps) { allApps.count { it.isExportable } }

    val filteredFiles = remember(allFiles, selectedCategory, appSearchQuery, appFilter) {
        when (selectedCategory) {
            FileCategory.RECENT -> allFiles
                .filter { !it.isAppApk }
                .sortedByDescending { it.lastModifiedMillis }
            FileCategory.APPS -> allApps
                .filter { item ->
                    val matchesFilter = when (appFilter) {
                        "Ready" -> item.isExportable
                        "Bundles" -> item.isSplitApk
                        else -> true
                    }
                    val q = appSearchQuery.trim()
                    val matchesQuery = q.isEmpty() ||
                        item.name.contains(q, ignoreCase = true) ||
                        (item.packageName?.contains(q, ignoreCase = true) == true)
                    matchesFilter && matchesQuery
                }
            else -> allFiles.filter { it.category == selectedCategory }
        }
    }

    val selectedFiles = remember(allFiles, selectedIds) {
        allFiles.filter { selectedIds.contains(it.id) }
    }
    val totalSelectedBytes = selectedFiles.sumOf { it.sizeBytes }

    val tokens = AirLinkThemeTokens.current
    AirLinkBackground(darkTheme = darkTheme) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AirLinkTopBar(
                title = "Select Files",
                onBack = onBack,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showNoteDialog = true },
                            modifier = Modifier.testTag("top_share_note_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Notes,
                                contentDescription = "Share note or link",
                                tint = tokens.accentPrimary
                            )
                        }
                        IconButton(
                            onClick = onRefreshApps,
                            modifier = Modifier.testTag("top_refresh_files_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh files and apps",
                                tint = tokens.textSecondary
                            )
                        }
                    }
                }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                // Horizontal Category Pills with real icons & live counts
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FileCategory.entries.forEach { cat ->
                        val active = selectedCategory == cat
                        val count = categoryCounts[cat] ?: 0
                        val catIcon = when (cat) {
                            FileCategory.RECENT -> Icons.Rounded.Schedule
                            FileCategory.IMAGES -> Icons.Rounded.Image
                            FileCategory.VIDEOS -> Icons.Rounded.Videocam
                            FileCategory.DOCS -> Icons.Rounded.Description
                            FileCategory.APPS -> Icons.Rounded.Apps
                            FileCategory.AUDIO -> Icons.Rounded.AudioFile
                        }
                        Box(
                            modifier = Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (active) AirLinkPillActiveGradient
                                    else Brush.horizontalGradient(listOf(tokens.surface, tokens.surface))
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (active) Color(0x55FFFFFF) else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .testTag("file_category_${cat.name.lowercase()}")
                                .clickable { onSelectCategory(cat) }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = catIcon,
                                    contentDescription = null,
                                    tint = if (active) Color.White else tokens.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (count > 0) "${cat.label} $count" else cat.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) Color.White else tokens.textSecondary
                                )
                            }
                        }
                    }
                }

                // Dynamic AirDrop-style Picker Controls per Category
                when (selectedCategory) {
                    FileCategory.RECENT -> QuickMediaPickerRow(
                        onPickImages = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPickVideos = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        onPickAudio = { audioPicker.launch(arrayOf("audio/*")) },
                        onPickDocs = { docPicker.launch(arrayOf("*/*")) },
                        onShareNote = { showNoteDialog = true }
                    )
                    FileCategory.IMAGES -> CategoryPickerBanner(
                        title = "Choose Photos",
                        subtitle = "Zero-permission Android Photo Picker keeps your gallery private.",
                        icon = Icons.Rounded.Image,
                        accent = Color(0xFF8B5CF6),
                        actionLabel = "Add Photos",
                        testTag = "pick_photos_button",
                        onAction = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )
                    FileCategory.VIDEOS -> CategoryPickerBanner(
                        title = "Choose Videos",
                        subtitle = "Full-quality videos stream directly at Wi-Fi speed without compression.",
                        icon = Icons.Rounded.Videocam,
                        accent = Color(0xFF0EA5E9),
                        actionLabel = "Add Videos",
                        testTag = "pick_videos_button",
                        onAction = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        }
                    )
                    FileCategory.AUDIO -> CategoryPickerBanner(
                        title = "Choose Music & Audio",
                        subtitle = "Select MP3, WAV, M4A, FLAC, or voice recordings from your phone.",
                        icon = Icons.Rounded.AudioFile,
                        accent = Color(0xFFEC4899),
                        actionLabel = "Add Audio",
                        testTag = "pick_audio_button",
                        onAction = { audioPicker.launch(arrayOf("audio/*")) }
                    )
                    FileCategory.DOCS -> CategoryPickerBanner(
                        title = "Documents, ZIPs & Notes",
                        subtitle = "Pick PDFs, Office files, archives, or send a quick note or link.",
                        icon = Icons.Rounded.Description,
                        accent = Color(0xFF10B981),
                        actionLabel = "Browse",
                        testTag = "browse_files_button",
                        onAction = { docPicker.launch(arrayOf("*/*")) },
                        secondaryLabel = "+ Share a Note or URL",
                        onSecondaryAction = { showNoteDialog = true }
                    )
                    FileCategory.APPS -> AppsFilterHeader(
                        query = appSearchQuery,
                        filter = appFilter,
                        totalCount = allApps.size,
                        readyCount = readyAppsCount,
                        onQueryChange = { appSearchQuery = it },
                        onFilterChange = { appFilter = it },
                        onRefresh = onRefreshApps
                    )
                }

                Spacer(Modifier.height(4.dp))

                if (filteredFiles.isEmpty()) {
                    EmptyCategoryState(
                        category = selectedCategory,
                        hasSearchQuery = selectedCategory == FileCategory.APPS && appSearchQuery.isNotBlank(),
                        onAction = {
                            when (selectedCategory) {
                                FileCategory.IMAGES, FileCategory.RECENT -> imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                                FileCategory.VIDEOS -> videoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                                FileCategory.AUDIO -> audioPicker.launch(arrayOf("audio/*"))
                                FileCategory.DOCS -> docPicker.launch(arrayOf("*/*"))
                                FileCategory.APPS -> onRefreshApps()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredFiles, key = { it.id }) { item ->
                            FileGridTile(
                                item = item,
                                selected = selectedIds.contains(item.id),
                                onClick = { onToggleFile(item) }
                            )
                        }
                    }
                }

                // AirDrop-style instant peer quick-send strip when real peers are nearby
                AnimatedVisibility(
                    visible = discoveredDevices.isNotEmpty() && selectedFiles.isNotEmpty() && onQuickSendToPeer != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    NearbyQuickSendStrip(
                        peers = discoveredDevices,
                        onQuickSend = { peer -> onQuickSendToPeer?.invoke(peer) }
                    )
                }

                // Bottom glowing floating selection dock
                NeumorphicCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    cornerRadius = 24.dp,
                    containerColor = tokens.surface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${selectedFiles.size} item${if (selectedFiles.size == 1) "" else "s"} selected",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (selectedFiles.isEmpty()) "Pick media, docs, audio, or apps"
                                    else "${FormatUtils.formatBytes(totalSelectedBytes)} • Encrypted E2E",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                            if (selectedFiles.isNotEmpty()) {
                                TextButton(
                                    onClick = onClearSelection,
                                    modifier = Modifier.testTag("clear_selection_button")
                                ) {
                                    Text("Clear", color = tokens.textSecondary)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        val btnLabel = if (targetPeer != null) {
                            "Send to ${targetPeer.name}"
                        } else {
                            "Choose Device to Send"
                        }
                        GradientPillButton(
                            text = btnLabel,
                            enabled = selectedFiles.isNotEmpty(),
                            showArrow = true,
                            onClick = onSendAction,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "file_selection_send_button"
                        )
                    }
                }
            }
        }
    }

    if (showNoteDialog) {
        ShareTextNoteDialog(
            onDismiss = { showNoteDialog = false },
            onConfirm = { title, text ->
                onShareTextNote(title, text)
                showNoteDialog = false
            }
        )
    }
}

@Composable
private fun EmptyCategoryState(
    category: FileCategory,
    hasSearchQuery: Boolean,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AirLinkThemeTokens.current
    val (title, subtitle, ctaLabel) = when {
        category == FileCategory.APPS && hasSearchQuery -> Triple(
            "No matching apps",
            "Try another app name or switch the filter pill back to All.",
            "Refresh Apps"
        )
        category == FileCategory.APPS -> Triple(
            "No shareable apps found",
            "Android returned no launcher apps. Tap Refresh to scan again.",
            "Refresh Apps"
        )
        category == FileCategory.IMAGES -> Triple(
            "No photos selected yet",
            "Tap Add Photos to pick full-resolution images privately via Android Photo Picker.",
            "Add Photos"
        )
        category == FileCategory.VIDEOS -> Triple(
            "No videos selected yet",
            "Tap Add Videos to share 4K or HD videos losslessly with no size limit.",
            "Add Videos"
        )
        category == FileCategory.AUDIO -> Triple(
            "No audio selected yet",
            "Tap Add Audio to pick music tracks, podcasts, or voice recordings.",
            "Add Audio"
        )
        category == FileCategory.DOCS -> Triple(
            "No documents yet",
            "Browse PDFs, Office files, ZIP archives, or tap Note / URL to beam text.",
            "Browse Files"
        )
        else -> Triple(
            "Your AirLink tray is ready",
            "Choose Photos, Videos, Audio, Docs, or a Note above. Received files also appear here.",
            "Pick Photos"
        )
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(tokens.iconBadgeBg)
                .clickable(onClick = onAction),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (category == FileCategory.APPS) Icons.Rounded.Refresh else Icons.Rounded.Add,
                contentDescription = ctaLabel,
                tint = tokens.accentPrimary,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FileGridTile(
    item: SharedFileItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val isImage = item.mimeType.startsWith("image/")
    val isVideo = item.mimeType.startsWith("video/")
    val isVisualMedia = isImage || isVideo
    val haptic = LocalHapticFeedback.current
    val tokens = AirLinkThemeTokens.current
    val tileScale by animateFloatAsState(
        targetValue = if (selected) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "fileTileScale"
    )
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = tileScale
                scaleY = tileScale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = if (selected) 2.2.dp else 1.dp,
                color = if (selected) RoyalViolet else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        if (isVisualMedia) {
            AsyncImage(
                model = item.uri,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isVideo) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0x99070A14))
                        .border(1.dp, Color(0x88FFFFFF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Video",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else if (item.isAppApk && !item.packageName.isNullOrBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                InstalledAppIcon(
                    packageName = item.packageName,
                    contentDescription = "${item.name} icon",
                    modifier = Modifier
                        .size(46.dp)
                        .graphicsLayer { alpha = if (item.isExportable) 1f else 0.45f }
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = item.name.removeSuffix(".apk"),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (item.isExportable) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                val metaText = buildString {
                    if (!item.versionName.isNullOrBlank()) {
                        append("v${item.versionName} • ")
                    }
                    append(FormatUtils.formatBytes(item.sizeBytes))
                }
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!item.isExportable) {
                    Text(
                        text = "Protected",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.statusWarning,
                        maxLines = 1
                    )
                } else if (item.isSplitApk) {
                    Text(
                        text = "Base+${item.splitApkCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accentSecondary,
                        maxLines = 1
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                FileTypeBadge(
                    fileName = item.name,
                    mimeType = item.mimeType,
                    modifier = Modifier.size(46.dp)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = FormatUtils.formatBytes(item.sizeBytes),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                    maxLines = 1
                )
            }
        }

        // Bottom subtle size scrim for visual media
        if (isVisualMedia) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC070A14)))
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Text(
                    text = FormatUtils.formatBytes(item.sizeBytes),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1
                )
            }
        }

        // Circular selection checkbox top-right with animated checkmark pop
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(7.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(if (selected) RoyalViolet else Color(0x88070A14))
                .border(1.5.dp, if (selected) Color.White else Color(0xAAFFFFFF), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = selected,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
                exit = scaleOut()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
