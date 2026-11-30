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

    fun toggleBookmark(jobId: String) {
        viewModelScope.launch {
            bookmarkRepository.toggleBookmark(jobId)
        }
    }

    fun advanceStage(jobId: String) {
        val currentStage = uiState.value.stagesByJobId[jobId] ?: ApplicationStage.SUBMITTED
        viewModelScope.launch {
            applicationRepository.advanceStage(jobId, currentStage.next())
        }
    }
}
