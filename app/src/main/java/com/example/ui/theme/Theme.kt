package com.example.ui.theme

import androidx.compose.runtime.Composable
import com.example.core.designsystem.AirLinkTheme

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    AirLinkTheme(darkTheme = darkTheme, content = content)
}
