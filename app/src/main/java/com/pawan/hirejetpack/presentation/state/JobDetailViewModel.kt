package com.pawan.hirejetpack.presentation.state

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pawan.hirejetpack.data.ApplicationRepository
import com.pawan.hirejetpack.data.BookmarkRepository
import com.pawan.hirejetpack.data.JobRepository
import com.pawan.hirejetpack.domain.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * [JobDetailViewModel] — owns the state for a single job's detail screen:
 * the job itself, its application status, and its bookmark status.
 *
 * Persisted Application Status:
 * Backed by [ApplicationRepository] and [BookmarkRepository] via Room database,
 * ensuring application status and bookmarks survive process death.
 *
 * @param savedStateHandle Supplies the job identifier from the navigation route.
 * @param bookmarkRepository Reads and updates the user's saved jobs.
 * @param applicationRepository Reads and updates application records.
 */
class JobDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val bookmarkRepository: BookmarkRepository,
    private val applicationRepository: ApplicationRepository
) : ViewModel() {

    private val jobId: String? = savedStateHandle["jobId"]
    private val job: Job? = jobId?.let { JobRepository.getJobById(it) }

    private val _uiState = MutableStateFlow<JobDetailUiState>(
        if (job != null) JobDetailUiState.Loading else JobDetailUiState.NotFound
    )
    val uiState: StateFlow<JobDetailUiState> = _uiState.asStateFlow()

    init {
        if (job != null) {
            viewModelScope.launch {
                combine(
                    bookmarkRepository.bookmarkedIds,
                    applicationRepository.appliedJobIds
                ) { bookmarkedIds, appliedIds ->
                    val isBookmarked = job.id in bookmarkedIds
                    val isApplied = job.id in appliedIds
                    isBookmarked to isApplied
                }.collect { (isBookmarked, isApplied) ->
                    val current = _uiState.value
                    _uiState.value = when (current) {
                        JobDetailUiState.Loading -> JobDetailUiState.Found(
                            job = job,
                            isBookmarked = isBookmarked,
                            applicationStatus = if (isApplied) {
                                ApplicationStatus.Applied
                            } else {
                                ApplicationStatus.Idle
                            }
                        )
                        is JobDetailUiState.Found -> current.copy(
                            isBookmarked = isBookmarked,
                            applicationStatus = if (isApplied) {
                                ApplicationStatus.Applied
                            } else {
                                current.applicationStatus
                            }
                        )
                        JobDetailUiState.NotFound -> current
                    }
                }
            }
        }
    }

    /**
     * Submits an application for the loaded job and updates its visible status.
     *
     * The call is ignored unless the job is loaded and its status is Idle or
     * Failed. It first shows Submitting, then records Applied or a readable
     * failure message when the repository finishes.
     */
    fun applyToJob() {
        val currentState = _uiState.value
        if (currentState !is JobDetailUiState.Found) return
        if (
            currentState.applicationStatus != ApplicationStatus.Idle &&
            currentState.applicationStatus !is ApplicationStatus.Failed
        ) return

        _uiState.value = currentState.copy(applicationStatus = ApplicationStatus.Submitting)

        viewModelScope.launch {
            val result = try {
                applicationRepository.applyToJob(currentState.job.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
            val latest = _uiState.value
            if (latest is JobDetailUiState.Found) {
                _uiState.value = if (result.isSuccess) {
                    latest.copy(applicationStatus = ApplicationStatus.Applied)
                } else {
                    latest.copy(
                        applicationStatus = ApplicationStatus.Failed(
                            result.exceptionOrNull()?.message ?: "Application could not be submitted."
                        )
                    )
                }
            }
        }
    }

    /**
     * Toggles the loaded job's saved status using the repository.
     *
     * Does nothing when the route did not contain a valid job.
     */
    fun toggleBookmark() {
        job?.let {
            viewModelScope.launch {
                bookmarkRepository.toggleBookmark(it.id)
            }
        }
    }
}
