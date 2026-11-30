package com.pawan.hirejetpack.presentation.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pawan.hirejetpack.data.ApplicationRepository
import com.pawan.hirejetpack.data.BookmarkRepository
import com.pawan.hirejetpack.data.JobRepository
import com.pawan.hirejetpack.data.local.ApplicationStage
import com.pawan.hirejetpack.domain.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * [ApplicationsViewModel] — observes applied jobs, CRM stages, and bookmarks from Room.
 *
 * @param bookmarkRepository Supplies the current saved-job identifiers and updates bookmarks.
 * @param applicationRepository Supplies applied jobs and their application stages.
 */
class ApplicationsViewModel(
    private val bookmarkRepository: BookmarkRepository,
    private val applicationRepository: ApplicationRepository
) : ViewModel() {

    private val allJobs: List<Job> = JobRepository.getJobs()

    val uiState: StateFlow<ApplicationsUiState> = combine(
        applicationRepository.appliedJobIds,
        applicationRepository.applicationStages,
        bookmarkRepository.bookmarkedIds
    ) { appliedIds, stages, bookmarkedIds ->
        ApplicationsUiState(
            jobs = allJobs.filter { it.id in appliedIds },
            bookmarkedIds = bookmarkedIds,
            stagesByJobId = stages,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ApplicationsUiState(isLoading = true)
    )

    /**
     * Toggles whether the given job is bookmarked.
     *
     * The storage update runs in the ViewModel's coroutine scope so the caller
     * can respond immediately without waiting for the database.
     *
     * @param jobId Identifier of the job to save or unsave.
     */
    fun toggleBookmark(jobId: String) {
        viewModelScope.launch {
            bookmarkRepository.toggleBookmark(jobId)
        }
    }

    /**
     * Advances a job to the next application stage and persists the new stage.
     *
     * Jobs without a stored stage are treated as newly submitted.
     *
     * @param jobId Identifier of the applied job to advance.
     */
    fun advanceStage(jobId: String) {
        val currentStage = uiState.value.stagesByJobId[jobId] ?: ApplicationStage.SUBMITTED
        viewModelScope.launch {
            applicationRepository.advanceStage(jobId, currentStage.next())
        }
    }
}
