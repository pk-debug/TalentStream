package com.pawan.hirejetpack.presentation.state

import com.pawan.hirejetpack.domain.Job

/**
 * [SavedJobsUiState] — everything the Saved tab needs to render.
 *
 * Noob note: just a list of jobs — every job here is bookmarked, by
 * definition of how it's built (see [SavedJobsViewModel]).
 */
data class SavedJobsUiState(
    /** Jobs currently saved by the user. */
    val jobs: List<Job> = emptyList(),
    /** Whether saved jobs are still being loaded from storage. */
    val isLoading: Boolean = true
)