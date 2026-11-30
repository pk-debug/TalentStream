package com.pawan.hirejetpack.ai.rag

import com.pawan.hirejetpack.domain.Job
import kotlin.math.sqrt

/**
 * One text item stored in the on-device search index.
 *
 * @property id Stable identifier for this indexed item.
 * @property title Short label shown for the item.
 * @property content Text returned when this item matches a search.
 * @property sourceType Kind of source, such as a job listing or knowledge document.
 * @property embedding Numeric representation used to compare text similarity.
 */
data class DocumentChunk(
    val id: String,
    val title: String,
    val content: String,
    val sourceType: String,
    val embedding: FloatArray
) {
    /**
     * Compares indexed chunks by their identifying text, not their float arrays.
     *
     * @param other Value to compare with this chunk.
     * @return `true` when the values are the same instance or have matching ID,
     * title, and content.
     */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DocumentChunk) return false
        return id == other.id && title == other.title && content == other.content
    }

    /**
     * Uses the chunk identifier as its hash code.
     *
     * @return Hash code derived from [id].
     */
    override fun hashCode(): Int = id.hashCode()
}

/**
 * A retrieved document together with its similarity score.
 *
 * @property chunk Matching indexed document.
 * @property score Cosine similarity score, limited to the range 0 to 1.
 */
data class SearchHit(
    val chunk: DocumentChunk,
    val score: Float
)

/**
 * Builds a small on-device text index for retrieval-augmented generation.
 *
 * Architecture & Interview Talking Points:
 * - Converts text into fixed-dimension (`128`-dim) L2-normalized feature hash embeddings
 *   combining word unigrams + character trigrams (handles typos, partial tokens, and domain jargon).
 * - Indexes both live [Job] listings and curated Staff-Android / BFSI / GenAI interview prep docs.
 * - Uses **cosine similarity** over normalized vectors (`dot(a, b)`) for sub-millisecond Top-K retrieval.
 * - Grounds the AI Copilot's responses in retrieved context with explicit source citations.
 *
 * @param dimensions Number of values used in each hashed text embedding.
 */
class VectorSearchEngine(
    private val dimensions: Int = 128
) {
    private val index = mutableListOf<DocumentChunk>()

    /**
     * Replaces the index with the supplied jobs and built-in career guidance.
     *
     * @param jobs Listings to embed and make searchable.
     */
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

    /**
     * Finds the most similar indexed chunks for a query.
     *
     * Blank queries and an empty index return no results. Scores below
     * [minScore] are discarded before sorting and limiting the result count.
     *
     * @param query Text to compare with the index.
     * @param topK Maximum number of matches to return.
     * @param minScore Lowest accepted similarity score.
     * @return Matching chunks ordered from highest to lowest score.
     */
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
     * Converts text into a normalized vector using signed feature hashing.
     *
     * Word tokens count twice as much as character 3-grams. Normalization
     * makes a dot product between these vectors behave like cosine similarity.
     *
     * @param text Text to represent as a vector.
     * @return A normalized vector with [dimensions] values.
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

    /**
     * Adds one weighted feature to its deterministic vector bucket.
     *
     * The feature hash selects a bucket and also determines whether its value
     * is added or subtracted, reducing bias from collisions.
     *
     * @param vec Embedding vector being built.
     * @param feature Token or character feature to hash.
     * @param weight Amount added to the selected bucket.
     */
    private fun addHashedFeature(vec: FloatArray, feature: String, weight: Float) {
        val h = feature.hashCode()
        val bucket = ((h and 0x7FFFFFFF) % dimensions)
        val sign = if ((h and 1) == 0) 1f else -1f
        vec[bucket] += sign * weight
    }

    /**
     * Computes the dot product of two normalized vectors as a similarity score.
     *
     * Only the shared number of elements is compared, and negative scores are
     * clamped to zero for this search engine.
     *
     * @param a First embedding.
     * @param b Second embedding.
     * @return Similarity score clamped to the range 0 to 1.
     */
    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        var dot = 0f
        val len = minOf(a.size, b.size)
        for (i in 0 until len) {
            dot += a[i] * b[i]
        }
        return dot.coerceIn(0f, 1f)
    }
}
