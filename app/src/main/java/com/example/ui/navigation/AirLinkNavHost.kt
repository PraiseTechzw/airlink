package com.example.ui.navigation

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.core.common.FormatUtils
import com.example.core.designsystem.AirLinkThemeTokens
import com.example.core.designsystem.JetBrainsMono
import com.example.core.permissions.PermissionManager
import com.example.domain.models.FileCategory
import com.example.domain.models.TransferStatus
import com.example.feature.crossplatform.CrossPlatformScreen
import com.example.feature.dashboard.DashboardScreen
import com.example.feature.discovery.DiscoveryScreen
import com.example.feature.files.FileSelectionScreen
import com.example.feature.history.HistoryScreen
import com.example.feature.onboarding.SplashScreen
import com.example.feature.pairing.QrPairingScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.testlab.HardwareTestLabScreen
import com.example.feature.transfer.TransferCompleteScreen
import com.example.feature.transfer.TransferScreen
import com.example.ui.viewmodel.AirLinkViewModel

object AirLinkRoutes {
    const val SPLASH = "splash"
    const val DASHBOARD = "dashboard"
    const val DISCOVERY = "discovery"
    const val FILES = "files"
    const val TRANSFER = "transfer"
    const val TRANSFER_COMPLETE = "transfer_complete"
    const val HISTORY = "history"
    const val CROSS_PLATFORM = "cross_platform"
    const val QR_PAIRING = "qr_pairing"
    const val SETTINGS = "settings"
    const val TEST_LAB = "test_lab"
}

