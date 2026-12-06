package com.aditya.rikzo.data.repository

import com.aditya.rikzo.data.local.TokenManager
import com.aditya.rikzo.data.model.ErrorResponse
import com.aditya.rikzo.data.model.TripCancelRequest
import com.aditya.rikzo.data.model.TripDto
import com.aditya.rikzo.data.model.TripIncompleteErrorResponse
import com.aditya.rikzo.data.network.NetworkResult
import com.aditya.rikzo.data.network.RikzoApiService
import com.google.gson.Gson
import retrofit2.Response

class TripRepository(
    private val apiService: RikzoApiService,
    private val tokenManager: TokenManager
) {
    private val gson = Gson()

    suspend fun getActiveTrip(): NetworkResult<TripDto> {
        return try {
            val response = apiService.getActiveTrip()
            handleResponse(response)
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    suspend fun startTrip(groupId: String): NetworkResult<TripDto> {
        return try {
            val response = apiService.startTrip(groupId)
            handleResponse(response)
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    suspend fun completeTrip(tripId: String): NetworkResult<TripDto> {
        return try {
            val response = apiService.completeTrip(tripId)
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    NetworkResult.Success(body)
                } else {
                    NetworkResult.Error("Empty response body", response.code())
                }
            } else if (response.code() == 409) {
                // Trip not yet completed - parse remaining time/distance
                val errorJson = response.errorBody()?.string()
                val parsed = if (!errorJson.isNullOrBlank()) {
                    try { gson.fromJson(errorJson, TripIncompleteErrorResponse::class.java) } catch (e: Exception) { null }
                } else null

                val msg = parsed?.error ?: "Trip has not reached expected completion time"
                NetworkResult.Error(msg, 409)
            } else {
                NetworkResult.Error(parseErrorMessage(response), response.code())
            }
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    suspend fun cancelTrip(tripId: String, reason: String = "driver_cancelled"): NetworkResult<TripDto> {
        return try {
            val response = apiService.cancelTrip(tripId, TripCancelRequest(reason))
            handleResponse(response)
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    suspend fun getPassengerTrip(tripId: String): NetworkResult<TripDto> {
        return try {
            val response = apiService.getPassengerTrip(tripId)
            handleResponse(response)
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    private fun <T> handleResponse(response: Response<T>): NetworkResult<T> {
        if (response.isSuccessful) {
            val body = response.body()
            if (body != null) {
                return NetworkResult.Success(body)
            }
            return NetworkResult.Error("Empty response body", response.code())
        } else {
            val errorMsg = parseErrorMessage(response)
            return NetworkResult.Error(errorMsg, response.code())
        }
    }

    private fun parseErrorMessage(response: Response<*>): String {
        if (response.code() == 401) {
            tokenManager.clearSession()
        }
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
            400 -> "Invalid trip parameters"
            401 -> "Session expired or unauthorized"
            403 -> "Forbidden action for this trip"
            404 -> "Trip not found"
            409 -> "Trip in invalid state for operation"
            500 -> "Internal server error"
            else -> "HTTP Error $code"
        }
    }
}
