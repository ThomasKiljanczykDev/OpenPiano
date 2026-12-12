package dev.thomas_kiljanczyk.openpiano.feature.settings.impl.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

@Composable
internal actual fun currentLocalesKey(): Any = LocalConfiguration.current.locales
