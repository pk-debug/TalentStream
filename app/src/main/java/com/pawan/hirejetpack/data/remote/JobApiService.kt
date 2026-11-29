package com.pawan.hirejetpack.data.remote

import com.pawan.hirejetpack.domain.Job
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * [JobDto] — Retrofit network transfer object decoupled from the domain [Job] model.
 * Keeps serialization annotations isolated in the data layer (Clean Architecture).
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

data class ApplicationRequestDto(
    val jobId: String,
    val candidateEmail: String,
    val pitchNote: String = ""
)

data class ApplicationResponseDto(
    val applicationId: String,
    val status: String
)

/**
 * [JobApiService] — Retrofit REST API contract for TalentStream backend.
 */
interface JobApiService {
    @GET("v1/jobs")
    suspend fun fetchJobs(): List<JobDto>

    @GET("v1/jobs/{id}")
    suspend fun fetchJobById(@Path("id") id: String): JobDto

    @POST("v1/applications")
    suspend fun submitApplication(@Body request: ApplicationRequestDto): ApplicationResponseDto
}
