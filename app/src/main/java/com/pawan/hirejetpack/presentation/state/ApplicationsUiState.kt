package com.pawan.hirejetpack.presentation.state

import com.pawan.hirejetpack.data.local.ApplicationStage
import com.pawan.hirejetpack.domain.Job

/**
 * [ApplicationsUiState] — holds applied jobs, bookmark flags, and persisted CRM stages.
 */
data class ApplicationsUiState(
    val jobs: List<Job> = emptyList(),
    val bookmarkedIds: Set<String> = emptySet(),
    val stagesByJobId: Map<String, ApplicationStage> = emptyMap(),
    val isLoading: Boolean = true
)
