package com.pawan.hirejetpack.data

import com.pawan.hirejetpack.data.local.ApplicationStage
import kotlinx.coroutines.flow.Flow

/**
 * Contract for observing and updating submitted job applications.
 */
interface ApplicationRepository {
    val appliedJobIds: Flow<Set<String>>
    val applicationStages: Flow<Map<String, ApplicationStage>>

    /**
     * Saves a new application for a job.
     *
     * @param jobId Identifier of the job being applied to.
     * @return Success when saved, or a failure describing why it could not be saved.
     */
    suspend fun applyToJob(jobId: String): Result<Unit>

    /**
     * Changes the saved application stage for a job.
     *
     * @param jobId Identifier of the job application to update.
     * @param nextStage New stage to store.
     */
    suspend fun advanceStage(jobId: String, nextStage: ApplicationStage)

    /**
     * Checks whether the job already has an application.
     *
     * @param jobId Identifier of the job to check.
     * @return `true` when an application exists.
     */
    suspend fun isApplied(jobId: String): Boolean
}
