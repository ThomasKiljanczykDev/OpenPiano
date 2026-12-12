package dev.thomas_kiljanczyk.openpiano.feature.settings.impl.ui

import androidx.compose.runtime.Composable

/** Changes when the app locale changes, so effects keyed on it run again. */
@Composable
internal expect fun currentLocalesKey(): Any
