package com.example.data.local

import android.content.Context
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.models.UserSettings
import com.example.domain.models.VisibilityMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.airLinkDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "airlink_settings"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val DEVICE_ID = stringPreferencesKey("device_id")
        val DEVICE_NAME = stringPreferencesKey("device_name")
        val VISIBILITY = stringPreferencesKey("visibility")
        val AUTO_RECEIVE = booleanPreferencesKey("auto_receive")
        val ENCRYPTION = booleanPreferencesKey("encryption_enabled")
        val SAVE_TREE_URI = stringPreferencesKey("save_tree_uri")
        val SAVE_LABEL = stringPreferencesKey("save_label")
        val PREFER_WIFI_DIRECT = booleanPreferencesKey("prefer_wifi_direct")
        val PREFER_LOCAL_NETWORK = booleanPreferencesKey("prefer_local_network")
        val PREFER_BLE = booleanPreferencesKey("prefer_ble")
        val ALLOW_BT_FALLBACK = booleanPreferencesKey("allow_bt_fallback")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val NEARBY_SHARING_ENABLED = booleanPreferencesKey("nearby_sharing_enabled")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback_enabled")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val PICKED_FILE_URIS = stringSetPreferencesKey("picked_file_uris")
    }

    val settingsFlow: Flow<UserSettings> = context.airLinkDataStore.data.map { prefs ->
        val defaultName = Build.MODEL?.takeIf { it.isNotBlank() } ?: "Android Device"
        val visibility = runCatching {
            VisibilityMode.valueOf(prefs[Keys.VISIBILITY] ?: VisibilityMode.EVERYONE.name)
        }.getOrDefault(VisibilityMode.EVERYONE)

        UserSettings(
            deviceName = prefs[Keys.DEVICE_NAME]?.takeIf { it.isNotBlank() } ?: defaultName,
            visibility = visibility,
            autoReceive = prefs[Keys.AUTO_RECEIVE] ?: false,
            encryptionEnabled = prefs[Keys.ENCRYPTION] ?: true,
            customSaveTreeUri = prefs[Keys.SAVE_TREE_URI],
            customSaveLabel = prefs[Keys.SAVE_LABEL] ?: "Downloads / AirLink",
            preferWifiDirect = prefs[Keys.PREFER_WIFI_DIRECT] ?: true,
            preferLocalNetwork = prefs[Keys.PREFER_LOCAL_NETWORK] ?: true,
            preferBleDiscovery = prefs[Keys.PREFER_BLE] ?: true,
            allowBluetoothFallback = prefs[Keys.ALLOW_BT_FALLBACK] ?: true,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            nearbySharingEnabled = prefs[Keys.NEARBY_SHARING_ENABLED] ?: true,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false
        )
    }

    suspend fun getOrCreateDeviceId(): String {
        val current = context.airLinkDataStore.data.first()[Keys.DEVICE_ID]
        if (!current.isNullOrBlank()) return current
        val created = "al-${UUID.randomUUID().toString().replace("-", "").take(16)}"
        context.airLinkDataStore.edit { it[Keys.DEVICE_ID] = created }
        return created
    }

    suspend fun updateDeviceName(name: String) {
        val clean = name.trim().take(40)
        if (clean.isEmpty()) return
        context.airLinkDataStore.edit { it[Keys.DEVICE_NAME] = clean }
    }

    suspend fun updateVisibility(mode: VisibilityMode) {
        context.airLinkDataStore.edit { it[Keys.VISIBILITY] = mode.name }
    }

    suspend fun updateAutoReceive(enabled: Boolean) {
        context.airLinkDataStore.edit { it[Keys.AUTO_RECEIVE] = enabled }
    }

    suspend fun updateEncryption(enabled: Boolean) {
        context.airLinkDataStore.edit { it[Keys.ENCRYPTION] = enabled }
    }

    suspend fun updateSaveLocation(treeUri: String?, label: String) {
        context.airLinkDataStore.edit {
            if (treeUri == null) it.remove(Keys.SAVE_TREE_URI)
            else it[Keys.SAVE_TREE_URI] = treeUri
            it[Keys.SAVE_LABEL] = label
        }
    }

    suspend fun updateTransportPreferences(
        wifiDirect: Boolean? = null,
        localNetwork: Boolean? = null,
        ble: Boolean? = null,
        btFallback: Boolean? = null
    ) {
        context.airLinkDataStore.edit { prefs ->
            wifiDirect?.let { prefs[Keys.PREFER_WIFI_DIRECT] = it }
            localNetwork?.let { prefs[Keys.PREFER_LOCAL_NETWORK] = it }
            ble?.let { prefs[Keys.PREFER_BLE] = it }
            btFallback?.let { prefs[Keys.ALLOW_BT_FALLBACK] = it }
        }
    }

    suspend fun updateDarkTheme(enabled: Boolean) {
        context.airLinkDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.airLinkDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setNearbySharingEnabled(enabled: Boolean) {
        context.airLinkDataStore.edit { it[Keys.NEARBY_SHARING_ENABLED] = enabled }
    }

    suspend fun updateHapticFeedback(enabled: Boolean) {
        context.airLinkDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun updateReducedMotion(enabled: Boolean) {
        context.airLinkDataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun getPickedFileUris(): Set<String> {
        return context.airLinkDataStore.data.first()[Keys.PICKED_FILE_URIS].orEmpty()
    }

    suspend fun savePickedFileUris(uris: Set<String>) {
        context.airLinkDataStore.edit { prefs ->
            prefs[Keys.PICKED_FILE_URIS] = uris.take(120).toSet()
        }
    }
}
