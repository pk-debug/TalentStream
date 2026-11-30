package com.pawan.hirejetpack.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * [ApplicationDao] — Room Data Access Object for job applications & stages.
 */
@Dao
interface ApplicationDao {

    /**
     * Observes all applications, with the most recently applied listed first.
     *
     * @return A Flow that emits again when the applications table changes.
     */
    @Query("SELECT * FROM applications ORDER BY appliedAt DESC")
    fun getAll(): Flow<List<ApplicationEntity>>

    /**
     * Checks whether an application row exists for a job.
     *
     * @param jobId Identifier of the job to check.
     * @return `true` when an application is stored for that job.
     */
    @Query("SELECT EXISTS(SELECT 1 FROM applications WHERE jobId = :jobId)")
    suspend fun isApplied(jobId: String): Boolean

    /**
     * Inserts an application unless a row with the same primary key already exists.
     *
     * @param entity Application row to save.
     * @return Inserted row ID, or `-1` when the conflict strategy ignored it.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: ApplicationEntity): Long

    /**
     * Updates the stored stage for one job application.
     *
     * @param jobId Identifier of the application to update.
     * @param stage Stage name to store.
     */
    @Query("UPDATE applications SET stage = :stage WHERE jobId = :jobId")
    suspend fun updateStage(jobId: String, stage: String)

    /**
     * Deletes the application row for a job.
     *
     * @param jobId Identifier of the application to remove.
     */
    @Query("DELETE FROM applications WHERE jobId = :jobId")
    suspend fun delete(jobId: String)
}
