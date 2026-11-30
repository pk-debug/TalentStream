package com.pawan.hirejetpack.data.remote

import com.pawan.hirejetpack.domain.Job
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Network representation of a job listing received from the backend.
 *
 * This transfer object is converted into the app's domain [Job] model before
 * being used by business logic.
 *
 * @property id Stable identifier for the job.
 * @property title Job title.
 * @property company Employer name.
 * @property location Role location.
 * @property salary Salary text.
 * @property tags Skills associated with the role.
 * @property domain Industry or technical area, defaulting to Technology.
 * @property experienceRange Requested experience range.
 * @property description Longer role summary.
 * @property interviewPrepTopics Topics that can help with interview preparation.
 */
data class JobDto(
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
) {
    /**
     * Converts this network object to a plain domain model.
     *
     * @return A [Job] with the same listing details.
     */
    fun toDomain(): Job = Job(
        id = id,
        title = title,
        company = company,
        location = location,
        salary = salary,
        tags = tags,
        domain = domain,
        experienceRange = experienceRange,
        description = description,
        interviewPrepTopics = interviewPrepTopics
    )
}

/**
 * Request body sent when submitting an application to the backend.
 *
 * @property jobId Identifier of the job being applied to.
 * @property candidateEmail Contact email for the candidate.
 * @property pitchNote Optional short message included with the application.
 */
data class ApplicationRequestDto(
    val jobId: String,
    val candidateEmail: String,
    val pitchNote: String = ""
)

/**
 * Basic response returned after the backend receives an application.
 *
 * @property applicationId Backend identifier assigned to the application.
 * @property status Backend-reported application status.
 */
data class ApplicationResponseDto(
    val applicationId: String,
    val status: String
)

/**
 * [JobApiService] — Retrofit REST API contract for TalentStream backend.
 */
interface JobApiService {
    /**
     * Fetches all available job listings.
     *
     * @return Network transfer objects for the available jobs.
     */
    @GET("v1/jobs")
    suspend fun fetchJobs(): List<JobDto>

    /**
     * Fetches one listing by its backend identifier.
     *
     * @param id Identifier of the requested job.
     * @return The matching job transfer object.
     */
    @GET("v1/jobs/{id}")
    suspend fun fetchJobById(@Path("id") id: String): JobDto

    /**
     * Sends an application request to the backend.
     *
     * @param request Candidate and job details to submit.
     * @return Backend confirmation with the assigned ID and status.
     */
    @POST("v1/applications")
    suspend fun submitApplication(@Body request: ApplicationRequestDto): ApplicationResponseDto
}
