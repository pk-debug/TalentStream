package com.pawan.hirejetpack.domain.usecase

import com.pawan.hirejetpack.data.BookmarkRepository
import com.pawan.hirejetpack.data.JobRepository
import com.pawan.hirejetpack.domain.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Combines bookmarked job identifiers with the current job catalog.
 *
 * @param bookmarkRepository Source of the changing set of bookmarked identifiers.
 * @param jobRepository Source of job details used to build the saved-job list.
 */
class GetSavedJobsUseCase(
    private val bookmarkRepository: BookmarkRepository,
    private val jobRepository: JobRepository = JobRepository
) {
    /**
     * Observes bookmarks and emits the corresponding jobs.
     *
     * The catalog is read when this function is called; bookmark updates are
     * then mapped into filtered lists as the returned flow emits.
     *
     * @return A flow of jobs whose identifiers are currently bookmarked.
     */
    operator fun invoke(): Flow<List<Job>> {
        val allJobs = jobRepository.getJobs()
        return bookmarkRepository.bookmarkedIds.map { bookmarkedIds ->
            allJobs.filter { it.id in bookmarkedIds }
        }
    }
}
