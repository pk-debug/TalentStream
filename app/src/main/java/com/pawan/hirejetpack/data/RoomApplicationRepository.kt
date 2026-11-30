package com.pawan.hirejetpack.data

import com.pawan.hirejetpack.data.local.ApplicationDao
import com.pawan.hirejetpack.data.local.ApplicationEntity
import com.pawan.hirejetpack.data.local.ApplicationStage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Stores applications in Room and exposes them through the repository contract.
 *
 * Both application records and their stages survive app process restarts.
 *
 * @param dao Room data access object used for application reads and writes.
 */
class RoomApplicationRepository(
    private val dao: ApplicationDao
) : ApplicationRepository {

    override val appliedJobIds: Flow<Set<String>> =
        dao.getAll().map { list -> list.map { it.jobId }.toSet() }

    override val applicationStages: Flow<Map<String, ApplicationStage>> =
        dao.getAll().map { list ->
            list.associate { it.jobId to ApplicationStage.fromString(it.stage) }
        }

    /**
     * Inserts a submitted application, reporting duplicate and storage failures as a result.
     *
     * Coroutine cancellation is rethrown so structured concurrency can stop the operation.
     *
     * @param jobId Identifier of the job to apply for.
     * @return Success if inserted, otherwise the reason insertion failed.
     */
    override suspend fun applyToJob(jobId: String): Result<Unit> {
        return try {
            val insertedId = dao.insert(
                ApplicationEntity(jobId = jobId, stage = ApplicationStage.SUBMITTED.name)
            )
            if (insertedId == -1L) {
                Result.failure(IllegalStateException("An application already exists for this job."))
            } else {
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Persists the requested application stage for a job.
     *
     * @param jobId Identifier of the application to update.
     * @param nextStage Stage to save.
     */
    override suspend fun advanceStage(jobId: String, nextStage: ApplicationStage) {
        dao.updateStage(jobId, nextStage.name)
    }

    /**
     * Checks Room for an application with this job identifier.
     *
     * @param jobId Identifier to check.
     * @return `true` if the application exists.
     */
    override suspend fun isApplied(jobId: String): Boolean {
        return dao.isApplied(jobId)
    }
}
