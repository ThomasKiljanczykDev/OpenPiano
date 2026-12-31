package dev.thomas_kiljanczyk.openpiano.core.data.repository

import dev.thomas_kiljanczyk.openpiano.core.data.model.KeyboardSettings
import dev.thomas_kiljanczyk.openpiano.core.model.KeyLabelMode
import dev.thomas_kiljanczyk.openpiano.core.model.ThemeMode
import dev.thomas_kiljanczyk.openpiano.core.model.TouchHitTestMode
import kotlinx.coroutines.flow.Flow

// One setter per stored setting.
@Suppress("TooManyFunctions")
interface UserPreferencesRepository {

    val keyboardSettings: Flow<KeyboardSettings>

    val themeMode: Flow<ThemeMode>

    val tutorialCompletedVersion: Flow<Int>

    suspend fun setVisibleWhiteKeys(count: Int)

    suspend fun setLowestNote(midi: Int)

    suspend fun setLabelMode(mode: KeyLabelMode)

    suspend fun setReverbEnabled(enabled: Boolean)

    suspend fun setMidiOutputEnabled(enabled: Boolean)

    suspend fun setBluetoothMidiOutputEnabled(enabled: Boolean)

    suspend fun setTouchHitTestMode(mode: TouchHitTestMode)

    suspend fun setAreaOverlapThresholdPercent(percent: Int)

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setTutorialCompletedVersion(version: Int)

    /** Null when the user never picked a language. */
    suspend fun getLanguageTag(): String?

    suspend fun setLanguageTag(tag: String?)
}
