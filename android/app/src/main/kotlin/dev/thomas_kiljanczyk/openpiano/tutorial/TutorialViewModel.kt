package dev.thomas_kiljanczyk.openpiano.tutorial

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.thomas_kiljanczyk.openpiano.core.data.repository.UserPreferencesRepository
import dev.thomas_kiljanczyk.openpiano.core.model.tutorial.CURRENT_TUTORIAL_VERSION
import dev.thomas_kiljanczyk.openpiano.core.model.tutorial.shouldShowTutorial
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@ViewModelKey
@ContributesIntoMap(AppScope::class)
class TutorialViewModel(private val repository: UserPreferencesRepository) : ViewModel() {

    /** Turns true again on replay, which stores version 0. */
    val tourPending: StateFlow<Boolean> = repository.tutorialCompletedVersion
        .map(::shouldShowTutorial)
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun finish() {
        viewModelScope.launch { repository.setTutorialCompletedVersion(CURRENT_TUTORIAL_VERSION) }
    }
}
