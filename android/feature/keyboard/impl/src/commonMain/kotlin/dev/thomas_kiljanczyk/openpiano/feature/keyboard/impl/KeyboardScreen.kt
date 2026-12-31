package dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.thomas_kiljanczyk.onboard.tour.tourAnchor
import dev.thomas_kiljanczyk.openpiano.core.audio.AudioEngine
import dev.thomas_kiljanczyk.openpiano.core.audio.DEFAULT_VELOCITY
import dev.thomas_kiljanczyk.openpiano.core.midi.MidiOutputPort
import dev.thomas_kiljanczyk.openpiano.core.model.Note
import dev.thomas_kiljanczyk.openpiano.core.model.Piano
import dev.thomas_kiljanczyk.openpiano.core.ui.LandscapeLayout
import dev.thomas_kiljanczyk.openpiano.core.ui.tutorial.TourAnchor
import dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl.resources.Res
import dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl.resources.keyboard_arrow_left
import dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl.resources.keyboard_arrow_right
import dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl.resources.keyboard_double_arrow_left
import dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl.resources.keyboard_double_arrow_right
import dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl.resources.keyboard_key_down
import dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl.resources.keyboard_key_up
import dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl.resources.keyboard_octave_down
import dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl.resources.keyboard_octave_up
import dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl.resources.keyboard_overview
import dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl.resources.keyboard_settings
import dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl.resources.settings
import dev.zacsweers.metrox.viewmodel.metroViewModel
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

private val OVERVIEW_HEIGHT = 48.dp

const val PIANO_KEYBOARD_TEST_TAG = "piano_keyboard"

@Composable
fun KeyboardRoute(viewModel: KeyboardViewModel = metroViewModel(), onNavigateToSettings: () -> Unit) {
    LockKeyboardWindow()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LandscapeLayout {
        KeyboardScreen(
            uiState = uiState,
            engine = viewModel.audioEngine,
            midiOutputPort = viewModel.midiOutputPort,
            onShiftKeys = viewModel::shiftKeys,
            onLowestNoteChange = viewModel::setLowestNote,
            onOpenSettings = onNavigateToSettings,
            safeDrawing = safeDrawing,
            displayCutout = displayCutout,
        )
    }
}

@Composable
fun KeyboardScreen(
    uiState: KeyboardUiState,
    engine: AudioEngine,
    midiOutputPort: MidiOutputPort,
    onShiftKeys: (Int) -> Unit,
    onLowestNoteChange: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    safeDrawing: WindowInsets = WindowInsets.safeDrawing,
    displayCutout: WindowInsets = WindowInsets.displayCutout,
) {
    val midiOutputEnabled by rememberUpdatedState(
        uiState.settings.midiOutputEnabled || uiState.settings.bluetoothMidiOutputEnabled,
    )
    DisposableEffect(engine, midiOutputPort) {
        onDispose {
            engine.allNotesOff()
            if (midiOutputEnabled) midiOutputPort.allNotesOff()
        }
    }
    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.windowInsetsPadding(
                safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
            ),
        ) {
            KeyboardControls(uiState = uiState, onOpenSettings = onOpenSettings)
            OverviewRow(
                uiState = uiState,
                onShiftKeys = onShiftKeys,
                onLowestNoteChange = onLowestNoteChange,
            )
            if (!uiState.soundReady) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .windowInsetsPadding(
                    safeDrawing
                        .exclude(displayCutout)
                        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                )
                .tourAnchor(TourAnchor.KEYBOARD_KEYS)
                .testTag(PIANO_KEYBOARD_TEST_TAG),
        ) {
            PianoKeyboard(
                lowestNote = uiState.lowestNote,
                whiteKeyCount = uiState.settings.visibleWhiteKeys,
                labelMode = uiState.settings.labelMode,
                useAreaHitTest = uiState.useAreaHitTest,
                areaOverlapThreshold = uiState.areaOverlapThreshold,
                onNoteOn = {
                    engine.noteOn(it, DEFAULT_VELOCITY)
                    if (midiOutputEnabled) midiOutputPort.noteOn(it, DEFAULT_VELOCITY)
                },
                onNoteOff = {
                    engine.noteOff(it)
                    if (midiOutputEnabled) midiOutputPort.noteOff(it)
                },
            )
        }
    }
}

@Composable
private fun OverviewRow(
    uiState: KeyboardUiState,
    onShiftKeys: (Int) -> Unit,
    onLowestNoteChange: (Int) -> Unit,
) {
    val overviewDescription = stringResource(Res.string.keyboard_overview)
    Row(
        modifier = Modifier.fillMaxWidth().height(OVERVIEW_HEIGHT).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(modifier = Modifier.tourAnchor(TourAnchor.KEYBOARD_SHIFT_DOWN)) {
            ShiftButton(
                icon = Res.drawable.keyboard_double_arrow_left,
                description = stringResource(Res.string.keyboard_octave_down),
                enabled = uiState.canShiftDown,
                onClick = { onShiftKeys(-Piano.WHITE_KEYS_PER_OCTAVE) },
            )
            ShiftButton(
                icon = Res.drawable.keyboard_arrow_left,
                description = stringResource(Res.string.keyboard_key_down),
                enabled = uiState.canShiftDown,
                onClick = { onShiftKeys(-1) },
            )
        }
        KeyboardOverview(
            lowestNote = uiState.lowestNote,
            visibleWhiteKeys = uiState.settings.visibleWhiteKeys,
            onLowestNoteChange = onLowestNoteChange,
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 4.dp)
                .tourAnchor(TourAnchor.KEYBOARD_OVERVIEW)
                .semantics { contentDescription = overviewDescription },
        )
        Row(modifier = Modifier.tourAnchor(TourAnchor.KEYBOARD_SHIFT_UP)) {
            ShiftButton(
                icon = Res.drawable.keyboard_arrow_right,
                description = stringResource(Res.string.keyboard_key_up),
                enabled = uiState.canShiftUp,
                onClick = { onShiftKeys(1) },
            )
            ShiftButton(
                icon = Res.drawable.keyboard_double_arrow_right,
                description = stringResource(Res.string.keyboard_octave_up),
                enabled = uiState.canShiftUp,
                onClick = { onShiftKeys(Piano.WHITE_KEYS_PER_OCTAVE) },
            )
        }
    }
}

@Composable
private fun ShiftButton(
    icon: DrawableResource,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            imageVector = vectorResource(icon),
            contentDescription = description,
        )
    }
}

@Composable
private fun KeyboardControls(uiState: KeyboardUiState, onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = Note.fullName(uiState.lowestNote),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.tourAnchor(TourAnchor.KEYBOARD_LOWEST_NOTE),
        )
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onOpenSettings, modifier = Modifier.tourAnchor(TourAnchor.KEYBOARD_SETTINGS)) {
            Icon(
                imageVector = vectorResource(Res.drawable.settings),
                contentDescription = stringResource(Res.string.keyboard_settings),
            )
        }
    }
}
