package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.AirLinkTheme
import com.example.ui.navigation.AirLinkNavHost
import com.example.ui.viewmodel.AirLinkViewModel

class MainActivity : ComponentActivity() {

    private var pendingShareIntent by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureShareIntent(intent)

        val app = application as AirLinkApplication
        val factory = AirLinkViewModel.Factory(
            repository = app.container.repository,
            connectionManager = app.container.connectionManager,
            hardwareTestLab = app.container.hardwareTestLab
        )
        val viewModel = ViewModelProvider(this, factory)[AirLinkViewModel::class.java]

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            AirLinkTheme(
                darkTheme = settings.darkTheme,
                hapticsEnabled = settings.hapticFeedbackEnabled,
                reducedMotion = settings.reducedMotion
            ) {
                AirLinkNavHost(
                    viewModel = viewModel,
                    sharedIntent = pendingShareIntent,
                    onSharedIntentHandled = { pendingShareIntent = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        captureShareIntent(intent)
    }

    private fun captureShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND || intent?.action == Intent.ACTION_SEND_MULTIPLE) {
            pendingShareIntent = intent
        }
    }
}
