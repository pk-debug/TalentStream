package com.pawan.hirejetpack.data.remote

/**
 * Represents either a successful network response or a described failure.
 *
 * Use a `when` expression to handle both cases explicitly.
 *
 * @param T Type of data carried by a successful response.
 */
sealed interface NetworkResult<out T> {
    /**
     * Successful response containing the requested data.
     *
     * @param T Type of the returned data.
     * @property data Value returned by the network operation.
     */
    data class Success<T>(val data: T) : NetworkResult<T>

    /**
     * Failure information for a network operation.
     *
     * @property message Human-readable explanation of the failure.
     * @property code Optional HTTP or service error code.
     * @property cause Optional underlying exception.
     */
    data class Error(
        val message: String,
        val code: Int? = null,
        val cause: Throwable? = null
    ) : NetworkResult<Nothing>
}
