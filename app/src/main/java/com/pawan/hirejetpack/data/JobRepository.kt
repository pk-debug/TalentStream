package com.pawan.hirejetpack.data

import com.pawan.hirejetpack.data.remote.JobApiService
import com.pawan.hirejetpack.data.remote.NetworkClient
import com.pawan.hirejetpack.domain.Job

/**
 * [JobRepository] — abstraction for fetching job listings.
 * Supports Retrofit remote API with offline-first local fallback.
 */
interface JobRepository {
    /**
     * Gets the currently available job listings.
     *
     * @return A list of jobs from the repository's current data source.
     */
    fun getJobs(): List<Job>

    /**
     * Looks up a job using its stable identifier.
     *
     * @param id Identifier of the job to find.
     * @return The matching job, or `null` if it is not available.
     */
    fun getJobById(id: String): Job?

    /**
     * Attempts to refresh the local catalog from the network.
     *
     * Implementations that do not support network synchronization can keep
     * returning the current jobs, as this default implementation does.
     *
     * @return The resulting job list, or a failure if synchronization fails.
     */
    suspend fun syncJobsFromNetwork(): Result<List<Job>> = Result.success(getJobs())

    /** Default repository implementation used by the convenience methods below. */
    companion object : JobRepository {
        private val defaultImpl = DefaultJobRepository()

        /**
         * Returns listings from the companion's default repository.
         *
         * @return The jobs currently available in that repository.
         */
        override fun getJobs(): List<Job> = defaultImpl.getJobs()

        /**
         * Finds a job using the companion's default repository.
         *
         * @param id Identifier of the job to find.
         * @return The matching job, or `null` if it is not available.
         */
        override fun getJobById(id: String): Job? = defaultImpl.getJobById(id)

        /**
         * Synchronizes using the companion's default repository.
         *
         * @return The updated list, or a failure if the refresh fails.
         */
        override suspend fun syncJobsFromNetwork(): Result<List<Job>> = defaultImpl.syncJobsFromNetwork()
    }
}

/**
 * Provides an offline-first job catalog with optional Retrofit refresh.
 *
 * A built-in catalog is immediately available; successful non-empty network
 * results replace it, while a failed refresh leaves the existing catalog intact.
 *
 * @param apiService Optional service used for refreshes; when absent, a service
 * is created through [NetworkClient].
 */
class DefaultJobRepository(
    private val apiService: JobApiService? = null
) : JobRepository {

    private val localJobs = mutableListOf(
        Job(
            id = "6",
            title = "Staff Engineer, Mobile Android",
            company = "Nagarro",
            location = "Bengaluru (In office)",
            salary = "Not Disclosed",
            tags = listOf("Kotlin", "Compose", "Clean Architecture", "Generative AI", "MCP", "BFSI"),
            domain = "Banking / BFSI & Digital Engineering",
            experienceRange = "5 - 8 years",
            description = "Lead mobile product engineering at scale across BFSI & AI-native apps. Build Clean Architecture Compose apps, integrate LLM streaming APIs, MCP servers/clients, RAG vector search, and Mentor teams with JUnit/MockK & CI/CD.",
            interviewPrepTopics = listOf(
                "MCP JSON-RPC 2.0 (tools/list, tools/call) & Agentic Workflows on Android",
                "LLM SSE Streaming via OkHttp + Kotlin Flow & RAG Cosine Similarity",
                "BFSI Security: Header Redaction, Keystore, ProGuard/R8 & Offline-First Room",
                "Staff Engineering: Multi-module architecture, WBS estimation & code reviews"
            )
        ),
        Job(
            id = "1",
            title = "Android Engineer",
            company = "Zenith Labs",
            location = "Bengaluru",
            salary = "₹18–28 LPA",
            tags = listOf("Kotlin", "Compose", "Coroutines"),
            domain = "FinTech / Payments",
            experienceRange = "3 - 5 years",
            description = "Build high-reliability consumer payment flows in Jetpack Compose with offline-first Room caching.",
            interviewPrepTopics = listOf(
                "Compose recomposition stability & remember/derivedStateOf",
                "Coroutines structured concurrency & exception handling"
            )
        ),
        Job(
            id = "2",
            title = "Staff Mobile Engineer",
            company = "Northwind",
            location = "Remote",
            salary = "₹40–55 LPA",
            tags = listOf("KMP", "Clean Architecture", "Compose"),
            domain = "Enterprise SaaS",
            experienceRange = "6 - 10 years",
            description = "Architect Kotlin Multiplatform shared domain/networking modules across Android and iOS.",
            interviewPrepTopics = listOf(
                "KMP expect/actual patterns & shared Ktor/SQLDelight",
                "Modularization boundaries & Gradle convention plugins"
            )
        ),
        Job(
            id = "3",
            title = "Kotlin Multiplatform Dev",
            company = "OrbitPay",
            location = "Hyderabad",
            salary = "₹22–32 LPA",
            tags = listOf("KMP", "iOS", "REST APIs"),
            domain = "Banking / BFSI",
            experienceRange = "3 - 6 years",
            description = "Develop cross-platform BFSI wallet SDKs with strict PCI-DSS security standards.",
            interviewPrepTopics = listOf(
                "Certificate pinning & secure token storage",
                "StateFlow consumption on SwiftUI via SKIE/KMP-NativeCoroutines"
            )
        ),
        Job(
            id = "4",
            title = "Senior Android Developer",
            company = "Trailhead",
            location = "Pune",
            salary = "₹25–35 LPA",
            tags = listOf("Coroutines", "Hilt", "Room", "MockK"),
            domain = "Developer Tools",
            experienceRange = "4 - 7 years",
            description = "Own core sync engine, Room migrations, and automated Espresso/Compose UI test suites.",
            interviewPrepTopics = listOf(
                "Room schema migrations & Flow table invalidation",
                "Testing Flows with Turbine & MockK"
            )
        ),
        Job(
            id = "5",
            title = "Android Team Lead",
            company = "Vertex",
            location = "Remote",
            salary = "₹45–60 LPA",
            tags = listOf("Leadership", "Compose", "CI/CD", "Generative AI"),
            domain = "AI Productivity",
            experienceRange = "7 - 10 years",
            description = "Lead a squad of 8 mobile engineers shipping AI-assisted workflows and automated GitHub Actions pipelines.",
            interviewPrepTopics = listOf(
                "Baseline Profiles, R8 shrinking & cold-start profiling",
                "Streaming AI UX & graceful offline degradation"
            )
        )
    )

    /**
     * Returns a copy of the current catalog so callers cannot change its list.
     *
     * @return The jobs currently stored by this repository.
     */
    override fun getJobs(): List<Job> = localJobs.toList()

    /**
     * Searches the current local catalog by job identifier.
     *
     * @param id Identifier to find.
     * @return The matching job, or `null` when it is absent.
     */
    override fun getJobById(id: String): Job? = localJobs.find { it.id == id }

    /**
     * Fetches listings and replaces the local catalog only when the response is non-empty.
     *
     * On failure, the cached catalog remains available and the failure is returned.
     *
     * @return The refreshed or retained catalog on success, otherwise the network error.
     */
    override suspend fun syncJobsFromNetwork(): Result<List<Job>> {
        val service = apiService ?: NetworkClient.createJobApiService()
        return try {
            val remoteJobs = service.fetchJobs().map { it.toDomain() }
            if (remoteJobs.isNotEmpty()) {
                localJobs.clear()
                localJobs.addAll(remoteJobs)
            }
            Result.success(localJobs.toList())
        } catch (e: Exception) {
            // Graceful offline fallback: retain cached local catalog
            Result.failure(e)
        }
    }
}
