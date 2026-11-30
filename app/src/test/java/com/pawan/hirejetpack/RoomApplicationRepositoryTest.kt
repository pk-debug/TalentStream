package com.pawan.hirejetpack

import com.pawan.hirejetpack.data.RoomApplicationRepository
import com.pawan.hirejetpack.data.local.ApplicationDao
import com.pawan.hirejetpack.data.local.ApplicationEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies that the Room-backed application repository handles duplicate
 * application inserts without replacing the existing record.
 */
class RoomApplicationRepositoryTest {
    /** Reports a duplicate as a failure while making one insert attempt. */
    @Test
    fun duplicateApplicationsAreNotReplaced() = runBlocking {
        val dao = mockk<ApplicationDao>()
        every { dao.getAll() } returns flowOf(emptyList())
        coEvery { dao.insert(any<ApplicationEntity>()) } returns -1L

        val result = RoomApplicationRepository(dao).applyToJob("nagarro-android")

        assertTrue(result.isFailure)
        coVerify(exactly = 1) {
            dao.insert(match { it.jobId == "nagarro-android" })
        }
    }
}
