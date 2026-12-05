package dev.thomas_kiljanczyk.openpiano.tutorial

import androidx.annotation.StringRes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import dev.thomas_kiljanczyk.onboard.tour.TourCardPosition
import dev.thomas_kiljanczyk.onboard.tour.TourStep
import dev.thomas_kiljanczyk.openpiano.R
import dev.thomas_kiljanczyk.openpiano.core.ui.tutorial.TourAnchor
import dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl.navigation.KeyboardNavRoute
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.navigation.SettingsNavRoute
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.navigation.navigateToSettings

/** Remembered: Onboard compares steps by identity and keys its effects on them. */
@Composable
fun rememberTourSteps(navController: NavController): List<TourStep> = remember(navController) {
    val toKeyboard: () -> Unit = { navController.popBackStack(KeyboardNavRoute, inclusive = false) }

    keyboardSteps(toKeyboard) + settingsSteps(navController)
}

private fun keyboardSteps(toKeyboard: () -> Unit) =
    listOf(
        tourStep(
            key = "keyboard_welcome",
            titleRes = R.string.tour_keyboard_welcome_title,
            bodyRes = R.string.tour_keyboard_welcome_body,
            onEnter = toKeyboard,
        ),
        tourStep(
            key = "keyboard_keys",
            titleRes = R.string.tour_keyboard_keys_title,
            bodyRes = R.string.tour_keyboard_keys_body,
            anchors = listOf(TourAnchor.KEYBOARD_KEYS),
            cardPosition = TourCardPosition.Top,
            onEnter = toKeyboard,
        ),
        tourStep(
            key = "keyboard_overview",
            titleRes = R.string.tour_keyboard_overview_title,
            bodyRes = R.string.tour_keyboard_overview_body,
            anchors = listOf(TourAnchor.KEYBOARD_OVERVIEW),
            onEnter = toKeyboard,
        ),
        tourStep(
            key = "keyboard_shift",
            titleRes = R.string.tour_keyboard_shift_title,
            bodyRes = R.string.tour_keyboard_shift_body,
            anchors = listOf(TourAnchor.KEYBOARD_SHIFT_DOWN, TourAnchor.KEYBOARD_SHIFT_UP),
            onEnter = toKeyboard,
        ),
        tourStep(
            key = "keyboard_lowest_note",
            titleRes = R.string.tour_keyboard_lowest_note_title,
            bodyRes = R.string.tour_keyboard_lowest_note_body,
            anchors = listOf(TourAnchor.KEYBOARD_LOWEST_NOTE),
            onEnter = toKeyboard,
        ),
        tourStep(
            key = "keyboard_settings",
            titleRes = R.string.tour_keyboard_settings_title,
            bodyRes = R.string.tour_keyboard_settings_body,
            anchors = listOf(TourAnchor.KEYBOARD_SETTINGS),
            onEnter = toKeyboard,
        ),
    )

private fun settingsSteps(navController: NavController) =
    listOf(
        tourStep(
            key = "settings_intro",
            titleRes = R.string.tour_settings_intro_title,
            bodyRes = R.string.tour_settings_intro_body,
            onEnter = {
                if (navController.currentDestination?.hasRoute<SettingsNavRoute>() != true) {
                    navController.navigateToSettings()
                }
            },
        ),
        tourStep(
            key = "settings_visible_keys",
            titleRes = R.string.tour_settings_visible_keys_title,
            bodyRes = R.string.tour_settings_visible_keys_body,
            anchors = listOf(TourAnchor.SETTINGS_VISIBLE_KEYS),
        ),
        tourStep(
            key = "settings_touch_mode",
            titleRes = R.string.tour_settings_touch_mode_title,
            bodyRes = R.string.tour_settings_touch_mode_body,
            anchors = listOf(TourAnchor.SETTINGS_TOUCH_MODE),
        ),
        tourStep(
            key = "settings_touch_precision",
            titleRes = R.string.tour_settings_touch_precision_title,
            bodyRes = R.string.tour_settings_touch_precision_body,
            anchors = listOf(TourAnchor.SETTINGS_TOUCH_PRECISION),
        ),
        tourStep(
            key = "settings_replay",
            titleRes = R.string.tour_settings_replay_title,
            bodyRes = R.string.tour_settings_replay_body,
            anchors = listOf(TourAnchor.SETTINGS_REPLAY_TUTORIAL),
        ),
    )

private fun tourStep(
    key: String,
    @StringRes titleRes: Int,
    @StringRes bodyRes: Int,
    anchors: List<TourAnchor> = emptyList(),
    cardPosition: TourCardPosition = TourCardPosition.Auto,
    onEnter: () -> Unit = {},
) = TourStep(
    key = key,
    anchors = anchors,
    cardPosition = cardPosition,
    onEnter = onEnter,
    title = { Text(stringResource(titleRes)) },
    body = { Text(stringResource(bodyRes)) },
)
