package dev.thomas_kiljanczyk.openpiano.feature.settings.impl.ui

import androidx.compose.runtime.Composable

internal actual val isBluetoothMidiAvailable: Boolean = false

@Composable
internal actual fun rememberBluetoothPermissionRequest(onResult: (granted: Boolean) -> Unit): () -> Unit =
    { onResult(false) }
