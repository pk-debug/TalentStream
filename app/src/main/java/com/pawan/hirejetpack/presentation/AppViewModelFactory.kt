package com.pawan.hirejetpack.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pawan.hirejetpack.HireJetpackApp
import com.pawan.hirejetpack.ai.agent.AgentOrchestrator
import com.pawan.hirejetpack.data.ApplicationRepository
import com.pawan.hirejetpack.data.BookmarkRepository
import com.pawan.hirejetpack.presentation.state.AiCopilotViewModel
import com.pawan.hirejetpack.presentation.state.ApplicationsViewModel
import com.pawan.hirejetpack.presentation.state.HomeViewModel
import com.pawan.hirejetpack.presentation.state.JobDetailViewModel
import com.pawan.hirejetpack.presentation.state.SavedJobsViewModel

/**
 * Builds a factory that creates the app's dependency-backed ViewModels.
 *
 * A factory lets navigation request a ViewModel while this function supplies
 * the repositories and agent service that its constructor needs.
 *
 * @param bookmarkRepository Reads and updates the saved-job collection.
 * @param applicationRepository Reads and updates job applications.
 * @param agentOrchestrator Runs the Copilot's conversational agent.
 * @return A factory configured for the app's repository-backed ViewModels.
 */
fun appViewModelFactory(
    bookmarkRepository: BookmarkRepository,
    applicationRepository: ApplicationRepository,
    agentOrchestrator: AgentOrchestrator
): ViewModelProvider.Factory =
    viewModelFactory {
        initializer { HomeViewModel(bookmarkRepository) }
        initializer { SavedJobsViewModel(bookmarkRepository) }
        initializer { ApplicationsViewModel(bookmarkRepository, applicationRepository) }
        initializer { AiCopilotViewModel(agentOrchestrator) }
        initializer {
            val savedStateHandle = this.createSavedStateHandle()
            JobDetailViewModel(
                savedStateHandle = savedStateHandle,
                bookmarkRepository = bookmarkRepository,
                applicationRepository = applicationRepository
            )
        }
    }

/**
 * Gets and remembers a ViewModel factory built from the app's shared services.
 *
 * The factory is recreated only when one of its dependencies changes, avoiding
 * needless factory creation during Compose recomposition.
 *
 * @return The remembered factory used to create dependency-backed ViewModels.
 */
@Composable
fun rememberAppViewModelFactory(): ViewModelProvider.Factory {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as HireJetpackApp).appContainer
    val bookmarkRepository = appContainer.bookmarkRepository
    val applicationRepository = appContainer.applicationRepository
    val agentOrchestrator = appContainer.agentOrchestrator

    return remember(bookmarkRepository, applicationRepository, agentOrchestrator) {
        appViewModelFactory(bookmarkRepository, applicationRepository, agentOrchestrator)
    }
}
