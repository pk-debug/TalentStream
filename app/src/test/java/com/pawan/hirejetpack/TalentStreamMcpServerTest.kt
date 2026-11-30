package com.pawan.hirejetpack

import com.pawan.hirejetpack.ai.mcp.McpJsonRpcRequest
import com.pawan.hirejetpack.ai.mcp.TalentStreamMcpServer
import com.pawan.hirejetpack.data.ApplicationRepository
import com.pawan.hirejetpack.data.BookmarkRepository
import com.pawan.hirejetpack.data.JobRepository
import com.pawan.hirejetpack.data.local.ApplicationStage
import com.pawan.hirejetpack.domain.Job
import com.pawan.hirejetpack.domain.UserProfile
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.json.JSONObject

/**
 * Checks that MCP tool responses expose job application information from the
 * repositories used by the app.
 */
class TalentStreamMcpServerTest {
    /** Includes the saved interview stage in the applied-jobs tool result. */
    @Test
    fun appliedJobsToolIncludesPersistedApplicationStage() = runBlocking {
        val job = Job(
            id = "nagarro-android",
            title = "Staff Engineer, Mobile Android",
            company = "Nagarro",
            location = "Bengaluru",
            salary = "Not Disclosed",
            tags = listOf("Kotlin", "MCP")
        )
        val jobs = mockk<JobRepository> {
            every { getJobs() } returns listOf(job)
        }
        val bookmarks = mockk<BookmarkRepository> {
            every { bookmarkedIds } returns flowOf(emptySet())
        }
        val applications = mockk<ApplicationRepository> {
            every { appliedJobIds } returns flowOf(setOf(job.id))
            every { applicationStages } returns flowOf(mapOf(job.id to ApplicationStage.INTERVIEWING))
        }
        val server = TalentStreamMcpServer(
            jobRepository = jobs,
            bookmarkRepository = bookmarks,
            applicationRepository = applications,
            userProfileProvider = {
                UserProfile(name = "Candidate", email = "", role = "Android Engineer")
            }
        )

        val response = server.handleRequest(
            McpJsonRpcRequest(
                id = "1",
                method = "tools/call",
                params = JSONObject().apply {
                    put("name", "get_applied_jobs")
                    put("arguments", JSONObject())
                }
            )
        )
        val content = response.result?.getJSONArray("content")?.getJSONObject(0)?.getString("text")

        assertTrue(content.orEmpty().contains("Interviewing"))
    }
}
