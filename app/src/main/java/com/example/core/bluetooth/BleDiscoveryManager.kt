package com.example.core.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.ParcelUuid
import com.example.core.diagnostics.DiagnosticLogger
import com.example.core.permissions.PermissionManager
import com.example.data.protocols.AirLinkProtocol
import com.example.domain.models.DevicePlatform
import com.example.domain.models.DiscoveredDevice
import com.example.domain.models.TransportType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class BleDiscoveryManager(
    private val context: Context,
    private val logger: DiagnosticLogger,
    private val onDeviceFound: (DiscoveredDevice) -> Unit
) {
    private val serviceUuid = ParcelUuid(UUID.fromString(AirLinkProtocol.BLE_SERVICE_UUID_STRING))
    private val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private var scanner: BluetoothLeScanner? = null
    private var advertiser: BluetoothLeAdvertiser? = null

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _isAdvertising = MutableStateFlow(false)
    val isAdvertising: StateFlow<Boolean> = _isAdvertising.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            if (!PermissionManager.hasBluetoothPermissions(context)) return
            val record = result.scanRecord ?: return
            val serviceData = record.getServiceData(serviceUuid)
            val parsedName = serviceData?.let { String(it, Charsets.UTF_8) }?.takeIf { it.isNotBlank() }
                ?: runCatching { result.device.name }.getOrNull()
                ?: record.deviceName
                ?: "AirLink BLE Device"

            val parts = parsedName.split("|", limit = 2)
            val deviceId = if (parts.size == 2) "ble-${parts[0]}" else "ble-${result.device.address}"
            val displayName = if (parts.size == 2) parts[1].take(40) else parsedName.take(40)

            onDeviceFound(
                DiscoveredDevice(
                    id = deviceId,
                    name = displayName,
                    platform = DevicePlatform.ANDROID,
                    availableTransports = setOf(TransportType.BLE_DISCOVERY, TransportType.BLUETOOTH_RFCOMM),
                    primaryTransport = TransportType.BLE_DISCOVERY,
                    bluetoothAddress = result.device.address,
                    rssi = result.rssi,
                    lastSeenMillis = System.currentTimeMillis()
                )
            )
        }

        override fun onScanFailed(errorCode: Int) {
            _isScanning.value = false
            val msg = "BLE scan failed (code $errorCode)"
            _lastError.value = msg
            logger.warn("BLE", msg)
        }
    }

    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
            _isAdvertising.value = true
            _lastError.value = null
            logger.info("BLE", "Advertising started")
        }

        override fun onStartFailure(errorCode: Int) {
            _isAdvertising.value = false
            val msg = "BLE advertise failed (code $errorCode)"
            _lastError.value = msg
            logger.warn("BLE", msg)
        }
    }

    @SuppressLint("MissingPermission")
    fun startScanning(): Boolean {
        if (!PermissionManager.hasBluetoothPermissions(context)) {
            _lastError.value = "Bluetooth scan permission required."
            return false
        }
        val adapter = btManager?.adapter
        if (adapter == null || !adapter.isEnabled) {
            _lastError.value = "Bluetooth is turned off."
            return false
        }
        scanner = adapter.bluetoothLeScanner
        val activeScanner = scanner ?: run {
            _lastError.value = "BLE scanner unavailable on this device."
            return false
        }
        if (_isScanning.value) return true
        return runCatching {
            val filter = ScanFilter.Builder().setServiceUuid(serviceUuid).build()
            val settings = ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build()
            activeScanner.startScan(listOf(filter), settings, scanCallback)
            _isScanning.value = true
            _lastError.value = null
            logger.info("BLE", "Scanning started for AirLink UUID")
            true
        }.getOrElse { err ->
            _lastError.value = err.localizedMessage ?: "BLE scan could not start."
            logger.error("BLE", "Failed to start BLE scan", err)
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScanning() {
        if (!_isScanning.value) return
        runCatching {
            if (PermissionManager.hasBluetoothPermissions(context)) {
                scanner?.stopScan(scanCallback)
            }
        }
        _isScanning.value = false
        logger.info("BLE", "Scanning stopped")
    }

    @SuppressLint("MissingPermission")
    fun startAdvertising(deviceId: String, deviceName: String): Boolean {
        if (!PermissionManager.hasBleAdvertisePermission(context) ||
            !PermissionManager.hasBluetoothPermissions(context)
        ) {
            _lastError.value = "Bluetooth advertise permission required."
            return false
        }
        val adapter = btManager?.adapter
        if (adapter == null || !adapter.isEnabled) {
            return false
        }
        advertiser = adapter.bluetoothLeAdvertiser
        val activeAdvertiser = advertiser ?: run {
            logger.warn("BLE", "Peripheral advertising not supported by hardware")
            return false
        }
        if (_isAdvertising.value) stopAdvertising()
        return runCatching {
            val shortId = deviceId.takeLast(6)
            val compactName = deviceName.replace("|", "").take(12)
            val payloadBytes = "$shortId|$compactName".toByteArray(Charsets.UTF_8)
            val settings = AdvertiseSettings.Builder()
                .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
                .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
                .setConnectable(false)
                .build()
            val data = AdvertiseData.Builder()
                .setIncludeDeviceName(false)
                .addServiceUuid(serviceUuid)
                .addServiceData(serviceUuid, payloadBytes)
                .build()
            activeAdvertiser.startAdvertising(settings, data, advertiseCallback)
            true
        }.getOrElse { err ->
            _lastError.value = err.localizedMessage ?: "BLE advertising failed."
            logger.error("BLE", "Failed to start BLE advertising", err)
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopAdvertising() {
        if (!_isAdvertising.value) return
        runCatching {
            if (PermissionManager.hasBleAdvertisePermission(context)) {
                advertiser?.stopAdvertising(advertiseCallback)
            }
        }
        _isAdvertising.value = false
        logger.info("BLE", "Advertising stopped")
    }

    fun shutdown() {
        stopScanning()
        stopAdvertising()
    }
}
