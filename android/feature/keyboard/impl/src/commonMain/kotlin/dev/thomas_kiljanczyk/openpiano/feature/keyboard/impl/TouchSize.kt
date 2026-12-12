package dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.layout.LayoutCoordinates

/**
 * The contact ellipse of [change] in pixels: width is the major axis, height the minor axis.
 * [Size.Unspecified] when the platform does not report it. Runs in the touch-to-sound path.
 */
internal expect fun touchSize(
    event: PointerEvent,
    change: PointerInputChange,
    coordinates: LayoutCoordinates?,
): Size
