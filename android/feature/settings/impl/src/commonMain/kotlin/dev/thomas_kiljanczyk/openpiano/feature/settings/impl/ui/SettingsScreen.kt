package dev.thomas_kiljanczyk.openpiano.feature.settings.impl.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.thomas_kiljanczyk.onboard.tour.LocalTourState
import dev.thomas_kiljanczyk.onboard.tour.tourAnchor
import dev.thomas_kiljanczyk.openpiano.core.data.model.KeyboardSettings
import dev.thomas_kiljanczyk.openpiano.core.midi.BluetoothMidiState
import dev.thomas_kiljanczyk.openpiano.core.model.KeyLabelMode
import dev.thomas_kiljanczyk.openpiano.core.model.ThemeMode
import dev.thomas_kiljanczyk.openpiano.core.model.TouchHitTestMode
import dev.thomas_kiljanczyk.openpiano.core.ui.tutorial.TourAnchor
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.domain.LanguageOption
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.domain.languageAutonym
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.Res
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.arrow_back
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.coffee
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_bluetooth_midi_bluetooth_off
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_bluetooth_midi_failed
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_bluetooth_midi_output
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_bluetooth_midi_permission_required
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_bluetooth_midi_unsupported
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_bluetooth_midi_waiting
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_donate
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_donate_summary
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_label_mode
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_label_mode_all
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_label_mode_c_only
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_label_mode_none
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_language
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_language_system_default
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_midi_output
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_midi_output_connected
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_midi_output_not_connected
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_navigate_up
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_privacy_policy
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_privacy_policy_summary
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_replay_tutorial
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_replay_tutorial_summary
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_reverb
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_section_general
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_section_keyboard
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_section_sound_midi
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_theme
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_theme_dark
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_theme_light
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_theme_system_default
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_title
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_touch_hit_test_mode
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_touch_hit_test_mode_area
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_touch_hit_test_mode_point
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_touch_hit_test_mode_unsupported
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_touch_precision
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_visible_keys
import dev.zacsweers.metrox.viewmodel.metroViewModel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

private const val DONATE_URL = "https://buymeacoffee.com/thomas.kiljanczyk.dev"
private const val PRIVACY_POLICY_URL = "https://thomaskiljanczykdev.github.io/OpenPiano/privacy/"

private val ReadableMaxWidth = 640.dp

@Composable
fun SettingsRoute(viewModel: SettingsViewModel = metroViewModel(), onNavigateUp: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // The app locale can change outside this screen (system App language, backup restore).
    LifecycleResumeEffect(currentLocalesKey()) {
        viewModel.refreshLanguage()
        onPauseOrDispose {}
    }
    val systemDefaultLabel = stringResource(Res.string.settings_language_system_default)
    val languageOptions = remember(viewModel.languageOptions, systemDefaultLabel) {
        viewModel.languageOptions.map { option ->
            option to (option.localeTag?.let(::languageAutonym) ?: systemDefaultLabel)
        }
    }
    SettingsScreen(
        uiState = uiState,
        language = viewModel.language,
        languageOptions = languageOptions,
        onLanguageChange = viewModel::selectLanguage,
        onThemeModeChange = viewModel::setThemeMode,
        onLabelModeChange = viewModel::setLabelMode,
        onVisibleWhiteKeysChange = viewModel::setVisibleWhiteKeys,
        onReverbEnabledChange = viewModel::setReverbEnabled,
        onMidiOutputEnabledChange = viewModel::setMidiOutputEnabled,
        onBluetoothMidiOutputEnabledChange = viewModel::setBluetoothMidiOutputEnabled,
        onTouchHitTestModeChange = viewModel::setTouchHitTestMode,
        onAreaOverlapThresholdPercentChange = viewModel::setAreaOverlapThresholdPercent,
        onReplayTutorial = {
            viewModel.replayTutorial()
            onNavigateUp()
        },
        onNavigateUp = onNavigateUp,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState?,
    language: LanguageOption,
    languageOptions: List<Pair<LanguageOption, String>>,
    onLanguageChange: (LanguageOption) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLabelModeChange: (KeyLabelMode) -> Unit,
    onVisibleWhiteKeysChange: (Int) -> Unit,
    onReverbEnabledChange: (Boolean) -> Unit,
    onMidiOutputEnabledChange: (Boolean) -> Unit,
    onBluetoothMidiOutputEnabledChange: (Boolean) -> Unit,
    onTouchHitTestModeChange: (TouchHitTestMode) -> Unit,
    onAreaOverlapThresholdPercentChange: (Int) -> Unit,
    onReplayTutorial: () -> Unit,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.arrow_back),
                            contentDescription = stringResource(Res.string.settings_navigate_up),
                        )
                    }
                },
            )
        },
    ) { contentPadding ->
        if (uiState == null) return@Scaffold
        SettingsCardGroupContent(
            modifier = Modifier.padding(contentPadding).padding(horizontal = 16.dp),
            uiState = uiState,
            language = language,
            languageOptions = languageOptions,
            onLanguageChange = onLanguageChange,
            onThemeModeChange = onThemeModeChange,
            onLabelModeChange = onLabelModeChange,
            onVisibleWhiteKeysChange = onVisibleWhiteKeysChange,
            onReverbEnabledChange = onReverbEnabledChange,
            onMidiOutputEnabledChange = onMidiOutputEnabledChange,
            onBluetoothMidiOutputEnabledChange = onBluetoothMidiOutputEnabledChange,
            onTouchHitTestModeChange = onTouchHitTestModeChange,
            onAreaOverlapThresholdPercentChange = onAreaOverlapThresholdPercentChange,
            onReplayTutorial = onReplayTutorial,
        )
    }
}

