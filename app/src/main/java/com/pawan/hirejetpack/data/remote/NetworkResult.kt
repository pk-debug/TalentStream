package com.pawan.hirejetpack.data.remote

/**
 * [NetworkResult] — sealed wrapper for REST API responses, enabling
 * exhaustive handling of success and failure states in repositories and use cases.
 */
sealed interface NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>
    data class Error(
        val message: String,
        val code: Int? = null,
        val cause: Throwable? = null
    ) : NetworkResult<Nothing>
}