@Composable
fun AirLinkNavHost(
    viewModel: AirLinkViewModel,
    sharedIntent: Intent? = null,
    onSharedIntentHandled: () -> Unit = {}
) {
    val navController = rememberNavController()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val capabilities by viewModel.capabilities.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val discoveredDevices by viewModel.discoveredDevices.collectAsStateWithLifecycle()
    val selectedPeer by viewModel.selectedPeer.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val activeTransfer by viewModel.activeTransfer.collectAsStateWithLifecycle()
    val incomingRequest by viewModel.incomingRequest.collectAsStateWithLifecycle()
    val webShareSession by viewModel.webShareSession.collectAsStateWithLifecycle()
    val transferHistory by viewModel.transferHistory.collectAsStateWithLifecycle()
    val trustedDevices by viewModel.trustedDevices.collectAsStateWithLifecycle()
    val diagnosticLogs by viewModel.diagnosticLogs.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedFileIds by viewModel.selectedFileIds.collectAsStateWithLifecycle()
    val pickedFiles by viewModel.pickedFiles.collectAsStateWithLifecycle()
    val savedFiles by viewModel.savedAirLinkFiles.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val qrString by viewModel.qrString.collectAsStateWithLifecycle()
    val qrPayload by viewModel.qrPayload.collectAsStateWithLifecycle()
    val qrError by viewModel.qrValidationMessage.collectAsStateWithLifecycle()
    val pendingQrMatch by viewModel.pendingQrMatch.collectAsStateWithLifecycle()
    val historyFilter by viewModel.selectedHistoryFilter.collectAsStateWithLifecycle()
    val labTests by viewModel.labTests.collectAsStateWithLifecycle()
    val isLabRunning by viewModel.isLabRunning.collectAsStateWithLifecycle()

    val allFiles = (pickedFiles + savedFiles + installedApps).distinctBy { it.id }

    val discoveryPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshCapabilities()
        viewModel.startDiscovery()
    }

    val folderShareLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.addPickedFolderTree(uri, autoSelect = true)
            navController.navigate(AirLinkRoutes.FILES)
        }
    }

    // Handle Android Share Sheet intents (files + shared text/links)
    LaunchedEffect(sharedIntent) {
        val intent = sharedIntent ?: return@LaunchedEffect
        val uris = mutableListOf<android.net.Uri>()
        var sharedText: String? = null
        var sharedSubject: String? = null
        when (intent.action) {
            Intent.ACTION_SEND -> {
                @Suppress("DEPRECATION")
                val uri = intent.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM)
                if (uri != null) uris += uri
                sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                sharedSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                @Suppress("DEPRECATION")
                val list = intent.getParcelableArrayListExtra<android.net.Uri>(Intent.EXTRA_STREAM)
                if (list != null) uris += list
            }
        }
        if (uris.isNotEmpty()) {
            viewModel.addPickedUris(uris, autoSelect = true)
            navController.navigate(AirLinkRoutes.DISCOVERY) {
                popUpTo(AirLinkRoutes.SPLASH) { inclusive = true }
            }
            onSharedIntentHandled()
        } else if (!sharedText.isNullOrBlank()) {
            viewModel.shareTextNote(sharedText, sharedSubject)
            navController.navigate(AirLinkRoutes.DISCOVERY) {
                popUpTo(AirLinkRoutes.SPLASH) { inclusive = true }
            }
            onSharedIntentHandled()
        }
    }

    // Automatically jump to active transfer screen when an incoming transfer begins
    LaunchedEffect(activeTransfer?.transferId, activeTransfer?.status) {
        val tr = activeTransfer
        if (tr != null && tr.status == TransferStatus.ACTIVE &&
            navController.currentDestination?.route != AirLinkRoutes.TRANSFER
        ) {
            navController.navigate(AirLinkRoutes.TRANSFER) {
                launchSingleTop = true
            }
        }
    }

    val navigateBottom: (String) -> Unit = { route ->
        if (navController.currentDestination?.route != route) {
            navController.navigate(route) {
                popUpTo(AirLinkRoutes.DASHBOARD) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = AirLinkRoutes.SPLASH,
        enterTransition = {
            fadeIn(animationSpec = tween(280, easing = FastOutSlowInEasing)) +
                slideInHorizontally(animationSpec = tween(300, easing = FastOutSlowInEasing)) { it / 8 } +
                scaleIn(initialScale = 0.96f, animationSpec = tween(280, easing = FastOutSlowInEasing))
        },
        exitTransition = {
            fadeOut(animationSpec = tween(200)) +
                slideOutHorizontally(animationSpec = tween(260, easing = FastOutSlowInEasing)) { -it / 10 } +
                scaleOut(targetScale = 0.97f, animationSpec = tween(200))
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(260, easing = FastOutSlowInEasing)) +
                slideInHorizontally(animationSpec = tween(280, easing = FastOutSlowInEasing)) { -it / 10 } +
                scaleIn(initialScale = 0.97f, animationSpec = tween(260, easing = FastOutSlowInEasing))
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(200)) +
                slideOutHorizontally(animationSpec = tween(260, easing = FastOutSlowInEasing)) { it / 8 } +
                scaleOut(targetScale = 0.96f, animationSpec = tween(200))
        }
    ) {
        composable(AirLinkRoutes.SPLASH) {
            SplashScreen(
                capabilities = capabilities,
                darkTheme = settings.darkTheme,
                onGetStarted = {
                    viewModel.completeOnboarding()
                    discoveryPermLauncher.launch(PermissionManager.requiredDiscoveryPermissions())
                    navController.navigate(AirLinkRoutes.DASHBOARD) {
                        popUpTo(AirLinkRoutes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(AirLinkRoutes.DASHBOARD) {
            DashboardScreen(
                settings = settings,
                capabilities = capabilities,
                statusMessage = statusMessage,
                hasIncomingAlert = incomingRequest != null,
                recentTransfer = transferHistory.firstOrNull(),
                hasActiveTransfer = activeTransfer?.status == TransferStatus.ACTIVE,
                discoveredDeviceCount = discoveredDevices.size,
                onSendFiles = { navController.navigate(AirLinkRoutes.DISCOVERY) },
                onReceiveFiles = {
                    viewModel.setNearbySharingEnabled(true)
                    navController.navigate(AirLinkRoutes.QR_PAIRING)
                },
                onShareApps = {
                    viewModel.refreshFilesAndApps()
                    viewModel.setCategory(FileCategory.APPS)
                    navController.navigate(AirLinkRoutes.FILES)
                },
                onShareFolder = { folderShareLauncher.launch(null) },
                onToggleNearbySharing = { viewModel.setNearbySharingEnabled(it) },
                onOpenQrPairing = { navController.navigate(AirLinkRoutes.QR_PAIRING) },
                onOpenCrossPlatform = { navController.navigate(AirLinkRoutes.CROSS_PLATFORM) },
                onOpenSettings = { navController.navigate(AirLinkRoutes.SETTINGS) },
                onOpenAlerts = { navController.navigate(AirLinkRoutes.SETTINGS) },
                onNavigateBottom = navigateBottom
            )
        }

        composable(AirLinkRoutes.DISCOVERY) {
            DiscoveryScreen(
                connectionState = connectionState,
                devices = discoveredDevices,
                capabilities = capabilities,
                statusMessage = statusMessage,
                darkTheme = settings.darkTheme,
                onBack = { navController.popBackStack() },
                onStartDiscovery = { viewModel.startDiscovery() },
                onStopDiscovery = { viewModel.stopDiscovery() },
                onRequestPermissions = {
                    discoveryPermLauncher.launch(PermissionManager.requiredDiscoveryPermissions())
                },
                onDeviceSelected = { device ->
                    viewModel.initiateConnection(device)
                    if (viewModel.getSelectedFiles().isNotEmpty()) {
                        viewModel.sendSelectedFiles(device)
                        navController.navigate(AirLinkRoutes.TRANSFER)
                    } else {
                        navController.navigate(AirLinkRoutes.FILES)
                    }
                },
                onOpenQrPairing = { navController.navigate(AirLinkRoutes.QR_PAIRING) }
            )
        }

        composable(AirLinkRoutes.FILES) {
            FileSelectionScreen(
                selectedCategory = selectedCategory,
                allFiles = allFiles,
                selectedIds = selectedFileIds,
                targetPeer = selectedPeer,
                discoveredDevices = discoveredDevices,
                darkTheme = settings.darkTheme,
                onBack = { navController.popBackStack() },
                onSelectCategory = { viewModel.setCategory(it) },
                onAddPickedUris = { viewModel.addPickedUris(it) },
                onShareTextNote = { title, text -> viewModel.shareTextNote(text, title) },
                onRefreshApps = { viewModel.refreshFilesAndApps() },
                onToggleFile = { viewModel.toggleFileSelection(it) },
                onClearSelection = { viewModel.clearSelection() },
                onQuickSendToPeer = { peer ->
                    viewModel.initiateConnection(peer)
                    if (viewModel.sendSelectedFiles(peer)) {
                        navController.navigate(AirLinkRoutes.TRANSFER)
                    }
                },
                onSendAction = {
                    val peer = selectedPeer
                    if (peer != null) {
                        if (viewModel.sendSelectedFiles(peer)) {
                            navController.navigate(AirLinkRoutes.TRANSFER)
                        }
                    } else {
                        navController.navigate(AirLinkRoutes.DISCOVERY)
                    }
                }
            )
        }

        composable(AirLinkRoutes.TRANSFER) {
            TransferScreen(
                transfer = activeTransfer,
                darkTheme = settings.darkTheme,
                onBack = {
                    navController.navigate(AirLinkRoutes.DASHBOARD) {
                        popUpTo(AirLinkRoutes.DASHBOARD) { inclusive = true }
                    }
                },
                onTogglePause = { viewModel.togglePauseTransfer() },
                onCancel = { viewModel.cancelTransfer() },
                onTransferCompleted = {
                    navController.navigate(AirLinkRoutes.TRANSFER_COMPLETE) {
                        popUpTo(AirLinkRoutes.TRANSFER) { inclusive = true }
                    }
                },
                onStartNewTransfer = { navController.navigate(AirLinkRoutes.FILES) }
            )
        }

        composable(AirLinkRoutes.TRANSFER_COMPLETE) {
            TransferCompleteScreen(
                transfer = activeTransfer,
                darkTheme = settings.darkTheme,
                onDone = {
                    viewModel.clearActiveTransfer()
                    viewModel.clearSelection()
                    navController.navigate(AirLinkRoutes.DASHBOARD) {
                        popUpTo(AirLinkRoutes.DASHBOARD) { inclusive = true }
                    }
                },
                onShareAgain = {
                    viewModel.clearActiveTransfer()
                    navController.navigate(AirLinkRoutes.FILES)
                }
            )
        }

        composable(AirLinkRoutes.HISTORY) {
            HistoryScreen(
                items = transferHistory,
                selectedFilter = historyFilter,
                darkTheme = settings.darkTheme,
                hasActiveTransfer = activeTransfer?.status == TransferStatus.ACTIVE,
                discoveredDeviceCount = discoveredDevices.size,
                onSelectFilter = { viewModel.setHistoryFilter(it) },
                onDeleteItem = { viewModel.deleteHistoryItem(it) },
                onClearAll = { viewModel.clearHistory() },
                onOpenSettings = { navController.navigate(AirLinkRoutes.SETTINGS) },
                onNavigateBottom = navigateBottom
            )
        }

        composable(AirLinkRoutes.CROSS_PLATFORM) {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            CrossPlatformScreen(
                webShareSession = webShareSession,
                selectedFileCount = selectedFileIds.size,
                darkTheme = settings.darkTheme,
                onBack = { navController.popBackStack() },
                onOpenAndroidDiscovery = { navController.navigate(AirLinkRoutes.DISCOVERY) },
                onStartWebShare = { viewModel.startWebShare() },
                onStopWebShare = { viewModel.stopWebShare() },
                onSelectFilesForWebShare = { navController.navigate(AirLinkRoutes.FILES) },
                onInviteViaQr = { viewModel.startInviteApkWebShare() },
                onShareAppApk = {
                    viewModel.prepareSelfApkForShare { item ->
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "application/vnd.android.package-archive"
                            putExtra(Intent.EXTRA_STREAM, item.uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        ctx.startActivity(Intent.createChooser(send, "Share AirLink App"))
                    }
                }
            )
        }

        composable(AirLinkRoutes.QR_PAIRING) {
            QrPairingScreen(
                qrString = qrString,
                qrPayload = qrPayload,
                validationError = qrError,
                pendingMatch = pendingQrMatch,
                darkTheme = settings.darkTheme,
                onBack = { navController.popBackStack() },
                onRefreshQr = { viewModel.refreshQrCode() },
                onQrScanned = { viewModel.handleScannedQr(it) },
                onConfirmPairing = {
                    viewModel.confirmQrPairing()
                    navController.navigate(AirLinkRoutes.FILES)
                },
                onDismissMatch = { viewModel.dismissQrMatch() }
            )
        }

        composable(AirLinkRoutes.SETTINGS) {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            SettingsScreen(
                settings = settings,
                capabilities = capabilities,
                trustedDevices = trustedDevices,
                logs = diagnosticLogs,
                onBack = { navController.popBackStack() },
                onUpdateDeviceName = { viewModel.updateDeviceName(it) },
                onUpdateVisibility = { viewModel.updateVisibility(it) },
                onUpdateAutoReceive = { viewModel.updateAutoReceive(it) },
                onUpdateEncryption = { viewModel.updateEncryption(it) },
                onUpdateSaveLocation = { uri, label -> viewModel.updateSaveLocation(uri, label) },
                onUpdateTransportPrefs = { w, l, b, bt -> viewModel.updateTransportPrefs(w, l, b, bt) },
                onUpdateDarkTheme = { viewModel.updateDarkTheme(it) },
                onUpdateHapticFeedback = { viewModel.updateHapticFeedback(it) },
                onUpdateReducedMotion = { viewModel.updateReducedMotion(it) },
                onOpenTestLab = { navController.navigate(AirLinkRoutes.TEST_LAB) },
                onInviteFriends = {
                    viewModel.startInviteApkWebShare()
                    navController.navigate(AirLinkRoutes.CROSS_PLATFORM)
                },
                onShareAirLinkApk = {
                    viewModel.prepareSelfApkForShare { item ->
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "application/vnd.android.package-archive"
                            putExtra(Intent.EXTRA_STREAM, item.uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        ctx.startActivity(Intent.createChooser(send, "Share AirLink App"))
                    }
                },
                onRemoveTrusted = { viewModel.removeTrustedDevice(it) },
                onClearLogs = { viewModel.clearDiagnosticLogs() }
            )
        }

        composable(AirLinkRoutes.TEST_LAB) {
            HardwareTestLabScreen(
                capabilities = capabilities,
                tests = labTests,
                isRunning = isLabRunning,
                darkTheme = settings.darkTheme,
                onBack = { navController.popBackStack() },
                onRunAll = { viewModel.runAllLabTests() },
                onRunCategory = { viewModel.runLabCategory(it) },
                onRefreshCaps = { viewModel.refreshCapabilities() }
            )
        }
    }

    // Explicit incoming connection approval dialog (never auto-trusts unknown senders)
    val tokens = AirLinkThemeTokens.current
    incomingRequest?.let { req ->
        AlertDialog(
            onDismissRequest = { viewModel.respondToIncoming(req.requestId, false) },
            title = { Text("Incoming Transfer", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${req.senderName} wants to send ${req.fileNames.size} file(s) (${FormatUtils.formatBytes(req.totalBytes)}).")
                    Text(
                        text = req.fileNames.take(3).joinToString(", ") +
                            if (req.fileNames.size > 3) " +${req.fileNames.size - 3} more" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    if (req.encrypted) {
                        Text(
                            text = "SAS Verification Code: ${req.verificationCode}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                            color = tokens.statusSuccess
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.respondToIncoming(req.requestId, true) }) {
                    Text("Accept")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.respondToIncoming(req.requestId, false) }) {
                    Text("Decline")
                }
            }
        )
    }
}
