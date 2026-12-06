package com.aditya.rikzo.ui.auth

import com.aditya.rikzo.data.model.UserData

data class AuthUiState(
    val isLoginMode: Boolean = true,
    val emailInput: String = "",
    val passwordInput: String = "",
    val nameInput: String = "",
    val selectedRole: String = "passenger",
    val vehicleNumberInput: String = "",
    val capacityInput: String = "4",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val currentUser: UserData? = null
)
