package com.pawan.hirejetpack.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * [ApplicationStage] — CRM pipeline stages for a submitted job application.
 */
enum class ApplicationStage(val label: String) {
    SUBMITTED("Submitted"),
    IN_REVIEW("In Review"),
    INTERVIEWING("Interviewing"),
    OFFER("Offer");

    fun next(): ApplicationStage {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }

    companion object {
        fun fromString(value: String): ApplicationStage =
            entries.firstOrNull { it.name == value } ?: SUBMITTED
    }
}

/**
 * [ApplicationEntity] — represents a job that the user has applied to,
 * persisted in Room SQLite storage so applications and stages survive process death.
 */
@Entity(tableName = "applications")
data class ApplicationEntity(
    @PrimaryKey
    val jobId: String,
    val stage: String = ApplicationStage.SUBMITTED.name,
    val appliedAt: Long = System.currentTimeMillis()
)
