package com.pawan.hirejetpack

import com.pawan.hirejetpack.domain.Job
import com.pawan.hirejetpack.domain.usecase.CalculateSkillMatchUseCase
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Verifies that candidate skills are compared with a job's required skills
 * using the matching rules implemented by [CalculateSkillMatchUseCase].
 */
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

    /** Empty or whitespace-only candidate skills must not count as matches. */
    @Test
    fun emptyCandidateSkillsDoNotMatchEveryRequirement() {
        val result = useCase(candidateSkills = listOf("", "  "), job = job)

        assertEquals(0, result.matchPercent)
        assertEquals(emptyList<String>(), result.matchedSkills)
        assertEquals(job.tags, result.missingSkills)
    }

    /** Skill comparison trims whitespace and ignores letter casing. */
    @Test
    fun skillMatchingIgnoresCaseAndWhitespace() {
        val result = useCase(candidateSkills = listOf(" kotlin ", "COMPOSE"), job = job)

        assertEquals(66, result.matchPercent)
        assertEquals(listOf("Kotlin", "Compose"), result.matchedSkills)
        assertEquals(listOf("MCP"), result.missingSkills)
    }
}
