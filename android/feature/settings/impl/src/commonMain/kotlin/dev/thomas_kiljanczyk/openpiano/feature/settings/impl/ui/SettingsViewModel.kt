package dev.thomas_kiljanczyk.openpiano.feature.settings.impl.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.thomas_kiljanczyk.openpiano.core.data.repository.UserPreferencesRepository
import dev.thomas_kiljanczyk.openpiano.core.data.touch.TouchAreaSupport
import dev.thomas_kiljanczyk.openpiano.core.midi.BluetoothMidiController
import dev.thomas_kiljanczyk.openpiano.core.midi.MidiOutputRouting
import dev.thomas_kiljanczyk.openpiano.core.model.KeyLabelMode
import dev.thomas_kiljanczyk.openpiano.core.model.ThemeMode
import dev.thomas_kiljanczyk.openpiano.core.model.TouchHitTestMode
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.domain.LanguageOption
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.domain.LanguageOptionsProvider
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.domain.LocaleManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@ViewModelKey
@ContributesIntoMap(AppScope::class)
class SettingsViewModel(
    languageOptionsProvider: LanguageOptionsProvider,
    private val localeManager: LocaleManager,
    private val settingsRepository: UserPreferencesRepository,
    touchAreaSupport: TouchAreaSupport,
    midiOutputRouting: MidiOutputRouting,
    bluetoothMidiController: BluetoothMidiController,
) : ViewModel() {

    val languageOptions: List<LanguageOption> = languageOptionsProvider.options()

    var language: LanguageOption by mutableStateOf(localeManager.getSavedLanguage())
        private set

    /** Null until the first stored settings arrive, so the screen never renders placeholder defaults. */
    val uiState: StateFlow<SettingsUiState?> =
        combine(
            settingsRepository.keyboardSettings,
            midiOutputRouting.usbConnected,
            flowOf(touchAreaSupport.isSupported),
            settingsRepository.themeMode,
            bluetoothMidiController.state,
            ::SettingsUiState,
        )
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = null,
            )

    fun selectLanguage(option: LanguageOption) {
        localeManager.updateLanguage(option)
        refreshLanguage()
    }

    fun refreshLanguage() {
        language = localeManager.getSavedLanguage()
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setLabelMode(mode: KeyLabelMode) {
        viewModelScope.launch { settingsRepository.setLabelMode(mode) }
    }

    fun setVisibleWhiteKeys(count: Int) {
        viewModelScope.launch { settingsRepository.setVisibleWhiteKeys(count) }
    }

    fun setReverbEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setReverbEnabled(enabled) }
    }

    fun setMidiOutputEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setMidiOutputEnabled(enabled) }
    }

    fun setBluetoothMidiOutputEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setBluetoothMidiOutputEnabled(enabled) }
    }

    fun setTouchHitTestMode(mode: TouchHitTestMode) {
        viewModelScope.launch { settingsRepository.setTouchHitTestMode(mode) }
    }

    fun setAreaOverlapThresholdPercent(percent: Int) {
        viewModelScope.launch { settingsRepository.setAreaOverlapThresholdPercent(percent) }
    }

    fun replayTutorial() {
        viewModelScope.launch { settingsRepository.setTutorialCompletedVersion(0) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
