package com.nida.nexora.ui

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val light = lightColorScheme(
    primary = Color(0xFF7C6BC4), background = Color(0xFFF6F3F6), surface = Color(0xFFF6F3F6),
    surfaceVariant = Color(0xFFEDE9EE), surfaceContainerHighest = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF), secondaryContainer = Color(0xFFDDD6F3), primaryContainer = Color(0xFFDDD6F3)
)
private val dark = darkColorScheme(
    primary = Color(0xFFA27CF5), onPrimary = Color.White, background = Color(0xFF0E0B24), surface = Color(0xFF0E0B24),
    surfaceVariant = Color(0xFF1D1842), surfaceContainerHighest = Color(0xFF1D1842),
    surfaceContainer = Color(0xFF141033), secondaryContainer = Color(0xFF3D2C78), primaryContainer = Color(0xFF3D2C78)
)

@Composable
fun NexoraTheme(isDark: Boolean, content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (isDark) dark else light, content = content)
