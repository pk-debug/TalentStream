package com.pawan.hirejetpack.domain

/**
 * Describes one job listing used throughout the app.
 *
 * This is a plain Kotlin model with no Android dependencies, so the domain
 * layer can use it without depending on the Android framework.
 *
 * @property id Stable identifier used to find and save the job.
 * @property title Job title shown to the candidate.
 * @property company Employer offering the job.
 * @property location Where the role is based or whether it is remote.
 * @property salary Salary text as displayed to the candidate.
 * @property tags Skills associated with the role.
 * @property domain Industry or technical area for the role.
 * @property experienceRange Experience level requested for the role.
 * @property description Longer summary of the work.
 * @property interviewPrepTopics Topics that may help with interview preparation.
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
