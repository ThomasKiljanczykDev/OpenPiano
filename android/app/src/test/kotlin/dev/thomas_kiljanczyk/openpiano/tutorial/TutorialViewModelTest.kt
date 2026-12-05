package dev.thomas_kiljanczyk.openpiano.tutorial

import dev.thomas_kiljanczyk.openpiano.core.model.tutorial.CURRENT_TUTORIAL_VERSION
import dev.thomas_kiljanczyk.openpiano.core.testing.FakeUserPreferencesRepository
import dev.thomas_kiljanczyk.openpiano.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TutorialViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeUserPreferencesRepository()

    private fun viewModel() = TutorialViewModel(repository)

    @Test
    fun `fresh install has the tour pending`() {
        assertTrue(viewModel().tourPending.value)
    }

    @Test
    fun `completed version has no tour pending`() {
        runTest { repository.setTutorialCompletedVersion(CURRENT_TUTORIAL_VERSION) }
        assertFalse(viewModel().tourPending.value)
    }

    @Test
    fun `finish records the version and clears the pending tour`() {
        val viewModel = viewModel()
        viewModel.finish()
        assertEquals(CURRENT_TUTORIAL_VERSION, repository.tutorialCompletedVersion.value)
        assertFalse(viewModel.tourPending.value)
    }

    @Test
    fun `replay after completion makes the tour pending again`() = runTest {
        val viewModel = viewModel()
        viewModel.finish()
        repository.setTutorialCompletedVersion(0)
        assertTrue(viewModel.tourPending.value)
    }
}
