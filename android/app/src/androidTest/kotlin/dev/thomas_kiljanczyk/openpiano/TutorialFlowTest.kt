package dev.thomas_kiljanczyk.openpiano

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.thomas_kiljanczyk.onboard.tour.TourTestTags
import dev.thomas_kiljanczyk.openpiano.core.model.tutorial.CURRENT_TUTORIAL_VERSION
import dev.thomas_kiljanczyk.openpiano.core.testing.AudioEvent
import dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl.PIANO_KEYBOARD_TEST_TAG
import dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl.resources.keyboard_settings
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.settings_replay_tutorial
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl.resources.Res as KeyboardRes
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources.Res as SettingsRes

private const val STEP_COUNT = 11
private const val FIRST_SETTINGS_STEP = 7
private const val KEY_TAP_X_FRACTION = 0.3f
private const val KEY_TAP_Y_FRACTION = 0.9f

private val TITLES = listOf(
    R.string.tour_keyboard_welcome_title,
    R.string.tour_keyboard_keys_title,
    R.string.tour_keyboard_overview_title,
    R.string.tour_keyboard_shift_title,
    R.string.tour_keyboard_lowest_note_title,
    R.string.tour_keyboard_settings_title,
    R.string.tour_settings_intro_title,
    R.string.tour_settings_visible_keys_title,
    R.string.tour_settings_touch_mode_title,
    R.string.tour_settings_touch_precision_title,
    R.string.tour_settings_replay_title,
)

@RunWith(AndroidJUnit4::class)
class TutorialFlowTest {

    private val app: OpenPianoTestApplication = ApplicationProvider.getApplicationContext()

    private val freshGraphRule = object : ExternalResource() {
        override fun before() = app.resetGraph()
    }

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(freshGraphRule).around(composeRule)

    private val repository get() = app.graph.fakeRepository

    private val engine get() = app.graph.fakeAudioEngine

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun str(id: Int, vararg args: Any) = context.getString(id, *args)

    private fun str(resource: StringResource) = runBlocking { getString(resource) }

    private fun assertStep(index: Int) {
        composeRule.onNodeWithText(str(TITLES[index - 1])).assertExists()
        composeRule.onNodeWithTag(TourTestTags.STEP_COUNTER).assertExists()
    }

    private fun keyboardComposed(): Boolean = composeRule
        .onAllNodes(hasTestTag(PIANO_KEYBOARD_TEST_TAG), useUnmergedTree = true)
        .fetchSemanticsNodes().isNotEmpty()

    private fun assertKeyboardComposed(expected: Boolean) {
        composeRule.waitUntil(WAIT_MS) { keyboardComposed() == expected }
    }

    private fun clickNext() = composeRule.onNodeWithTag(TourTestTags.NEXT).performClick()

    private fun clickSkip() = composeRule.onNodeWithTag(TourTestTags.SKIP).performClick()

    private fun tapKeysArea() = composeRule.onRoot().performTouchInput {
        click(Offset(width * KEY_TAP_X_FRACTION, height * KEY_TAP_Y_FRACTION))
    }

    private fun advanceTo(step: Int) {
        repeat(step - 1) { clickNext() }
        assertStep(step)
    }

    @Test
    fun freshInstallShowsFirstStep() {
        assertStep(1)
    }

    @Test
    fun walkingAllStepsHopsToSettingsAndBackToKeyboard() {
        assertStep(1)
        for (step in 2..STEP_COUNT) {
            clickNext()
            assertStep(step)
            assertKeyboardComposed(expected = step < FIRST_SETTINGS_STEP)
        }

        clickNext()

        composeRule.onNodeWithTag(PIANO_KEYBOARD_TEST_TAG).assertExists()
        composeRule.onNodeWithTag(TourTestTags.CARD).assertDoesNotExist()
        assertEquals(CURRENT_TUTORIAL_VERSION, repository.tutorialCompletedVersion.value)
    }

    @Test
    fun skipOnSettingsStepReturnsToKeyboardAndRecordsVersion() {
        advanceTo(8)
        assertKeyboardComposed(expected = false)

        clickSkip()

        composeRule.onNodeWithTag(PIANO_KEYBOARD_TEST_TAG).assertExists()
        assertEquals(CURRENT_TUTORIAL_VERSION, repository.tutorialCompletedVersion.value)
    }

    @Test
    fun replayFromSettingsRestartsAtFirstStep() {
        clickSkip()
        composeRule.onNodeWithContentDescription(str(KeyboardRes.string.keyboard_settings)).performClick()

        composeRule.onNodeWithText(str(SettingsRes.string.settings_replay_tutorial)).performScrollTo().performClick()

        assertStep(1)
        assertKeyboardComposed(expected = true)
        assertTrue(repository.tutorialCompletedVersion.value < CURRENT_TUTORIAL_VERSION)
    }

    @Test
    fun tapsDuringTourDoNotReachKeys() {
        advanceTo(2)
        tapKeysArea()
        composeRule.waitForIdle()

        assertTrue(engine.events.none { it is AudioEvent.NoteOn })
        assertStep(2)

        clickSkip()
        tapKeysArea()
        composeRule.waitForIdle()

        assertTrue(engine.events.any { it is AudioEvent.NoteOn })
    }

    private companion object {
        const val WAIT_MS = 5_000L
    }
}
