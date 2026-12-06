package com.aditya.rikzo.data.repository

import com.aditya.rikzo.data.local.TokenManager
import com.aditya.rikzo.data.model.AvailabilityRequest
import com.aditya.rikzo.data.model.DriverProfileDto
import com.aditya.rikzo.data.model.ErrorResponse
import com.aditya.rikzo.data.model.GroupDispatchResponse
import com.aditya.rikzo.data.model.LocationUpdateRequest
import com.aditya.rikzo.data.model.LocationUpdateResponse
import com.aditya.rikzo.data.model.OfferDto
import com.aditya.rikzo.data.network.NetworkResult
import com.aditya.rikzo.data.network.RikzoApiService
import com.google.gson.Gson
import retrofit2.Response

class DriverRepository(
    private val apiService: RikzoApiService,
    private val tokenManager: TokenManager
) {
    private val gson = Gson()

    suspend fun setAvailability(status: String): NetworkResult<DriverProfileDto> {
        return try {
            val response = apiService.setDriverAvailability(AvailabilityRequest(status))
            handleResponse(response)
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    suspend fun updateLocation(lat: Double, lng: Double): NetworkResult<LocationUpdateResponse> {
        return try {
            val response = apiService.updateDriverLocation(LocationUpdateRequest(lat, lng))
            handleResponse(response)
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    suspend fun getOffers(): NetworkResult<List<OfferDto>> {
        return try {
            val response = apiService.getDriverOffers()
            handleResponse(response)
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    suspend fun acceptOffer(offerId: String): NetworkResult<OfferDto> {
        return try {
            val response = apiService.acceptOffer(offerId)
            handleResponse(response)
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    suspend fun rejectOffer(offerId: String): NetworkResult<OfferDto> {
        return try {
            val response = apiService.rejectOffer(offerId)
            handleResponse(response)
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    suspend fun triggerGroupDispatch(): NetworkResult<GroupDispatchResponse> {
        return try {
            val response = apiService.triggerGroupDispatch()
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
            400 -> "Invalid parameters"
            401 -> "Session expired or unauthorized"
            403 -> "Action forbidden for drivers"
            404 -> "Offer or Profile not found"
            409 -> "Invalid offer or state transition"
            503 -> "Engine dispatch service unavailable"
            else -> "HTTP Error $code"
        }
    }
}
