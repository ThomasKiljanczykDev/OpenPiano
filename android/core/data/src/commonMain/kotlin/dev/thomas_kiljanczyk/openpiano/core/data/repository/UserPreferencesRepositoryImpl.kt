package dev.thomas_kiljanczyk.openpiano.core.data.repository

import androidx.datastore.core.DataStore
import dev.thomas_kiljanczyk.openpiano.core.common.logWarning
import dev.thomas_kiljanczyk.openpiano.core.data.model.KeyboardSettings
import dev.thomas_kiljanczyk.openpiano.core.datastore.proto.UserPreferences
import dev.thomas_kiljanczyk.openpiano.core.model.KeyLabelMode
import dev.thomas_kiljanczyk.openpiano.core.model.ThemeMode
import dev.thomas_kiljanczyk.openpiano.core.model.TouchHitTestMode
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import okio.IOException
import dev.thomas_kiljanczyk.openpiano.core.datastore.proto.KeyLabelMode as KeyLabelModeProto
import dev.thomas_kiljanczyk.openpiano.core.datastore.proto.ReverbState as ReverbStateProto
import dev.thomas_kiljanczyk.openpiano.core.datastore.proto.ThemeMode as ThemeModeProto
import dev.thomas_kiljanczyk.openpiano.core.datastore.proto.TouchHitTestMode as TouchHitTestModeProto

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class UserPreferencesRepositoryImpl(private val dataStore: DataStore<UserPreferences>) : UserPreferencesRepository {

    private val preferences: Flow<UserPreferences> = flow {
        var emittedAny = false
        dataStore.data
            .retryWhen { cause, attempt ->
                if (cause !is IOException) return@retryWhen false
                logWarning(TAG, "Reading user preferences failed", cause)
                if (!emittedAny) emit(UserPreferences())
                delay(retryDelayMillis(attempt))
                true
            }
            .collect {
                emittedAny = true
                emit(it)
            }
    }

    override val keyboardSettings: Flow<KeyboardSettings> =
        preferences.map(UserPreferences::toDomain).distinctUntilChanged()

    override val themeMode: Flow<ThemeMode> =
        preferences.map { it.theme_mode.toDomain() ?: ThemeMode.SYSTEM }.distinctUntilChanged()

    override val tutorialCompletedVersion: Flow<Int> =
        preferences.map { it.tutorial_completed_version }.distinctUntilChanged()

    override suspend fun setVisibleWhiteKeys(count: Int) {
        val clamped = count.coerceIn(KeyboardSettings.VISIBLE_WHITE_KEYS_RANGE)
        update { stored ->
            stored.copy(
                visible_white_keys = clamped,
                lowest_note = KeyboardSettings.clampLowestNote(stored.toDomain().lowestNote, clamped),
            )
        }
    }

    override suspend fun setLowestNote(midi: Int) {
        update { stored ->
            val visible = stored.toDomain().visibleWhiteKeys
            stored.copy(lowest_note = KeyboardSettings.clampLowestNote(midi, visible))
        }
    }

    override suspend fun setLabelMode(mode: KeyLabelMode) {
        update { it.copy(label_mode = mode.toProto()) }
    }

    override suspend fun setReverbEnabled(enabled: Boolean) {
        update { it.copy(reverb_state = enabled.toReverbStateProto()) }
    }

    override suspend fun setMidiOutputEnabled(enabled: Boolean) {
        update { it.copy(midi_output_enabled = enabled) }
    }

    override suspend fun setBluetoothMidiOutputEnabled(enabled: Boolean) {
        update { it.copy(bluetooth_midi_output_enabled = enabled) }
    }

    override suspend fun setTouchHitTestMode(mode: TouchHitTestMode) {
        update { it.copy(touch_hit_test_mode = mode.toProto()) }
    }

    override suspend fun setAreaOverlapThresholdPercent(percent: Int) {
        val clamped = percent.coerceIn(KeyboardSettings.AREA_OVERLAP_THRESHOLD_PERCENT_RANGE)
        update { it.copy(area_overlap_threshold_percent = clamped) }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        update { it.copy(theme_mode = mode.toProto()) }
    }

    override suspend fun setTutorialCompletedVersion(version: Int) {
        update { it.copy(tutorial_completed_version = version) }
    }

    override suspend fun getLanguageTag(): String? =
        try {
            dataStore.data.first().language_tag.ifEmpty { null }
        } catch (e: IOException) {
            logWarning(TAG, "Reading language failed", e)
            null
        }

    override suspend fun setLanguageTag(tag: String?) {
        update { it.copy(language_tag = tag.orEmpty()) }
    }

    private suspend fun update(transform: (UserPreferences) -> UserPreferences) {
        try {
            dataStore.updateData { transform(it) }
        } catch (e: IOException) {
            logWarning(TAG, "Writing user preferences failed", e)
        }
    }
}

