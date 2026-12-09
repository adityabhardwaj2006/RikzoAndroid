package com.aditya.rikzo.data.repository

import com.aditya.rikzo.data.local.TokenManager
import com.aditya.rikzo.data.model.ErrorResponse
import com.aditya.rikzo.data.model.GroupDispatchResponse
import com.aditya.rikzo.data.model.GroupDto
import com.aditya.rikzo.data.model.LocationDto
import com.aditya.rikzo.data.model.MatchingStatusDto
import com.aditya.rikzo.data.model.RideRequestCreate
import com.aditya.rikzo.data.model.RideRequestDto
import com.aditya.rikzo.data.network.NetworkResult
import com.aditya.rikzo.data.network.RikzoApiService
import com.google.gson.Gson
import retrofit2.Response
import java.util.UUID

class PassengerRepository(
    private val apiService: RikzoApiService,
    private val tokenManager: TokenManager
) {
    private val gson = Gson()
    private var currentDraftIdempotencyKey: String? = null

    fun getOrCreateDraftIdempotencyKey(): String {
        val existing = currentDraftIdempotencyKey
        if (existing != null) return existing
        val newKey = UUID.randomUUID().toString()
        currentDraftIdempotencyKey = newKey
        return newKey
    }

    fun resetDraftIdempotencyKey() {
        currentDraftIdempotencyKey = null
    }

    suspend fun createRideRequest(
        pickup: LocationDto,
        dropoff: LocationDto,
        passengers: Int = 1,
        share: Boolean = false,
        fallbackChoice: String = "wait",
        promoCode: String? = null,
        retryKey: String? = null
    ): NetworkResult<RideRequestDto> {
        val key = retryKey ?: getOrCreateDraftIdempotencyKey()

        return try {
            val body = RideRequestCreate(
                pickup = pickup,
                dropoff = dropoff,
                passengers = passengers,
                share = share,
                fallbackChoice = fallbackChoice,
                promoCode = promoCode?.ifBlank { null }
            )
            val response = apiService.createRideRequest(idempotencyKey = key, request = body)

            if (response.isSuccessful) {
                val rideRequest = response.body()
                if (rideRequest != null) {
                    currentDraftIdempotencyKey = null
                    tokenManager.saveActiveRequestId(rideRequest.id)
                    tokenManager.saveActiveLocations(rideRequest.pickup, rideRequest.dropoff)
                    NetworkResult.Success(rideRequest)
                } else {
                    NetworkResult.Error("Empty response body", response.code())
                }
            } else {
                val errorMsg = parseErrorMessage(response)
                NetworkResult.Error(errorMsg, response.code())
            }
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    suspend fun getRideRequest(requestId: String): NetworkResult<RideRequestDto> {
        return try {
            val response = apiService.getRideRequest(requestId)
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    tokenManager.saveActiveRequestId(body.id)
                    tokenManager.saveActiveLocations(body.pickup, body.dropoff)
                    NetworkResult.Success(body)
                } else {
                    NetworkResult.Error("Empty response body", response.code())
                }
            } else {
                NetworkResult.Error(parseErrorMessage(response), response.code())
            }
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    suspend fun getRequestMatchingStatus(requestId: String): NetworkResult<MatchingStatusDto> {
        return try {
            val response = apiService.getRequestMatchingStatus(requestId)
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    NetworkResult.Success(body)
                } else {
                    NetworkResult.Error("Empty response body", response.code())
                }
            } else {
                NetworkResult.Error(parseErrorMessage(response), response.code())
            }
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    suspend fun triggerGroupDispatch(): NetworkResult<GroupDispatchResponse> {
        return try {
            val response = apiService.triggerGroupDispatch()
            if (response.isSuccessful && response.body() != null) {
                NetworkResult.Success(response.body()!!)
            } else {
                NetworkResult.Error(parseErrorMessage(response), response.code())
            }
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    suspend fun cancelRideRequest(requestId: String): NetworkResult<RideRequestDto> {
        return try {
            val response = apiService.cancelRideRequest(requestId)
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    tokenManager.saveActiveRequestId(null)
                    NetworkResult.Success(body)
                } else {
                    NetworkResult.Error("Empty response body", response.code())
                }
            } else {
                NetworkResult.Error(parseErrorMessage(response), response.code())
            }
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    suspend fun getRequestGroup(requestId: String): NetworkResult<GroupDto> {
        return try {
            val response = apiService.getRequestGroup(requestId)
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    NetworkResult.Success(body)
                } else {
                    NetworkResult.Error("Empty response body", response.code())
                }
            } else {
                NetworkResult.Error(parseErrorMessage(response), response.code())
            }
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    fun getActiveRequestId(): String? = tokenManager.getActiveRequestId()

    fun getSavedPickupLocation(): LocationDto? = tokenManager.getActivePickupLocation()

    fun getSavedDropoffLocation(): LocationDto? = tokenManager.getActiveDropoffLocation()

    fun clearActiveRequestId() {
        tokenManager.saveActiveRequestId(null)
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
            400 -> "Invalid request parameters"
            401 -> "Session expired or invalid token. Please log in again."
            403 -> "Forbidden request action"
            404 -> "Request or Group not found"
            409 -> "Request cannot be modified in its current state"
            500 -> "Internal server error"
            else -> "HTTP Error $code"
        }
    }
}
