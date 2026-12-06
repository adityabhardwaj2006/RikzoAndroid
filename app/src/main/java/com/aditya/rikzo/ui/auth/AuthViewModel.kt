package com.aditya.rikzo.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aditya.rikzo.data.network.NetworkResult
import com.aditya.rikzo.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        checkSession()
    }

    fun checkSession() {
        if (repository.isLoggedIn()) {
            val user = repository.getCurrentUser()
            _uiState.update { it.copy(currentUser = user) }
        }
    }

    fun toggleAuthMode() {
        _uiState.update {
            it.copy(
                isLoginMode = !it.isLoginMode,
                errorMessage = null
            )
        }
    }

    fun onEmailChange(email: String) {
        _uiState.update { it.copy(emailInput = email, errorMessage = null) }
    }

    fun onPasswordChange(password: String) {
        _uiState.update { it.copy(passwordInput = password, errorMessage = null) }
    }

    fun onNameChange(name: String) {
        _uiState.update { it.copy(nameInput = name, errorMessage = null) }
    }

    fun onRoleChange(role: String) {
        _uiState.update { it.copy(selectedRole = role, errorMessage = null) }
    }

    fun onVehicleNumberChange(vehicleNumber: String) {
        _uiState.update { it.copy(vehicleNumberInput = vehicleNumber, errorMessage = null) }
    }

    fun onCapacityChange(capacity: String) {
        _uiState.update { it.copy(capacityInput = capacity, errorMessage = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun submit() {
        val currentState = _uiState.value
        if (currentState.isLoginMode) {
            login()
        } else {
            register()
        }
    }

    private fun login() {
        val state = _uiState.value
        if (state.emailInput.isBlank() || state.passwordInput.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Email and password are required") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = repository.login(state.emailInput, state.passwordInput)) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            currentUser = result.data,
                            errorMessage = null
                        )
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.message
                        )
                    }
                }
                is NetworkResult.Exception -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.e.localizedMessage ?: "Network connection failed"
                        )
                    }
                }
            }
        }
    }

    private fun register() {
        val state = _uiState.value
        if (state.nameInput.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Full name is required") }
            return
        }
        if (state.emailInput.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Email address is required") }
            return
        }
        if (state.passwordInput.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Password is required") }
            return
        }

        var capacityInt: Int? = null
        if (state.selectedRole == "driver") {
            if (state.vehicleNumberInput.isBlank()) {
                _uiState.update { it.copy(errorMessage = "Vehicle number is required for drivers") }
                return
            }
            capacityInt = state.capacityInput.toIntOrNull()
            if (capacityInt == null || capacityInt !in 1..12) {
                _uiState.update { it.copy(errorMessage = "Vehicle capacity must be an integer between 1 and 12") }
                return
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.register(
                name = state.nameInput,
                email = state.emailInput,
                password = state.passwordInput,
                role = state.selectedRole,
                vehicleNumber = if (state.selectedRole == "driver") state.vehicleNumberInput else null,
                capacity = capacityInt
            )

            when (result) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            currentUser = result.data,
                            errorMessage = null
                        )
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.message
                        )
                    }
                }
                is NetworkResult.Exception -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.e.localizedMessage ?: "Network connection failed"
                        )
                    }
                }
            }
        }
    }

    fun logout() {
        repository.logout()
        _uiState.update {
            AuthUiState(
                isLoginMode = true,
                currentUser = null
            )
        }
    }

    class Factory(private val repository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(repository) as T
        }
    }
}
