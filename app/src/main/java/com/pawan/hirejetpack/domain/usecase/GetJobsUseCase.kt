package com.pawan.hirejetpack.domain.usecase

import com.pawan.hirejetpack.data.JobRepository
import com.pawan.hirejetpack.domain.Job

/**
 * Provides the domain operations for listing jobs and finding one by identifier.
 *
 * @param jobRepository Source of job data; defaults to the app's standard repository.
 */
class GetJobsUseCase(
    private val jobRepository: JobRepository = JobRepository
) {
    /**
     * Returns the repository's current job listings.
     *
     * @return All jobs currently available from the repository.
     */
    operator fun invoke(): List<Job> {
        return jobRepository.getJobs()
    }

    /**
     * Finds one job by its stable identifier.
     *
     * @param id Identifier to search for.
     * @return The matching job, or `null` when it is not present.
     */
    fun getJobById(id: String): Job? {
        return jobRepository.getJobById(id)
    }
}
