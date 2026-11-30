package com.pawan.hirejetpack.presentation.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pawan.hirejetpack.domain.UserProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// ============================================================================
// SECTION 2: VIEWMODEL / STATE HOLDER (OOP Encapsulation & SRP)
// ============================================================================

/**
 * [LoginViewModel] manages UI business logic for authentication.
 *
 * OOP Concept: Single Responsibility Principle (SRP) & Encapsulation
 * Keeps business logic entirely separate from UI rendering logic.
 * Encapsulates mutable internal state [_uiState] behind a public, read-only [uiState].
 */
class LoginViewModel : ViewModel() {

    // Encapsulated internal mutable state (Private)
    private val _uiState = MutableStateFlow<LoginUiState>(LoginUiState.Idle)

    // Public read-only exposure of the state (Abstraction)
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    /**
     * Checks the entered values and runs the app's sample sign-in flow.
     *
     * Empty values immediately produce an error. Otherwise this method shows
     * Loading, waits to simulate a network request, and then publishes a sample
     * signed-in profile using the supplied email.
     *
     * @param email Email address entered on the login screen.
     * @param pass Password entered on the login screen.
     */
    fun performLogin(email: String, pass: String) {
        if (email.isBlank() || pass.isBlank()) {
            _uiState.value = LoginUiState.Error("Email and password cannot be empty.")
            return
        }

        viewModelScope.launch {
            _uiState.value = LoginUiState.Loading
            
            // Simulate network latency
            delay(1500)

            // Mock authentication success
            val user = UserProfile(
                name = "Pawan Kumar",
                email = email,
                role = "Android Developer"
            )
            _uiState.value = LoginUiState.Success(user)
        }
    }

    /** Returns the login state to Idle, for example after the user logs out. */
    fun resetState() {
        _uiState.value = LoginUiState.Idle
    }
}
