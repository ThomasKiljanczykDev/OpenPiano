package dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl

import androidx.compose.runtime.Composable

/** Holds the window in landscape and lets the keyboard draw into the display cutout. */
@Composable
internal expect fun LockKeyboardWindow()
