package com.pawan.hirejetpack.domain

/**
 * Holds the candidate identity and skills used by career features.
 *
 * The skill list is compared with job requirements and may be supplied to
 * the MCP server when it analyzes a candidate's fit.
 *
 * @property name Candidate's display name.
 * @property email Candidate's contact email.
 * @property role Candidate's current or target role.
 * @property skills Skills used when calculating a job match.
 */
data class UserProfile(
    val name: String,
    val email: String,
    val role: String,
    val skills: List<String> = listOf(
        "Kotlin",
        "Compose",
        "Coroutines",
        "Clean Architecture",
        "MVVM",
        "Room",
        "REST APIs",
        "Generative AI",
        "MCP"
    )
)
