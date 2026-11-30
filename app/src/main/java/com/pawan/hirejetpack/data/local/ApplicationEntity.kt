package com.pawan.hirejetpack.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Available progress stages for a submitted job application.
 *
 * @property label Human-readable stage name shown in the app.
 */
enum class ApplicationStage(val label: String) {
    SUBMITTED("Submitted"),
    IN_REVIEW("In Review"),
    INTERVIEWING("Interviewing"),
    OFFER("Offer");

    /**
     * Returns the next stage in the cycle, wrapping from the last stage to the first.
     *
     * @return The stage after this one in [entries].
     */
    fun next(): ApplicationStage {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }

    /** Conversion helpers for values stored as stage names. */
    companion object {
        /**
         * Converts a stored stage name to an enum value.
         *
         * Unknown or outdated names safely default to [SUBMITTED].
         *
         * @param value Stage name read from storage.
         * @return The matching stage, or [SUBMITTED] when no name matches.
         */
        fun fromString(value: String): ApplicationStage =
            entries.firstOrNull { it.name == value } ?: SUBMITTED
    }
}

/**
 * Room table row representing one submitted job application.
 *
 * @property jobId Job identifier; also the table's primary key.
 * @property stage Stored application stage name.
 * @property appliedAt Time the row was created, in milliseconds since epoch.
 */
@Entity(tableName = "applications")
data class ApplicationEntity(
    @PrimaryKey
    val jobId: String,
    val stage: String = ApplicationStage.SUBMITTED.name,
    val appliedAt: Long = System.currentTimeMillis()
)
