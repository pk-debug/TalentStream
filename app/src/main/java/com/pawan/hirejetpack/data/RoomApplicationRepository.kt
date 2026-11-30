package com.pawan.hirejetpack.data

import com.pawan.hirejetpack.data.local.ApplicationDao
import com.pawan.hirejetpack.data.local.ApplicationEntity
import com.pawan.hirejetpack.data.local.ApplicationStage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Duration.Companion.milliseconds

/**
 * [RoomApplicationRepository] — disk-backed implementation of [ApplicationRepository]
 * using Room SQLite. Persists both application submission and CRM stage across process death.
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

    override suspend fun applyToJob(jobId: String): Result<Unit> {
        return try {
            delay(600.milliseconds)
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

    override suspend fun advanceStage(jobId: String, nextStage: ApplicationStage) {
        dao.updateStage(jobId, nextStage.name)
    }

    override suspend fun isApplied(jobId: String): Boolean {
        return dao.isApplied(jobId)
    }
}
