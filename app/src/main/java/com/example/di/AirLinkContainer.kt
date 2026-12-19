package com.example.di

import android.content.Context
import com.example.core.connection.ConnectionManager
import com.example.core.database.AirLinkDatabase
import com.example.core.diagnostics.DiagnosticLogger
import com.example.core.hardware.HardwareCapabilitiesManager
import com.example.core.hardware.HardwareCapabilityDetector
import com.example.core.hardware.HardwareRadioProbe
import com.example.core.security.SecurityManager
import com.example.core.testing.HardwareTestLab
import com.example.data.local.SettingsDataStore
import com.example.data.repositories.AirLinkRepository
import com.example.domain.models.HardwareCapabilities

/**
 * Compile-time safe dependency injection container providing singletons for AirLink.
 */
class AirLinkContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AirLinkDatabase = AirLinkDatabase.getInstance(appContext)
    val logger: DiagnosticLogger = DiagnosticLogger(database.diagnosticDao())
    val settingsDataStore: SettingsDataStore = SettingsDataStore(appContext)
    val securityManager: SecurityManager = SecurityManager(appContext)
    val capabilityDetector: HardwareCapabilityDetector = HardwareCapabilityDetector(appContext, securityManager)
    val capabilitiesManager: HardwareCapabilitiesManager = HardwareCapabilitiesManager(
        probe = object : HardwareRadioProbe {
            override fun probe(): HardwareCapabilities = capabilityDetector.detect()
        }
    )
    val hardwareTestLab: HardwareTestLab = HardwareTestLab(
        context = appContext,
        capabilitiesManager = capabilitiesManager,
        securityManager = securityManager
    )
    val repository: AirLinkRepository = AirLinkRepository(
        context = appContext,
        deviceDao = database.deviceDao(),
        transferDao = database.transferDao(),
        settingsStore = settingsDataStore
    )
    val connectionManager: ConnectionManager = ConnectionManager(
        context = appContext,
        repository = repository,
        securityManager = securityManager,
        capabilityDetector = capabilityDetector,
        logger = logger
    )
}
