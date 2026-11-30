package com.pawan.hirejetpack.presentation.state

import com.pawan.hirejetpack.domain.UserProfile

/**
 * [LoginUiState] Sealed Interface.
 *
 * OOP Concept: Abstraction & Polymorphism
 * Defines a strictly bounded set of distinct UI states. The UI layer
 * polymorphically handles whichever concrete state subclass is currently
 * active, instead of juggling separate boolean flags (isLoading, hasError,
 * errorMessage...) that could contradict each other.
 */

sealed interface LoginUiState {
    /** No sign-in attempt is currently running. */
    object Idle : LoginUiState
    /** A sign-in attempt is in progress. */
    object Loading : LoginUiState
    /**
     * Sign-in completed and contains the profile for the signed-in user.
     *
     * @param user Profile returned for the signed-in user.
     */
    data class Success(val user: UserProfile) : LoginUiState
    /**
     * Sign-in could not continue and contains a message for the screen.
     *
     * @param message Short explanation shown to the user.
     */
    data class Error(val message: String) : LoginUiState
}
