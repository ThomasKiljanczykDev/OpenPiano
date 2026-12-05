package dev.thomas_kiljanczyk.openpiano

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import dev.thomas_kiljanczyk.onboard.tour.TourHost
import dev.thomas_kiljanczyk.onboard.tour.rememberTourState
import dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl.navigation.KeyboardNavRoute
import dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl.navigation.keyboardScreen
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.navigation.navigateToSettings
import dev.thomas_kiljanczyk.openpiano.feature.settings.impl.navigation.settingsScreen
import dev.thomas_kiljanczyk.openpiano.tutorial.TutorialViewModel
import dev.thomas_kiljanczyk.openpiano.tutorial.rememberTourSteps

@Composable
fun OpenPianoNavHost(tutorialViewModel: TutorialViewModel = hiltViewModel()) {
    val navController = rememberNavController()
    val tour = rememberTourState(rememberTourSteps(navController))

    val tourPending by tutorialViewModel.tourPending.collectAsStateWithLifecycle()
    // A restored state is already running; starting it again would rewind it.
    LaunchedEffect(tourPending) {
        if (tourPending && !tour.isRunning) tour.start()
    }

    TourHost(
        state = tour,
        onFinish = {
            tutorialViewModel.finish()
            navController.popBackStack(KeyboardNavRoute, inclusive = false)
        },
    ) {
        NavHost(
            navController = navController,
            startDestination = KeyboardNavRoute,
        ) {
            keyboardScreen(onNavigateToSettings = { navController.navigateToSettings() })
            settingsScreen(onNavigateUp = navController::popBackStack)
        }
    }
}