@Composable
private fun SettingsCardGroupContent(
    uiState: SettingsUiState,
    language: LanguageOption,
    languageOptions: List<Pair<LanguageOption, String>>,
    onLanguageChange: (LanguageOption) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLabelModeChange: (KeyLabelMode) -> Unit,
    onVisibleWhiteKeysChange: (Int) -> Unit,
    onReverbEnabledChange: (Boolean) -> Unit,
    onMidiOutputEnabledChange: (Boolean) -> Unit,
    onBluetoothMidiOutputEnabledChange: (Boolean) -> Unit,
    onTouchHitTestModeChange: (TouchHitTestMode) -> Unit,
    onAreaOverlapThresholdPercentChange: (Int) -> Unit,
    onReplayTutorial: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = ReadableMaxWidth),
    ) {
        KeyboardSection(
            uiState = uiState,
            onLabelModeChange = onLabelModeChange,
            onVisibleWhiteKeysChange = onVisibleWhiteKeysChange,
            onTouchHitTestModeChange = onTouchHitTestModeChange,
            onAreaOverlapThresholdPercentChange = onAreaOverlapThresholdPercentChange,
        )
        SoundMidiSection(
            uiState = uiState,
            onReverbEnabledChange = onReverbEnabledChange,
            onMidiOutputEnabledChange = onMidiOutputEnabledChange,
            onBluetoothMidiOutputEnabledChange = onBluetoothMidiOutputEnabledChange,
        )
        GeneralSection(
            uiState = uiState,
            language = language,
            languageOptions = languageOptions,
            onLanguageChange = onLanguageChange,
            onThemeModeChange = onThemeModeChange,
            onReplayTutorial = onReplayTutorial,
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun KeyboardSection(
    uiState: SettingsUiState,
    onLabelModeChange: (KeyLabelMode) -> Unit,
    onVisibleWhiteKeysChange: (Int) -> Unit,
    onTouchHitTestModeChange: (TouchHitTestMode) -> Unit,
    onAreaOverlapThresholdPercentChange: (Int) -> Unit,
) {
    SettingsCategory(title = stringResource(Res.string.settings_section_keyboard)) {
        SettingsCardGroup {
            item {
                SettingsSlider(
                    title = stringResource(Res.string.settings_visible_keys),
                    value = uiState.settings.visibleWhiteKeys,
                    valueRange = KeyboardSettings.VISIBLE_WHITE_KEYS_RANGE,
                    onValueChange = onVisibleWhiteKeysChange,
                    modifier = Modifier.tourAnchor(TourAnchor.SETTINGS_VISIBLE_KEYS),
                )
            }
            item {
                TouchHitTestModeRow(
                    mode = uiState.settings.touchHitTestMode,
                    supported = uiState.areaModeSupported,
                    onModeChange = onTouchHitTestModeChange,
                    modifier = Modifier.tourAnchor(TourAnchor.SETTINGS_TOUCH_MODE),
                )
            }
            item {
                TouchPrecisionRow(
                    visible = uiState.areaModeSupported &&
                        uiState.settings.touchHitTestMode == TouchHitTestMode.AREA,
                    value = uiState.settings.areaOverlapThresholdPercent,
                    onValueChange = onAreaOverlapThresholdPercentChange,
                )
            }
            item {
                LabelModeRow(labelMode = uiState.settings.labelMode, onLabelModeChange = onLabelModeChange)
            }
        }
    }
}

@Composable
private fun SoundMidiSection(
    uiState: SettingsUiState,
    onReverbEnabledChange: (Boolean) -> Unit,
    onMidiOutputEnabledChange: (Boolean) -> Unit,
    onBluetoothMidiOutputEnabledChange: (Boolean) -> Unit,
) {
    SettingsCategory(title = stringResource(Res.string.settings_section_sound_midi)) {
        SettingsCardGroup {
            item {
                SettingsCheckbox(
                    title = stringResource(Res.string.settings_reverb),
                    checked = uiState.settings.reverbEnabled,
                    onCheckedChange = onReverbEnabledChange,
                )
            }
            item {
                MidiOutputRow(
                    checked = uiState.settings.midiOutputEnabled,
                    connected = uiState.midiOutputConnected,
                    onCheckedChange = onMidiOutputEnabledChange,
                )
            }
            if (isBluetoothMidiAvailable) {
                item {
                    BluetoothMidiOutputRow(
                        checked = uiState.settings.bluetoothMidiOutputEnabled,
                        state = uiState.bluetoothMidiState,
                        onCheckedChange = onBluetoothMidiOutputEnabledChange,
                    )
                }
            }
        }
    }
}

@Composable
private fun GeneralSection(
    uiState: SettingsUiState,
    language: LanguageOption,
    languageOptions: List<Pair<LanguageOption, String>>,
    onLanguageChange: (LanguageOption) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onReplayTutorial: () -> Unit,
) {
    SettingsCategory(title = stringResource(Res.string.settings_section_general)) {
        SettingsCardGroup {
            item {
                SettingsRowWithRadioButtonGroupDialog(
                    title = stringResource(Res.string.settings_language),
                    value = language,
                    options = languageOptions,
                    onValueChange = onLanguageChange,
                )
            }
            item { ThemeModeRow(themeMode = uiState.themeMode, onThemeModeChange = onThemeModeChange) }
            item { ReplayTutorialRow(onClick = onReplayTutorial) }
            item { PrivacyPolicyRow() }
            item { DonateRow() }
        }
    }
}

@Composable
private fun TouchPrecisionRow(visible: Boolean, value: Int, onValueChange: (Int) -> Unit) {
    AnimatedVisibility(
        visible = visible || LocalTourState.current?.currentStep?.anchor == TourAnchor.SETTINGS_TOUCH_PRECISION,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        SettingsSlider(
            title = stringResource(Res.string.settings_touch_precision),
            value = value,
            valueRange = KeyboardSettings.AREA_OVERLAP_THRESHOLD_PERCENT_RANGE,
            onValueChange = onValueChange,
            valueLabel = { "$it%" },
            modifier = Modifier.tourAnchor(TourAnchor.SETTINGS_TOUCH_PRECISION),
        )
    }
}

@Composable
private fun ReplayTutorialRow(onClick: () -> Unit) {
    SettingsRowButton(
        title = stringResource(Res.string.settings_replay_tutorial),
        subtitle = stringResource(Res.string.settings_replay_tutorial_summary),
        onClick = onClick,
        modifier = Modifier.tourAnchor(TourAnchor.SETTINGS_REPLAY_TUTORIAL),
    )
}

@Composable
private fun PrivacyPolicyRow() {
    val uriHandler = LocalUriHandler.current
    SettingsRowButton(
        title = stringResource(Res.string.settings_privacy_policy),
        subtitle = stringResource(Res.string.settings_privacy_policy_summary),
        onClick = { uriHandler.openUriIfHandled(PRIVACY_POLICY_URL) },
    )
}

@Composable
private fun DonateRow() {
    val uriHandler = LocalUriHandler.current
    SettingsRowButton(
        title = stringResource(Res.string.settings_donate),
        subtitle = stringResource(Res.string.settings_donate_summary),
        onClick = { uriHandler.openUriIfHandled(DONATE_URL) },
        icon = vectorResource(Res.drawable.coffee),
    )
}

/** Android throws when no app handles the URL. */
private fun UriHandler.openUriIfHandled(url: String) {
    try {
        openUri(url)
    } catch (_: IllegalArgumentException) {
    }
}

@Composable
private fun ThemeModeRow(themeMode: ThemeMode, onThemeModeChange: (ThemeMode) -> Unit) {
    SettingsRowWithRadioButtonGroupDialog(
        title = stringResource(Res.string.settings_theme),
        value = themeMode,
        options = listOf(
            ThemeMode.SYSTEM to stringResource(Res.string.settings_theme_system_default),
            ThemeMode.LIGHT to stringResource(Res.string.settings_theme_light),
            ThemeMode.DARK to stringResource(Res.string.settings_theme_dark),
        ),
        onValueChange = onThemeModeChange,
    )
}

@Composable
private fun LabelModeRow(labelMode: KeyLabelMode, onLabelModeChange: (KeyLabelMode) -> Unit) {
    SettingsRowWithRadioButtonGroupDialog(
        title = stringResource(Res.string.settings_label_mode),
        value = labelMode,
        options = listOf(
            KeyLabelMode.NONE to stringResource(Res.string.settings_label_mode_none),
            KeyLabelMode.C_ONLY to stringResource(Res.string.settings_label_mode_c_only),
            KeyLabelMode.ALL to stringResource(Res.string.settings_label_mode_all),
        ),
        onValueChange = onLabelModeChange,
    )
}

@Composable
private fun TouchHitTestModeRow(
    mode: TouchHitTestMode,
    supported: Boolean,
    onModeChange: (TouchHitTestMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsRowWithRadioButtonGroupDialog(
        title = stringResource(Res.string.settings_touch_hit_test_mode),
        value = mode,
        options = listOf(
            TouchHitTestMode.POINT to stringResource(Res.string.settings_touch_hit_test_mode_point),
            TouchHitTestMode.AREA to stringResource(Res.string.settings_touch_hit_test_mode_area),
        ),
        onValueChange = onModeChange,
        modifier = modifier,
        enabled = supported,
        subtitle = if (supported) null else stringResource(Res.string.settings_touch_hit_test_mode_unsupported),
    )
}

@Composable
private fun MidiOutputRow(checked: Boolean, connected: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val status = stringResource(
        if (connected) Res.string.settings_midi_output_connected else Res.string.settings_midi_output_not_connected,
    )
    SettingsCheckbox(
        title = "${stringResource(Res.string.settings_midi_output)} ($status)",
        checked = checked,
        onCheckedChange = onCheckedChange,
    )
}

@Composable
private fun BluetoothMidiOutputRow(
    checked: Boolean,
    state: BluetoothMidiState,
    onCheckedChange: (Boolean) -> Unit,
) {
    var denied by rememberSaveable { mutableStateOf(false) }
    val requestPermission = rememberBluetoothPermissionRequest { granted ->
        denied = !granted
        if (granted) onCheckedChange(true)
    }
    val shownState = if (denied) BluetoothMidiState.PERMISSION_REQUIRED else state
    val title = stringResource(Res.string.settings_bluetooth_midi_output)
    val status = bluetoothMidiStatus(shownState)?.let { stringResource(it) }
    SettingsCheckbox(
        title = if (status == null) title else "$title ($status)",
        checked = checked,
        onCheckedChange = { enable -> if (enable) requestPermission() else onCheckedChange(false) },
    )
}

private fun bluetoothMidiStatus(state: BluetoothMidiState): StringResource? = when (state) {
    BluetoothMidiState.OFF -> null
    BluetoothMidiState.BLUETOOTH_OFF -> Res.string.settings_bluetooth_midi_bluetooth_off
    BluetoothMidiState.PERMISSION_REQUIRED -> Res.string.settings_bluetooth_midi_permission_required
    BluetoothMidiState.UNSUPPORTED -> Res.string.settings_bluetooth_midi_unsupported
    BluetoothMidiState.FAILED -> Res.string.settings_bluetooth_midi_failed
    BluetoothMidiState.WAITING -> Res.string.settings_bluetooth_midi_waiting
    BluetoothMidiState.CONNECTED -> Res.string.settings_midi_output_connected
}
