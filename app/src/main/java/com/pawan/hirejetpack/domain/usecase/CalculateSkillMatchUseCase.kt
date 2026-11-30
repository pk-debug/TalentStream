package com.pawan.hirejetpack.domain.usecase

import com.pawan.hirejetpack.domain.Job

/**
 * Summarizes how a candidate's skills compare with one job's tags.
 *
 * @property matchPercent Percentage of job tags matched, from 0 to 100.
 * @property matchedSkills Job tags that matched at least one candidate skill.
 * @property missingSkills Job tags for which no candidate skill matched.
 */
data class SkillMatchResult(
    val matchPercent: Int,
    val matchedSkills: List<String>,
    val missingSkills: List<String>
)

/**
 * Calculates a simple skill match without depending on Android or storage.
 */
class CalculateSkillMatchUseCase {

    /**
     * Compares candidate skills with the job's tags, ignoring case and whitespace.
     *
     * Partial containment counts as a match. A job with no tags is treated as
     * a full match because there are no listed requirements to miss.
     *
     * @param candidateSkills Skills reported for the candidate.
     * @param job Job whose tags define the requirements.
     * @return Match percentage plus the matched and missing job tags.
     */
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
