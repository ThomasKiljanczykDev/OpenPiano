package dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl

import android.view.MotionEvent
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.layout.LayoutCoordinates

@OptIn(ExperimentalComposeUiApi::class)
internal actual fun touchSize(
    event: PointerEvent,
    change: PointerInputChange,
    coordinates: LayoutCoordinates?,
): Size {
    val motionEvent = event.motionEvent ?: return Size.Unspecified
    val index = motionPointerIndex(motionEvent, change, coordinates)
    return if (index < 0) Size.Unspecified else Size(motionEvent.getTouchMajor(index), motionEvent.getTouchMinor(index))
}

/**
 * Compose's PointerId is synthetic and [PointerEvent.changes] holds only pointers hitting this node,
 * so the MotionEvent pointer is matched by nearest position in root coordinates.
 */
private fun motionPointerIndex(
    motionEvent: MotionEvent,
    change: PointerInputChange,
    coordinates: LayoutCoordinates?,
): Int {
    if (coordinates == null || !coordinates.isAttached) return -1
    val target = coordinates.localToRoot(change.position)
    var best = -1
    var bestDistance = Float.MAX_VALUE
    for (i in 0 until motionEvent.pointerCount) {
        val dx = motionEvent.getX(i) - target.x
        val dy = motionEvent.getY(i) - target.y
        val distance = dx * dx + dy * dy
        if (distance < bestDistance) {
            bestDistance = distance
            best = i
        }
    }
    return best
}
