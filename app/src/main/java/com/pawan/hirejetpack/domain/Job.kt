package com.pawan.hirejetpack.domain

/**
 * [Job] Data Model.
 *
 * Pure `data class` with no Android imports so it can live in a `:core:model`
 * module without dragging framework dependencies with it.
 */
data class Job(
    val id: String,
    val title: String,
    val company: String,
    val location: String,
    val salary: String,
    val tags: List<String>,
    val domain: String = "Technology",
    val experienceRange: String = "3 - 6 years",
    val description: String = "",
    val interviewPrepTopics: List<String> = emptyList()
)
