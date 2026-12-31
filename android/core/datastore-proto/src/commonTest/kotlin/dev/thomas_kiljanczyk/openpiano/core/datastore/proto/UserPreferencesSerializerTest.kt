package dev.thomas_kiljanczyk.openpiano.core.datastore.proto

import androidx.datastore.core.CorruptionException
import kotlinx.coroutines.test.runTest
import okio.Buffer
import okio.ByteString
import okio.ByteString.Companion.decodeHex
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * `protoc` 4.36.2 output for [EXPECTED], the encoder of release 1.3.0 (protobuf-javalite 4.36.2):
 * `protoc --encode=dev.thomas_kiljanczyk.openpiano.core.datastore.proto.UserPreferences user_preferences.proto`.
 */
private val RELEASE_1_3_0_BYTES = "08151803203028023001380240284a0570742d425250035802".decodeHex()

/** Field 2 (`lowest_octave`, reserved) with value 4, as written by versions before the field was removed. */
private val RESERVED_FIELD_2 = "1004".decodeHex()

private val EXPECTED = UserPreferences(
    visible_white_keys = 21,
    label_mode = KeyLabelMode.LABEL_ALL,
    lowest_note = 48,
    reverb_state = ReverbState.REVERB_OFF,
    midi_output_enabled = true,
    touch_hit_test_mode = TouchHitTestMode.TOUCH_HIT_TEST_MODE_AREA,
    area_overlap_threshold_percent = 40,
    language_tag = "pt-BR",
    theme_mode = ThemeMode.THEME_MODE_DARK,
    tutorial_completed_version = 2,
)

class UserPreferencesSerializerTest {

    private suspend fun read(bytes: ByteString): UserPreferences =
        UserPreferencesSerializer.readFrom(Buffer().write(bytes))

    @Test
    fun readsFileOfRelease130() = runTest {
        assertEquals(EXPECTED, read(RELEASE_1_3_0_BYTES))
    }

    @Test
    fun writesSameBytesAsRelease130() = runTest {
        val sink = Buffer()
        UserPreferencesSerializer.writeTo(EXPECTED, sink)
        assertEquals(RELEASE_1_3_0_BYTES, sink.readByteString())
    }

    @Test
    fun keepsBluetoothMidiOutput() = runTest {
        val stored = EXPECTED.copy(bluetooth_midi_output_enabled = true)
        val sink = Buffer()
        UserPreferencesSerializer.writeTo(stored, sink)
        assertEquals(stored, read(sink.readByteString()))
    }

    @Test
    fun ignoresReservedField() = runTest {
        val decoded = read(Buffer().write(RESERVED_FIELD_2).write(RELEASE_1_3_0_BYTES).readByteString())
        assertEquals(EXPECTED.copy(unknownFields = decoded.unknownFields), decoded)
    }

    @Test
    fun emptyFileReadsAsDefault() = runTest {
        assertEquals(UserPreferencesSerializer.defaultValue, read(ByteString.EMPTY))
    }

    @Test
    fun truncatedFileThrowsCorruptionException() = runTest {
        assertFailsWith<CorruptionException> { read(RELEASE_1_3_0_BYTES.substring(0, 20)) }
    }
}
