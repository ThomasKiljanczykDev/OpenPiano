package dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.layout.LayoutCoordinates

internal actual fun touchSize(
    event: PointerEvent,
    change: PointerInputChange,
    coordinates: LayoutCoordinates?,
): Size = Size.Unspecified
