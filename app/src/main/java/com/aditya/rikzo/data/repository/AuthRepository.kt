package com.aditya.rikzo.data.repository

import com.aditya.rikzo.data.local.TokenManager
import com.aditya.rikzo.data.model.AuthResponse
import com.aditya.rikzo.data.model.ErrorResponse
import com.aditya.rikzo.data.model.LoginRequest
import com.aditya.rikzo.data.model.RegisterRequest
import com.aditya.rikzo.data.model.UserData
import com.aditya.rikzo.data.network.NetworkResult
import com.aditya.rikzo.data.network.RikzoApiService
import com.google.gson.Gson
import retrofit2.Response

class AuthRepository(
    private val apiService: RikzoApiService,
    private val tokenManager: TokenManager
) {
    private val gson = Gson()

    suspend fun login(email: String, password: String): NetworkResult<UserData> {
        return try {
            val response = apiService.login(LoginRequest(email = email.trim(), password = password))
            handleAuthResponse(response)
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    suspend fun register(
        name: String,
        email: String,
        password: String,
        role: String,
        vehicleNumber: String? = null,
        capacity: Int? = null
    ): NetworkResult<UserData> {
        return try {
            val request = RegisterRequest(
                name = name.trim(),
                email = email.trim(),
                password = password,
                role = role,
                vehicleNumber = vehicleNumber?.trim(),
                capacity = capacity
            )
            val response = apiService.register(request)
            handleAuthResponse(response)
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    private fun handleAuthResponse(response: Response<AuthResponse>): NetworkResult<UserData> {
        if (response.isSuccessful) {
            val body = response.body()
            if (body != null) {
                tokenManager.saveSession(body.token, body.user)
                return NetworkResult.Success(body.user)
            }
            return NetworkResult.Error("Empty response body from server", response.code())
        } else {
            val errorMsg = parseErrorMessage(response)
            return NetworkResult.Error(errorMsg, response.code())
        }
    }

    private fun parseErrorMessage(response: Response<*>): String {
        return try {
            val errorJson = response.errorBody()?.string()
            if (!errorJson.isNullOrBlank()) {
                val parsed = gson.fromJson(errorJson, ErrorResponse::class.java)
                parsed.error ?: defaultMessageForCode(response.code())
            } else {
                defaultMessageForCode(response.code())
            }
        } catch (e: Exception) {
            defaultMessageForCode(response.code())
        }
    }

    private fun defaultMessageForCode(code: Int): String {
        return when (code) {
            400 -> "Invalid request details"
            401 -> "Invalid credentials or unauthorized"
            403 -> "Forbidden action"
            409 -> "An account with these details already exists"
            500 -> "Server error. Please try again later."
            else -> "HTTP Error $code"
        }
    }

    fun getCurrentUser(): UserData? = tokenManager.getUserData()

    fun isLoggedIn(): Boolean = tokenManager.isLoggedIn()

    fun logout() {
        tokenManager.clearSession()
    }
}
