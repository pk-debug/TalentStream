package com.pawan.hirejetpack.domain.usecase

import com.pawan.hirejetpack.data.ApplicationRepository
import kotlinx.coroutines.flow.Flow

/**
 * Validates and coordinates job application actions for the domain layer.
 *
 * @param applicationRepository Storage contract used to submit and observe applications.
 */
class ApplyToJobUseCase(
    private val applicationRepository: ApplicationRepository
) {
    val appliedJobIds: Flow<Set<String>> = applicationRepository.appliedJobIds

    /**
     * Submits an application unless the supplied job identifier is blank.
     *
     * @param jobId Identifier of the job to apply for.
     * @return Success when saved, or a failure describing validation or storage problems.
     */
    suspend operator fun invoke(jobId: String): Result<Unit> {
        if (jobId.isBlank()) {
            return Result.failure(IllegalArgumentException("Job ID cannot be blank"))
        }
        return applicationRepository.applyToJob(jobId)
    }

    /**
     * Checks whether an application exists for a job.
     *
     * @param jobId Identifier of the job to check.
     * @return `true` when the candidate has applied to this job.
     */
    suspend fun isApplied(jobId: String): Boolean {
        return applicationRepository.isApplied(jobId)
    }
}
