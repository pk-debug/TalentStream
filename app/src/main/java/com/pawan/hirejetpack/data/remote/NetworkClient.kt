package com.pawan.hirejetpack.data.remote

import com.pawan.hirejetpack.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * [NetworkClient] — centralized OkHttp & Retrofit factory.
 *
 * BFSI / Security Best Practices:
 * - Redacts `Authorization` and `x-goog-api-key` headers in HTTP logs.
 * - Enforces explicit connect/read/write timeouts for predictable mobile UX.
 * - Uses `BuildConfig.DEBUG` to disable body-level logging in release builds.
 */
object NetworkClient {

    private const val DEFAULT_BASE_URL = "https://api.talentstream.dev/"

    val okHttpClient: OkHttpClient by lazy {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.HEADERS
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
            redactHeader("Authorization")
            redactHeader("x-goog-api-key")
        }

        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS) // Extended for SSE LLM streaming
            .writeTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(loggingInterceptor)
            .build()
    }

    /**
     * Creates a Retrofit implementation of the job API.
     *
     * @param baseUrl Backend base URL; it must end with a slash for Retrofit.
     * @return API service configured with this object's shared OkHttp client.
     */
    fun createJobApiService(baseUrl: String = DEFAULT_BASE_URL): JobApiService {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(JobApiService::class.java)
    }
}
