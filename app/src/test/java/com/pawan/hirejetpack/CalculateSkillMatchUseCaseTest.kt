package com.pawan.hirejetpack

import com.pawan.hirejetpack.domain.Job
import com.pawan.hirejetpack.domain.usecase.CalculateSkillMatchUseCase
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculateSkillMatchUseCaseTest {
    private val useCase = CalculateSkillMatchUseCase()
    private val job = Job(
        id = "nagarro-android",
        title = "Staff Engineer, Mobile Android",
        company = "Nagarro",
        location = "Bengaluru",
        salary = "Not Disclosed",
        tags = listOf("Kotlin", "Compose", "MCP")
    )

    @Test
    fun emptyCandidateSkillsDoNotMatchEveryRequirement() {
        val result = useCase(candidateSkills = listOf("", "  "), job = job)

        assertEquals(0, result.matchPercent)
        assertEquals(emptyList<String>(), result.matchedSkills)
        assertEquals(job.tags, result.missingSkills)
    }

    @Test
    fun skillMatchingIgnoresCaseAndWhitespace() {
        val result = useCase(candidateSkills = listOf(" kotlin ", "COMPOSE"), job = job)

        assertEquals(66, result.matchPercent)
        assertEquals(listOf("Kotlin", "Compose"), result.matchedSkills)
        assertEquals(listOf("MCP"), result.missingSkills)
    }
}
