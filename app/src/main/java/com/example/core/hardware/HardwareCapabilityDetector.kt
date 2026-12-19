package com.example.core.hardware

import android.app.ActivityManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.nfc.NfcManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import com.example.core.security.SecurityManager
import com.example.domain.models.HardwareCapabilities
import java.net.Inet4Address
import java.net.NetworkInterface

class HardwareCapabilityDetector(
    private val context: Context,
    private val securityManager: SecurityManager
) {
    fun detect(): HardwareCapabilities {
        val pm = context.packageManager
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val btAdapter = btManager?.adapter
        val bleFeature = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
        val btEnabled = runCatching { btAdapter?.isEnabled == true }.getOrDefault(false)
        val bleScan = btEnabled && bleFeature &&
            runCatching { btAdapter?.bluetoothLeScanner != null }.getOrDefault(false)
        val bleAdvertise = btEnabled && bleFeature &&
            runCatching { btAdapter?.bluetoothLeAdvertiser != null }.getOrDefault(false)

        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val wifiPresent = pm.hasSystemFeature(PackageManager.FEATURE_WIFI)
        val wifiEnabled = runCatching { wifiManager?.isWifiEnabled == true }.getOrDefault(false)
        val wifiDirect = pm.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT)
        val wifi5Ghz = runCatching { wifiManager?.is5GHzBandSupported == true }.getOrDefault(false)
        val wifi6Ghz = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { wifiManager?.is6GHzBandSupported == true }.getOrDefault(false)
        } else {
            false
        }

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeCaps = runCatching {
            cm?.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        }.getOrNull()

        val networkConnected = activeCaps?.let { caps ->
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        } ?: false

        val transportLabel = when {
            activeCaps == null -> "Disconnected"
            activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular (no LAN)"
            activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "Bluetooth"
            else -> "Connected"
        }

        val wifiInfo: WifiInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            (activeCaps?.transportInfo as? WifiInfo)
        } else {
            @Suppress("DEPRECATION")
            runCatching { wifiManager?.connectionInfo }.getOrNull()
        }
        val linkSpeed = wifiInfo?.linkSpeed?.takeIf { it > 0 }
        val frequency = wifiInfo?.frequency?.takeIf { it > 0 }

        val nfcManager = context.getSystemService(Context.NFC_SERVICE) as? NfcManager
        val nfcAdapter = runCatching { nfcManager?.defaultAdapter }.getOrNull()
        val nfcPresent = nfcAdapter != null || pm.hasSystemFeature(PackageManager.FEATURE_NFC)
        val nfcEnabled = runCatching { nfcAdapter?.isEnabled == true }.getOrDefault(false)

        val localIp = findLocalIpv4Address()
        val gmsNearby = isPlayServicesPresent()
        val cameraPresent = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        val availableBytes = runCatching {
            val dir = context.getExternalFilesDir(null) ?: Environment.getDataDirectory()
            val stat = StatFs(dir.absolutePath)
            stat.availableBytes
        }.getOrDefault(0L)

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        runCatching { am?.getMemoryInfo(memInfo) }

        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPercent = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batterySaver = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)

        return HardwareCapabilities(
            bluetoothPresent = btAdapter != null,
            bluetoothEnabled = btEnabled,
            bleScanSupported = bleScan,
            bleAdvertiseSupported = bleAdvertise,
            wifiPresent = wifiPresent,
            wifiEnabled = wifiEnabled,
            wifiDirectSupported = wifiDirect,
            wifi5GhzSupported = wifi5Ghz,
            wifi6GhzSupported = wifi6Ghz,
            wifiLinkSpeedMbps = linkSpeed,
            wifiFrequencyMhz = frequency,
            nfcPresent = nfcPresent,
            nfcEnabled = nfcEnabled,
            localIpAddress = localIp,
            networkConnected = networkConnected || localIp != null,
            networkTransportLabel = transportLabel,
            nearbyPlayServicesAvailable = gmsNearby,
            cameraPresent = cameraPresent,
            keystoreAvailable = securityManager.isKeystoreAvailable,
            availableStorageBytes = availableBytes,
            totalRamBytes = memInfo.totalMem,
            availableRamBytes = memInfo.availMem,
            batteryPercent = batteryPercent,
            isCharging = isCharging,
            isBatterySaverOn = batterySaver
        )
    }

    fun findLocalIpv4Address(): String? {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            var fallback: String? = null
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                for (addr in intf.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (intf.name.startsWith("wlan") || intf.name.startsWith("p2p") || intf.name.startsWith("eth")) {
                            return ip
                        }
                        if (fallback == null) fallback = ip
                    }
                }
            }
            fallback
        }.getOrNull()
    }

    private fun isPlayServicesPresent(): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo("com.google.android.gms", 0)
            true
        }.getOrDefault(false)
    }
}
