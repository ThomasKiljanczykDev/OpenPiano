package dev.thomas_kiljanczyk.openpiano.core.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier

/** Insets for [LandscapeLayout] content to use in place of the [WindowInsets] companions. */
@Stable
class LandscapeLayoutScope internal constructor(
    val safeDrawing: WindowInsets,
    val displayCutout: WindowInsets,
)

/**
 * Lays out [content] in landscape.
 * On Android, a portrait phone window rotates the content a quarter turn,
 * for example in a predictive-back preview before a landscape lock applies.
 */
@Composable
expect fun LandscapeLayout(modifier: Modifier = Modifier, content: @Composable LandscapeLayoutScope.() -> Unit)
