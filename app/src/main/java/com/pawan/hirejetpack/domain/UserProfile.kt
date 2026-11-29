package com.pawan.hirejetpack.domain

/**
 * [UserProfile] Data Model.
 *
 * Groups user identity and verified technical skills used by
 * [com.pawan.hirejetpack.domain.usecase.CalculateSkillMatchUseCase] and the MCP server.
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
