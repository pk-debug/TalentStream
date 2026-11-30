package com.pawan.hirejetpack.domain.usecase

import com.pawan.hirejetpack.domain.Job

/**
 * [SkillMatchResult] — breakdown of how well a candidate's skills align with a [Job].
 */
data class SkillMatchResult(
    val matchPercent: Int,
    val matchedSkills: List<String>,
    val missingSkills: List<String>
)

/**
 * [CalculateSkillMatchUseCase] — pure domain logic for Skill Match & Gap Radar.
 */
class CalculateSkillMatchUseCase {

    operator fun invoke(candidateSkills: List<String>, job: Job): SkillMatchResult {
        if (job.tags.isEmpty()) {
            return SkillMatchResult(matchPercent = 100, matchedSkills = emptyList(), missingSkills = emptyList())
        }

        val normalizedCandidate = candidateSkills
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        val matched = mutableListOf<String>()
        val missing = mutableListOf<String>()

        for (tag in job.tags) {
            val normTag = tag.trim().lowercase()
            val isMatch = normalizedCandidate.any { skill ->
                skill == normTag || skill.contains(normTag) || normTag.contains(skill)
            }
            if (isMatch) matched.add(tag) else missing.add(tag)
        }

        val percent = ((matched.size.toFloat() / job.tags.size) * 100).toInt().coerceIn(0, 100)
        return SkillMatchResult(
            matchPercent = percent,
            matchedSkills = matched,
            missingSkills = missing
        )
    }
}
