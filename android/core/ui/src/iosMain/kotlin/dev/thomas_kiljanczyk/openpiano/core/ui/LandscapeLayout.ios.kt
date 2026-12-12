package dev.thomas_kiljanczyk.openpiano.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
actual fun LandscapeLayout(modifier: Modifier, content: @Composable LandscapeLayoutScope.() -> Unit) {
    val scope = LandscapeLayoutScope(safeDrawing = WindowInsets.safeDrawing, displayCutout = WindowInsets.displayCutout)
    Box(modifier) { scope.content() }
}
