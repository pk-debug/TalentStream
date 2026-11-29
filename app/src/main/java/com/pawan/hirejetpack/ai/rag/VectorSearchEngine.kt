package com.pawan.hirejetpack.ai.rag

import com.pawan.hirejetpack.domain.Job
import kotlin.math.sqrt

/**
 * [DocumentChunk] — one indexed unit in the on-device RAG vector store.
 */
data class DocumentChunk(
    val id: String,
    val title: String,
    val content: String,
    val sourceType: String,
    val embedding: FloatArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DocumentChunk) return false
        return id == other.id && title == other.title && content == other.content
    }

    override fun hashCode(): Int = id.hashCode()
}

/**
 * [SearchHit] — retrieved document paired with its cosine similarity score in [0f, 1f].
 */
data class SearchHit(
    val chunk: DocumentChunk,
    val score: Float
)

/**
 * [VectorSearchEngine] — on-device RAG (Retrieval-Augmented Generation) engine.
 *
 * Architecture & Interview Talking Points:
 * - Converts text into fixed-dimension (`128`-dim) L2-normalized feature hash embeddings
 *   combining word unigrams + character trigrams (handles typos, partial tokens, and domain jargon).
 * - Indexes both live [Job] listings and curated Staff-Android / BFSI / GenAI interview prep docs.
 * - Uses **cosine similarity** over normalized vectors (`dot(a, b)`) for sub-millisecond Top-K retrieval.
 * - Grounds the AI Copilot's responses in retrieved context with explicit source citations.
 */
class VectorSearchEngine(
    private val dimensions: Int = 128
) {
    private val index = mutableListOf<DocumentChunk>()

    fun indexJobsAndKnowledge(jobs: List<Job>) {
        index.clear()
        jobs.forEach { job ->
            val text = buildString {
                append(job.title).append(" ")
                append(job.company).append(" ")
                append(job.location).append(" ")
                append(job.domain).append(" ")
                append(job.tags.joinToString(" ")).append(" ")
                append(job.description).append(" ")
                append(job.interviewPrepTopics.joinToString(" "))
            }
            index.add(
                DocumentChunk(
                    id = "job_${job.id}",
                    title = "${job.title} at ${job.company}",
                    content = "${job.title} (${job.company}, ${job.location}, ${job.salary}) | Domain: ${job.domain} | Skills: ${job.tags.joinToString(", ")}. ${job.description}",
                    sourceType = "Job Listing",
                    embedding = embed(text)
                )
            )
        }

        // Curated Staff Android + BFSI + GenAI/MCP Knowledge Base chunks for RAG
        val knowledgeDocs = listOf(
            Triple(
                "kb_mcp",
                "MCP (Model Context Protocol) on Android",
                "MCP standardizes how LLM agents discover and invoke external tools and resources over JSON-RPC 2.0 (initialize, tools/list, tools/call, resources/read). In TalentStream, an in-process MCP Server exposes job search, Room bookmarking, skill-gap analysis, and job application tools."
            ),
            Triple(
                "kb_clean_arch",
                "Clean Architecture & Unidirectional Data Flow",
                "Domain layer holds pure Kotlin models and UseCases with zero Android dependencies. Data layer implements Repository interfaces using Room SQLite for offline-first persistence and Retrofit/OkHttp for REST APIs. Presentation uses ViewModels exposing StateFlow collected via collectAsStateWithLifecycle."
            ),
            Triple(
                "kb_bfsi",
                "BFSI Mobile Security & Reliability",
                "Banking and BFSI Android apps require strict HTTP header redaction, TLS pinning, EncryptedSharedPreferences/Keystore for tokens, ProGuard/R8 obfuscation, non-blocking cold start, and deterministic Room state across process death."
            ),
            Triple(
                "kb_coroutines",
                "Kotlin Coroutines, Flow & Structured Concurrency",
                "Use viewModelScope for UI-bound coroutines, Dispatchers.IO for blocking network/disk calls, StateFlow for UI state, SharedFlow for one-off events, and cold Flow with SSE parsing for streaming LLM responses."
            )
        )

        knowledgeDocs.forEach { (id, title, content) ->
            index.add(
                DocumentChunk(
                    id = id,
                    title = title,
                    content = content,
                    sourceType = "Knowledge Base",
                    embedding = embed("$title $content")
                )
            )
        }
    }

    fun search(query: String, topK: Int = 3, minScore: Float = 0.05f): List<SearchHit> {
        if (query.isBlank() || index.isEmpty()) return emptyList()
        val queryVec = embed(query)
        return index
            .map { chunk -> SearchHit(chunk = chunk, score = cosineSimilarity(queryVec, chunk.embedding)) }
            .filter { it.score >= minScore }
            .sortedByDescending { it.score }
            .take(topK)
    }

    /**
     * Generates an L2-normalized embedding using signed feature hashing over
     * word tokens (weighted 2x) and character 3-grams (weighted 1x).
     */
    fun embed(text: String): FloatArray {
        val vec = FloatArray(dimensions)
        val normalized = text.lowercase().replace(Regex("[^a-z0-9+.# ]"), " ")
        val tokens = normalized.split(Regex("\\s+")).filter { it.length >= 2 }

        for (token in tokens) {
            addHashedFeature(vec, "w:$token", weight = 2.0f)
            if (token.length >= 3) {
                for (i in 0..token.length - 3) {
                    addHashedFeature(vec, "c:${token.substring(i, i + 3)}", weight = 1.0f)
                }
            }
        }

        // L2 normalize so dot product == cosine similarity
        var normSq = 0f
        for (v in vec) normSq += v * v
        val norm = sqrt(normSq)
        if (norm > 0f) {
            for (i in vec.indices) vec[i] /= norm
        }
        return vec
    }

    private fun addHashedFeature(vec: FloatArray, feature: String, weight: Float) {
        val h = feature.hashCode()
        val bucket = ((h and 0x7FFFFFFF) % dimensions)
        val sign = if ((h and 1) == 0) 1f else -1f
        vec[bucket] += sign * weight
    }

    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        var dot = 0f
        val len = minOf(a.size, b.size)
        for (i in 0 until len) {
            dot += a[i] * b[i]
        }
        return dot.coerceIn(0f, 1f)
    }
}
