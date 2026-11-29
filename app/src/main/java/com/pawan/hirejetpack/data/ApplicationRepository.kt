package com.pawan.hirejetpack.data

import com.pawan.hirejetpack.data.local.ApplicationStage
import kotlinx.coroutines.flow.Flow

/**
 * [ApplicationRepository] — the contract for managing applied jobs and their CRM stages.
 */
interface ApplicationRepository {
    val appliedJobIds: Flow<Set<String>>
    val applicationStages: Flow<Map<String, ApplicationStage>>
    suspend fun applyToJob(jobId: String): Result<Unit>
    suspend fun advanceStage(jobId: String, nextStage: ApplicationStage)
    suspend fun isApplied(jobId: String): Boolean
}
