package com.pawan.hirejetpack.presentation.state

import com.pawan.hirejetpack.data.local.ApplicationStage
import com.pawan.hirejetpack.domain.Job

/**
 * [ApplicationsUiState] — holds applied jobs, bookmark flags, and persisted CRM stages.
 */
/**
 * Snapshot of the data needed to draw the user's application list.
 *
 * @param jobs Jobs the user has applied to.
 * @param bookmarkedIds Identifiers of jobs that are also saved.
 * @param stagesByJobId Current application stage, keyed by job identifier.
 * @param isLoading Whether application data is still being collected.
 */
data class ApplicationsUiState(
    val jobs: List<Job> = emptyList(),
    val bookmarkedIds: Set<String> = emptySet(),
    val stagesByJobId: Map<String, ApplicationStage> = emptyMap(),
    val isLoading: Boolean = true
)
