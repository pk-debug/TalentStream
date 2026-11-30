package com.pawan.hirejetpack.ai.mcp

import com.pawan.hirejetpack.data.ApplicationRepository
import com.pawan.hirejetpack.data.BookmarkRepository
import com.pawan.hirejetpack.data.JobRepository
import com.pawan.hirejetpack.domain.UserProfile
import com.pawan.hirejetpack.domain.usecase.CalculateSkillMatchUseCase
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

/**
 * [TalentStreamMcpServer] — an in-process Model Context Protocol (MCP) Server
 * exposing TalentStream's job catalog, Room persistence (bookmarks & applications),
 * and skill-gap analysis as discoverable JSON-RPC 2.0 tools.
 */
class TalentStreamMcpServer(
    private val jobRepository: JobRepository,
    private val bookmarkRepository: BookmarkRepository,
    private val applicationRepository: ApplicationRepository,
    private val skillMatchUseCase: CalculateSkillMatchUseCase = CalculateSkillMatchUseCase(),
    private val userProfileProvider: () -> UserProfile
) {
    private val tools: List<McpToolDefinition> = listOf(
        McpToolDefinition(
            name = "search_jobs",
            description = "Search available Android/Mobile jobs by keyword or skill tag.",
            inputSchema = JSONObject().apply {
                put("type", "object")
                put("properties", JSONObject().apply {
                    put("query", JSONObject().put("type", "string").put("description", "Keyword or skill (e.g., Kotlin, MCP, BFSI, Bengaluru)"))
                })
            }
        ),
        McpToolDefinition(
            name = "get_saved_jobs",
            description = "Retrieve all jobs bookmarked by the user from Room SQLite.",
            inputSchema = JSONObject().put("type", "object").put("properties", JSONObject())
        ),
        McpToolDefinition(
            name = "get_applied_jobs",
            description = "Retrieve all jobs the user has applied to, including application stage.",
            inputSchema = JSONObject().put("type", "object").put("properties", JSONObject())
        ),
        McpToolDefinition(
            name = "analyze_skill_gap",
            description = "Compare the user's profile skills against a specific job ID and return match % and missing skills.",
            inputSchema = JSONObject().apply {
                put("type", "object")
                put("properties", JSONObject().apply {
                    put("jobId", JSONObject().put("type", "string").put("description", "The job ID to analyze"))
                })
                put("required", JSONArray().put("jobId"))
            }
        ),
        McpToolDefinition(
            name = "apply_to_job",
            description = "Submit a job application for the given jobId and persist it in Room.",
            inputSchema = JSONObject().apply {
                put("type", "object")
                put("properties", JSONObject().apply {
                    put("jobId", JSONObject().put("type", "string").put("description", "The job ID to apply for"))
                })
                put("required", JSONArray().put("jobId"))
            }
        )
    )

    suspend fun handleRequest(request: McpJsonRpcRequest): McpJsonRpcResponse {
        return when (request.method) {
            "initialize" -> McpJsonRpcResponse(
                id = request.id,
                result = JSONObject().apply {
                    put("protocolVersion", "2025-03-26")
                    put("serverInfo", JSONObject().apply {
                        put("name", "talentstream-android-mcp")
                        put("version", "1.0.0")
                    })
                    put("capabilities", JSONObject().apply {
                        put("tools", JSONObject().put("listChanged", false))
                    })
                }
            )

            "tools/list" -> {
                val toolsArray = JSONArray()
                tools.forEach { tool ->
                    toolsArray.put(JSONObject().apply {
                        put("name", tool.name)
                        put("description", tool.description)
                        put("inputSchema", tool.inputSchema)
                    })
                }
                McpJsonRpcResponse(
                    id = request.id,
                    result = JSONObject().put("tools", toolsArray)
                )
            }

            "tools/call" -> executeToolCall(request)

            else -> McpJsonRpcResponse(
                id = request.id,
                error = McpError(code = -32601, message = "Method not found: ${request.method}")
            )
        }
    }

    private suspend fun executeToolCall(request: McpJsonRpcRequest): McpJsonRpcResponse {
        val toolName = request.params.optString("name")
        val args = request.params.optJSONObject("arguments") ?: JSONObject()

        val resultText: String
        var isError = false

        when (toolName) {
            "search_jobs" -> {
                val query = args.optString("query", "").trim()
                val jobs = jobRepository.getJobs().filter { job ->
                    query.isBlank() ||
                        job.title.contains(query, ignoreCase = true) ||
                        job.company.contains(query, ignoreCase = true) ||
                        job.location.contains(query, ignoreCase = true) ||
                        job.domain.contains(query, ignoreCase = true) ||
                        job.tags.any { it.contains(query, ignoreCase = true) }
                }
                resultText = if (jobs.isEmpty()) {
                    "No jobs matched '$query'."
                } else {
                    jobs.joinToString("\n") { job ->
                        "- [${job.id}] ${job.title} at ${job.company} (${job.location}, ${job.salary}) | Skills: ${job.tags.joinToString(", ")}"
                    }
                }
            }

            "get_saved_jobs" -> {
                val savedIds = bookmarkRepository.bookmarkedIds.first()
                val saved = jobRepository.getJobs().filter { it.id in savedIds }
                resultText = if (saved.isEmpty()) {
                    "No saved/bookmarked jobs found."
                } else {
                    saved.joinToString("\n") { "- [${it.id}] ${it.title} at ${it.company}" }
                }
            }

            "get_applied_jobs" -> {
                val appliedIds = applicationRepository.appliedJobIds.first()
                val stages = applicationRepository.applicationStages.first()
                val applied = jobRepository.getJobs().filter { it.id in appliedIds }
                resultText = if (applied.isEmpty()) {
                    "You haven't applied to any jobs yet."
                } else {
                    applied.joinToString("\n") { job ->
                        val stage = stages[job.id]?.label ?: "Submitted"
                        "- [${job.id}] ${job.title} at ${job.company} — $stage"
                    }
                }
            }

            "analyze_skill_gap" -> {
                val jobId = args.optString("jobId")
                val job = jobRepository.getJobById(jobId)
                if (job == null) {
                    resultText = "Job not found for id='$jobId'."
                    isError = true
                } else {
                    val user = userProfileProvider()
                    val match = skillMatchUseCase(user.skills, job)
                    resultText = buildString {
                        appendLine("Match for ${job.title} at ${job.company}: ${match.matchPercent}%")
                        appendLine("Matched Skills: ${match.matchedSkills.ifEmpty { listOf("None") }.joinToString(", ")}")
                        appendLine("Missing/Gap Skills: ${match.missingSkills.ifEmpty { listOf("None — Full Match!") }.joinToString(", ")}")
                        if (job.interviewPrepTopics.isNotEmpty()) {
                            append("Key Interview Topics: ${job.interviewPrepTopics.joinToString(" | ")}")
                        }
                    }
                }
            }

            "apply_to_job" -> {
                val jobId = args.optString("jobId")
                val job = jobRepository.getJobById(jobId)
                if (job == null) {
                    resultText = "Cannot apply: Job id='$jobId' does not exist."
                    isError = true
                } else {
                    val res = applicationRepository.applyToJob(jobId)
                    resultText = if (res.isSuccess) {
                        "Successfully applied to ${job.title} at ${job.company} (persisted to Room)."
                    } else {
                        isError = true
                        "Application failed: ${res.exceptionOrNull()?.message}"
                    }
                }
            }

            else -> {
                return McpJsonRpcResponse(
                    id = request.id,
                    error = McpError(code = -32602, message = "Unknown tool: $toolName")
                )
            }
        }

        val contentArray = JSONArray().put(
            JSONObject().put("type", "text").put("text", resultText)
        )
        return McpJsonRpcResponse(
            id = request.id,
            result = JSONObject().apply {
                put("content", contentArray)
                put("isError", isError)
            }
        )
    }
}
