package com.pawan.hirejetpack.di

import android.content.Context
import com.pawan.hirejetpack.ai.agent.AgentOrchestrator
import com.pawan.hirejetpack.ai.mcp.InProcessMcpTransport
import com.pawan.hirejetpack.ai.mcp.McpClient
import com.pawan.hirejetpack.ai.mcp.TalentStreamMcpServer
import com.pawan.hirejetpack.ai.rag.VectorSearchEngine
import com.pawan.hirejetpack.data.ApplicationRepository
import com.pawan.hirejetpack.data.BookmarkRepository
import com.pawan.hirejetpack.data.DefaultJobRepository
import com.pawan.hirejetpack.data.JobRepository
import com.pawan.hirejetpack.data.RoomApplicationRepository
import com.pawan.hirejetpack.data.RoomBookmarkRepository
import com.pawan.hirejetpack.data.local.AppDatabase
import com.pawan.hirejetpack.domain.UserProfile
import com.pawan.hirejetpack.domain.usecase.ApplyToJobUseCase
import com.pawan.hirejetpack.domain.usecase.CalculateSkillMatchUseCase
import com.pawan.hirejetpack.domain.usecase.GetJobsUseCase
import com.pawan.hirejetpack.domain.usecase.GetSavedJobsUseCase
import com.pawan.hirejetpack.domain.usecase.ToggleBookmarkUseCase

/**
 * Manually creates and shares the app's data, domain, and AI dependencies.
 *
 * Startup optimization: All heavy dependencies (Room, VectorSearchEngine,
 * McpClient, AgentOrchestrator) are initialized lazily (`by lazy`) so
 * cold start executes zero disk I/O or indexing on the main thread.
 *
 * @param context Application context used when creating the Room database.
 */
class AppContainer(private val context: Context) {

    val database: AppDatabase by lazy {
        AppDatabase.getInstance(context)
    }

    val jobRepository: JobRepository by lazy {
        DefaultJobRepository()
    }

    val bookmarkRepository: BookmarkRepository by lazy {
        RoomBookmarkRepository(database.bookmarkDao())
    }

    val applicationRepository: ApplicationRepository by lazy {
        RoomApplicationRepository(database.applicationDao())
    }

    val calculateSkillMatchUseCase: CalculateSkillMatchUseCase by lazy {
        CalculateSkillMatchUseCase()
    }

    val getJobsUseCase: GetJobsUseCase by lazy {
        GetJobsUseCase(jobRepository)
    }

    val toggleBookmarkUseCase: ToggleBookmarkUseCase by lazy {
        ToggleBookmarkUseCase(bookmarkRepository)
    }

    val applyToJobUseCase: ApplyToJobUseCase by lazy {
        ApplyToJobUseCase(applicationRepository)
    }

    val getSavedJobsUseCase: GetSavedJobsUseCase by lazy {
        GetSavedJobsUseCase(bookmarkRepository, jobRepository)
    }

    // GenAI / RAG / MCP Stack (Lazy-initialized)
    val vectorSearchEngine: VectorSearchEngine by lazy {
        VectorSearchEngine().apply {
            indexJobsAndKnowledge(jobRepository.getJobs())
        }
    }

    private val mcpServer: TalentStreamMcpServer by lazy {
        TalentStreamMcpServer(
            jobRepository = jobRepository,
            bookmarkRepository = bookmarkRepository,
            applicationRepository = applicationRepository,
            skillMatchUseCase = calculateSkillMatchUseCase,
            userProfileProvider = {
                UserProfile(
                    name = "Pawan Kumar",
                    email = "coder.pawan1@gmail.com",
                    role = "Senior / Staff Android Engineer"
                )
            }
        )
    }

    val mcpClient: McpClient by lazy {
        McpClient(InProcessMcpTransport(mcpServer))
    }

    val agentOrchestrator: AgentOrchestrator by lazy {
        AgentOrchestrator(
            mcpClient = mcpClient,
            vectorSearchEngine = vectorSearchEngine
        )
    }
}
