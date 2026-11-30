package com.pawan.hirejetpack.presentation.state

import com.pawan.hirejetpack.domain.Job

/**
 * [JobDetailUiState] — Single Source of Truth for the Job Detail screen.
 *
 * OOP Concept: Abstraction & Polymorphism
 * A sealed interface again, same reasoning as [LoginUiState]: the UI
 * polymorphically renders Loading / Found / NotFound instead of juggling
 * a nullable `Job?` plus a separate boolean flag that could disagree with
 * each other.
 */
sealed interface JobDetailUiState {
    /** A valid job identifier was received, but its saved state is not ready yet. */
    object Loading : JobDetailUiState
    /** The requested job exists and is ready to display. */
    data class Found(
        /** Job details shown on the screen. */
        val job: Job,
        /** Current application progress for this job. */
        val applicationStatus: ApplicationStatus = ApplicationStatus.Idle,
        /** Whether the job is in the user's saved jobs. */
        val isBookmarked: Boolean = false
    ) : JobDetailUiState
    /** The requested job identifier was missing or did not match a known job. */
    object NotFound : JobDetailUiState
}