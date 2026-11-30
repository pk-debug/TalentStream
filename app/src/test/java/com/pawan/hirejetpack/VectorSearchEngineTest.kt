package com.pawan.hirejetpack

import com.pawan.hirejetpack.ai.rag.VectorSearchEngine
import com.pawan.hirejetpack.domain.Job
import org.junit.Assert.assertTrue
import org.junit.Test

class VectorSearchEngineTest {
    @Test
    fun searchFindsIndexedStaffAndroidRole() {
        val job = Job(
            id = "nagarro",
            title = "Staff Engineer, Mobile Android",
            company = "Nagarro",
            location = "Bengaluru",
            salary = "Not Disclosed",
            tags = listOf("Kotlin", "Jetpack Compose", "Generative AI", "MCP"),
            interviewPrepTopics = listOf("MCP tools and LLM streaming")
        )
        val engine = VectorSearchEngine().apply {
            indexJobsAndKnowledge(listOf(job))
        }

        val results = engine.search("Nagarro staff Android Kotlin MCP", topK = 3)

        assertTrue(results.any { it.chunk.id == "job_nagarro" })
    }
}