private const val TAG = "UserPreferencesRepo"
private const val INITIAL_RETRY_DELAY_MILLIS = 500L
private const val MAX_RETRY_DELAY_MILLIS = 30_000L
private const val MAX_BACKOFF_SHIFT = 6

private fun retryDelayMillis(attempt: Long): Long =
    (INITIAL_RETRY_DELAY_MILLIS shl attempt.coerceAtMost(MAX_BACKOFF_SHIFT.toLong()).toInt())
        .coerceAtMost(MAX_RETRY_DELAY_MILLIS)

private fun UserPreferences.toDomain(): KeyboardSettings {
    val defaults = KeyboardSettings.DEFAULT
    val visible = visible_white_keys.takeIf { it != 0 }?.coerceIn(KeyboardSettings.VISIBLE_WHITE_KEYS_RANGE)
        ?: defaults.visibleWhiteKeys
    val lowest = lowest_note.takeIf { it != 0 } ?: defaults.lowestNote
    return KeyboardSettings(
        visibleWhiteKeys = visible,
        lowestNote = KeyboardSettings.clampLowestNote(lowest, visible),
        labelMode = label_mode.toDomain() ?: defaults.labelMode,
        reverbEnabled = reverb_state.toDomain() ?: defaults.reverbEnabled,
        midiOutputEnabled = midi_output_enabled,
        bluetoothMidiOutputEnabled = bluetooth_midi_output_enabled,
        touchHitTestMode = touch_hit_test_mode.toDomain() ?: defaults.touchHitTestMode,
        areaOverlapThresholdPercent = area_overlap_threshold_percent.takeIf { it != 0 }
            ?.coerceIn(KeyboardSettings.AREA_OVERLAP_THRESHOLD_PERCENT_RANGE)
            ?: defaults.areaOverlapThresholdPercent,
    )
}

private fun KeyLabelModeProto.toDomain(): KeyLabelMode? = when (this) {
    KeyLabelModeProto.LABEL_NONE -> KeyLabelMode.NONE
    KeyLabelModeProto.LABEL_C_ONLY -> KeyLabelMode.C_ONLY
    KeyLabelModeProto.LABEL_ALL -> KeyLabelMode.ALL
    KeyLabelModeProto.LABEL_UNSPECIFIED -> null
}

private fun KeyLabelMode.toProto(): KeyLabelModeProto = when (this) {
    KeyLabelMode.NONE -> KeyLabelModeProto.LABEL_NONE
    KeyLabelMode.C_ONLY -> KeyLabelModeProto.LABEL_C_ONLY
    KeyLabelMode.ALL -> KeyLabelModeProto.LABEL_ALL
}

private fun ReverbStateProto.toDomain(): Boolean? = when (this) {
    ReverbStateProto.REVERB_ON -> true
    ReverbStateProto.REVERB_OFF -> false
    ReverbStateProto.REVERB_UNSPECIFIED -> null
}

private fun Boolean.toReverbStateProto(): ReverbStateProto =
    if (this) ReverbStateProto.REVERB_ON else ReverbStateProto.REVERB_OFF

private fun TouchHitTestModeProto.toDomain(): TouchHitTestMode? = when (this) {
    TouchHitTestModeProto.TOUCH_HIT_TEST_MODE_POINT -> TouchHitTestMode.POINT
    TouchHitTestModeProto.TOUCH_HIT_TEST_MODE_AREA -> TouchHitTestMode.AREA
    TouchHitTestModeProto.TOUCH_HIT_TEST_MODE_UNSPECIFIED -> null
}

private fun TouchHitTestMode.toProto(): TouchHitTestModeProto = when (this) {
    TouchHitTestMode.POINT -> TouchHitTestModeProto.TOUCH_HIT_TEST_MODE_POINT
    TouchHitTestMode.AREA -> TouchHitTestModeProto.TOUCH_HIT_TEST_MODE_AREA
}

private fun ThemeModeProto.toDomain(): ThemeMode? = when (this) {
    ThemeModeProto.THEME_MODE_SYSTEM -> ThemeMode.SYSTEM
    ThemeModeProto.THEME_MODE_LIGHT -> ThemeMode.LIGHT
    ThemeModeProto.THEME_MODE_DARK -> ThemeMode.DARK
    ThemeModeProto.THEME_MODE_UNSPECIFIED -> null
}

private fun ThemeMode.toProto(): ThemeModeProto = when (this) {
    ThemeMode.SYSTEM -> ThemeModeProto.THEME_MODE_SYSTEM
    ThemeMode.LIGHT -> ThemeModeProto.THEME_MODE_LIGHT
    ThemeMode.DARK -> ThemeModeProto.THEME_MODE_DARK
}
