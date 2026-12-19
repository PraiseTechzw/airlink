package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.connection.ConnectionManager
import com.example.core.database.DiagnosticLogEntity
import com.example.core.database.TrustedDeviceEntity
import com.example.core.security.SecurityManager
import com.example.core.testing.HardwareTestLab
import com.example.data.repositories.AirLinkRepository
import com.example.domain.models.ActiveTransferState
import com.example.domain.models.ConnectionState
import com.example.domain.models.DiagnosticTestCategory
import com.example.domain.models.DiagnosticTestItem
import com.example.domain.models.DiscoveredDevice
import com.example.domain.models.FileCategory
import com.example.domain.models.HardwareCapabilities
import com.example.domain.models.IncomingTransferRequest
import com.example.domain.models.QrPairingPayload
import com.example.domain.models.SharedFileItem
import com.example.domain.models.TransferHistoryItem
import com.example.domain.models.UserSettings
import com.example.domain.models.VisibilityMode
import com.example.domain.models.WebShareSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AirLinkViewModel(
    val repository: AirLinkRepository,
    val connectionManager: ConnectionManager,
    val hardwareTestLab: HardwareTestLab? = null
) : ViewModel() {

    val settings: StateFlow<UserSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val capabilities: StateFlow<HardwareCapabilities> = connectionManager.capabilities
    val connectionState: StateFlow<ConnectionState> = connectionManager.connectionState
    val discoveredDevices: StateFlow<List<DiscoveredDevice>> = connectionManager.discoveredDevices
    val selectedPeer: StateFlow<DiscoveredDevice?> = connectionManager.selectedPeer
    val statusMessage: StateFlow<String> = connectionManager.statusMessage
    val activeTransfer: StateFlow<ActiveTransferState?> = connectionManager.activeTransfer
    val incomingRequest: StateFlow<IncomingTransferRequest?> = connectionManager.incomingRequest
    val webShareSession: StateFlow<WebShareSession> = connectionManager.webShareSession

    val transferHistory: StateFlow<List<TransferHistoryItem>> = repository.transferHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trustedDevices: StateFlow<List<TrustedDeviceEntity>> = repository.trustedDevices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val diagnosticLogs: StateFlow<List<DiagnosticLogEntity>> = connectionManager.logger.logs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedCategory = MutableStateFlow(FileCategory.RECENT)
    val selectedCategory: StateFlow<FileCategory> = _selectedCategory.asStateFlow()

    private val _pickedFiles = MutableStateFlow<List<SharedFileItem>>(emptyList())
    val pickedFiles: StateFlow<List<SharedFileItem>> = _pickedFiles.asStateFlow()

    private val _installedApps = MutableStateFlow<List<SharedFileItem>>(emptyList())
    val installedApps: StateFlow<List<SharedFileItem>> = _installedApps.asStateFlow()

    private val _savedAirLinkFiles = MutableStateFlow<List<SharedFileItem>>(emptyList())
    val savedAirLinkFiles: StateFlow<List<SharedFileItem>> = _savedAirLinkFiles.asStateFlow()

    private val _selectedFileIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedFileIds: StateFlow<Set<String>> = _selectedFileIds.asStateFlow()

    private val _qrString = MutableStateFlow<String?>(null)
    val qrString: StateFlow<String?> = _qrString.asStateFlow()

    private val _qrPayload = MutableStateFlow<QrPairingPayload?>(null)
    val qrPayload: StateFlow<QrPairingPayload?> = _qrPayload.asStateFlow()

    private val _qrValidationMessage = MutableStateFlow<String?>(null)
    val qrValidationMessage: StateFlow<String?> = _qrValidationMessage.asStateFlow()

    private val _pendingQrMatch = MutableStateFlow<Pair<QrPairingPayload, String>?>(null)
    val pendingQrMatch: StateFlow<Pair<QrPairingPayload, String>?> = _pendingQrMatch.asStateFlow()

    private val _selectedHistoryFilter = MutableStateFlow("All")
    val selectedHistoryFilter: StateFlow<String> = _selectedHistoryFilter.asStateFlow()

    private val _labTests = MutableStateFlow(hardwareTestLab?.initialCatalog().orEmpty())
    val labTests: StateFlow<List<DiagnosticTestItem>> = _labTests.asStateFlow()

    private val _isLabRunning = MutableStateFlow(false)
    val isLabRunning: StateFlow<Boolean> = _isLabRunning.asStateFlow()

    init {
        refreshFilesAndApps()
        refreshCapabilities()
    }

    fun refreshCapabilities() {
        connectionManager.refreshCapabilities()
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.settingsStore.setOnboardingCompleted(true)
        }
    }

    fun refreshFilesAndApps() {
        viewModelScope.launch {
            _savedAirLinkFiles.value = repository.loadAirLinkSavedFiles()
        }
        viewModelScope.launch {
            _installedApps.value = repository.loadInstalledShareableApps()
        }
        viewModelScope.launch {
            val persisted = repository.loadPersistedPickedFiles()
            if (persisted.isNotEmpty()) {
                val existingUris = _pickedFiles.value.map { it.uri }.toSet()
                val fresh = persisted.filterNot { existingUris.contains(it.uri) }
                if (fresh.isNotEmpty()) {
                    _pickedFiles.value = _pickedFiles.value + fresh
                }
            }
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = repository.loadInstalledShareableApps()
        }
    }

    fun addPickedUris(uris: List<Uri>, autoSelect: Boolean = true, persist: Boolean = true) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            if (persist) {
                uris.forEach { repository.takePersistableReadPermission(it) }
            }
            val resolved = uris.mapNotNull { repository.resolveFileMetadata(it) }
            if (resolved.isNotEmpty()) {
                val existingUris = _pickedFiles.value.map { it.uri }.toSet()
                val fresh = resolved.filterNot { existingUris.contains(it.uri) }
                _pickedFiles.value = fresh + _pickedFiles.value
                if (persist) {
                    repository.persistPickedUris(resolved.map { it.uri })
                }
                if (autoSelect) {
                    val matchedIds = _pickedFiles.value
                        .filter { item -> resolved.any { it.uri == item.uri } }
                        .map { it.id }
                    _selectedFileIds.value = _selectedFileIds.value + matchedIds
                }
            }
        }
    }

    fun shareTextNote(text: String, titleHint: String? = null) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            val item = repository.createSharedTextItem(cleaned, titleHint) ?: return@launch
            _pickedFiles.value = listOf(item) + _pickedFiles.value
            _selectedFileIds.value = _selectedFileIds.value + item.id
            _selectedCategory.value = FileCategory.DOCS
        }
    }

    fun addPickedFolderTree(treeUri: Uri, autoSelect: Boolean = true) {
        viewModelScope.launch {
            repository.takePersistableReadPermission(treeUri)
            val resolved = repository.resolveFolderTreeFiles(treeUri)
            if (resolved.isNotEmpty()) {
                val existingUris = _pickedFiles.value.map { it.uri }.toSet()
                val fresh = resolved.filterNot { existingUris.contains(it.uri) }
                _pickedFiles.value = fresh + _pickedFiles.value
                if (autoSelect) {
                    val matchedIds = _pickedFiles.value
                        .filter { item -> resolved.any { it.uri == item.uri } }
                        .map { it.id }
                    _selectedFileIds.value = _selectedFileIds.value + matchedIds
                }
            }
        }
    }

    fun setCategory(category: FileCategory) {
        _selectedCategory.value = category
    }

    fun toggleFileSelection(item: SharedFileItem) {
        if (!item.isExportable) return
        val current = _selectedFileIds.value.toMutableSet()
        if (!current.add(item.id)) current.remove(item.id)
        _selectedFileIds.value = current
    }

    fun allAvailableFiles(): List<SharedFileItem> {
        return (_pickedFiles.value + _savedAirLinkFiles.value + _installedApps.value)
            .distinctBy { it.id }
    }

    fun getSelectedFiles(): List<SharedFileItem> {
        val ids = _selectedFileIds.value
        return allAvailableFiles().filter { ids.contains(it.id) }
    }

    fun clearSelection() {
        _selectedFileIds.value = emptySet()
    }

    fun startDiscovery() = connectionManager.startDiscovery()
    fun stopDiscovery() = connectionManager.stopDiscovery()
    fun setNearbySharingEnabled(enabled: Boolean) = connectionManager.setNearbySharingEnabled(enabled)
    fun selectPeer(device: DiscoveredDevice) = connectionManager.selectPeer(device)
    fun initiateConnection(device: DiscoveredDevice) = connectionManager.initiateConnection(device)

    fun sendSelectedFiles(peer: DiscoveredDevice): Boolean {
        val files = getSelectedFiles()
        if (files.isEmpty()) return false
        connectionManager.sendFiles(peer, files)
        return true
    }

    fun respondToIncoming(requestId: String, accepted: Boolean) {
        connectionManager.transferEngine.respondToIncomingRequest(requestId, accepted)
    }

    fun togglePauseTransfer() = connectionManager.transferEngine.togglePause()
    fun cancelTransfer() = connectionManager.transferEngine.cancelActiveTransfer()
    fun clearActiveTransfer() = connectionManager.transferEngine.clearActiveTransfer()

    fun refreshQrCode() {
        val (encoded, payload) = connectionManager.generateCurrentQrPayloadString()
        _qrString.value = encoded
        _qrPayload.value = payload
        _qrValidationMessage.value = null
    }

    fun handleScannedQr(raw: String) {
        val selfId = connectionManager.deviceIdFlow.value
        when (val result = connectionManager.securityManager.validateQrPairingPayload(raw, selfId)) {
            is SecurityManager.QrValidationResult.Valid -> {
                _pendingQrMatch.value = result.payload to result.verificationCode
                _qrValidationMessage.value = null
            }
            is SecurityManager.QrValidationResult.Invalid -> {
                _qrValidationMessage.value = result.reason
            }
        }
    }

    fun confirmQrPairing() {
        val (payload, sas) = _pendingQrMatch.value ?: return
        connectionManager.pairFromQrPayload(payload, sas)
        _pendingQrMatch.value = null
    }

    fun dismissQrMatch() {
        _pendingQrMatch.value = null
    }

    fun startWebShare() {
        connectionManager.startWebShare(getSelectedFiles())
    }

    fun startInviteApkWebShare() {
        viewModelScope.launch {
            val selfApk = repository.exportSelfApkForInvite() ?: return@launch
            connectionManager.startWebShare(listOf(selfApk))
        }
    }

    fun prepareSelfApkForShare(onReady: (SharedFileItem) -> Unit) {
        viewModelScope.launch {
            val selfApk = repository.exportSelfApkForInvite() ?: return@launch
            onReady(selfApk)
        }
    }

    fun stopWebShare() = connectionManager.stopWebShare()

    fun setHistoryFilter(filter: String) {
        _selectedHistoryFilter.value = filter
    }

    fun deleteHistoryItem(id: String) {
        viewModelScope.launch { repository.deleteTransfer(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    fun updateDeviceName(name: String) {
        viewModelScope.launch { repository.settingsStore.updateDeviceName(name) }
    }

    fun updateVisibility(mode: VisibilityMode) {
        viewModelScope.launch { repository.settingsStore.updateVisibility(mode) }
    }

    fun updateAutoReceive(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateAutoReceive(enabled) }
    }

    fun updateEncryption(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateEncryption(enabled) }
    }

    fun updateSaveLocation(treeUri: String?, label: String) {
        viewModelScope.launch { repository.settingsStore.updateSaveLocation(treeUri, label) }
    }

    fun updateTransportPrefs(
        wifiDirect: Boolean? = null,
        localNetwork: Boolean? = null,
        ble: Boolean? = null,
        btFallback: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.settingsStore.updateTransportPreferences(wifiDirect, localNetwork, ble, btFallback)
        }
    }

    fun updateDarkTheme(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateDarkTheme(enabled) }
    }

    fun updateHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateHapticFeedback(enabled) }
    }

    fun updateReducedMotion(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateReducedMotion(enabled) }
    }

    fun runAllLabTests() {
        val lab = hardwareTestLab ?: return
        if (_isLabRunning.value) return
        viewModelScope.launch {
            _isLabRunning.value = true
            _labTests.value = lab.runAll()
            connectionManager.refreshCapabilities()
            _isLabRunning.value = false
        }
    }

    fun runLabCategory(category: DiagnosticTestCategory) {
        val lab = hardwareTestLab ?: return
        if (_isLabRunning.value) return
        viewModelScope.launch {
            _isLabRunning.value = true
            val updated = lab.runCategory(category).associateBy { it.id }
            _labTests.value = _labTests.value.map { updated[it.id] ?: it }
            connectionManager.refreshCapabilities()
            _isLabRunning.value = false
        }
    }

    fun removeTrustedDevice(id: String) {
        viewModelScope.launch { repository.removeTrustedDevice(id) }
    }

    fun clearDiagnosticLogs() {
        viewModelScope.launch { connectionManager.logger.clear() }
    }

    class Factory(
        private val repository: AirLinkRepository,
        private val connectionManager: ConnectionManager,
        private val hardwareTestLab: HardwareTestLab? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AirLinkViewModel(repository, connectionManager, hardwareTestLab) as T
        }
    }
}
