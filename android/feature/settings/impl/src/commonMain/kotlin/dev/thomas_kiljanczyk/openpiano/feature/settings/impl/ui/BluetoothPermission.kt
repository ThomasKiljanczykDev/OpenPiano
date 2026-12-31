package dev.thomas_kiljanczyk.openpiano.feature.settings.impl.ui

import androidx.compose.runtime.Composable

internal expect val isBluetoothMidiAvailable: Boolean

/** Returns a function that asks for what Bluetooth MIDI needs, then calls [onResult]. */
@Composable
internal expect fun rememberBluetoothPermissionRequest(onResult: (granted: Boolean) -> Unit): () -> Unit
