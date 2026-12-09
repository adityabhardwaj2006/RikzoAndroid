package com.aditya.rikzo.data.repository

import com.aditya.rikzo.data.local.TokenManager
import com.aditya.rikzo.data.model.ErrorResponse
import com.aditya.rikzo.data.model.LocationDto
import com.aditya.rikzo.data.model.SimulationResponse
import com.aditya.rikzo.data.model.SimulationStartRequest
import com.aditya.rikzo.data.network.NetworkResult
import com.aditya.rikzo.data.network.RikzoApiService
import com.google.gson.Gson
import retrofit2.Response

class SimulationRepository(
    private val apiService: RikzoApiService,
    private val tokenManager: TokenManager
) {
    private val gson = Gson()

    suspend fun startSimulation(
        userLat: Double,
        userLng: Double,
        driverCount: Int = 12,
        passengerCount: Int = 8,
        radiusKm: Double = 3.0,
        seed: Long? = 42
    ): NetworkResult<SimulationResponse> {
        return try {
            val body = SimulationStartRequest(
                userLocation = LocationDto(lat = userLat, lng = userLng, address = "User Simulation Center"),
                driverCount = driverCount,
                passengerCount = passengerCount,
                radiusKm = radiusKm,
                seed = seed
            )
            val response = apiService.startSimulation(body)

            if (response.isSuccessful) {
                val simRes = response.body()
                if (simRes != null) {
                    NetworkResult.Success(simRes)
                } else {
                    NetworkResult.Error("Empty simulation response body", response.code())
                }
            } else {
                val errorMsg = parseErrorMessage(response)
                NetworkResult.Error(errorMsg, response.code())
            }
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    suspend fun getSimulation(simulationId: String): NetworkResult<SimulationResponse> {
        return try {
            val response = apiService.getSimulation(simulationId)

            if (response.isSuccessful) {
                val simRes = response.body()
                if (simRes != null) {
                    NetworkResult.Success(simRes)
                } else {
                    NetworkResult.Error("Empty simulation response body", response.code())
                }
            } else {
                val errorMsg = parseErrorMessage(response)
                NetworkResult.Error(errorMsg, response.code())
            }
        } catch (e: Exception) {
            NetworkResult.Exception(e)
        }
    }

    suspend fun restartSimulation(
        simulationId: String,
        overrideParams: Map<String, Any> = emptyMap()
    ): NetworkResult<SimulationResponse> {
        return try {
            val response = apiService.restartSimulation(simulationId, overrideParams)

            if (response.isSuccessful) {
                val simRes = response.body()
                if (simRes != null) {
                    NetworkResult.Success(simRes)
                } else {
                    NetworkResult.Error("Empty simulation response body", response.code())
                }
            } else {
                val errorMsg = parseErrorMessage(response)
                NetworkResult.Error(errorMsg, response.code())
            }
        } catch (e: Exception) {
            NetworkResult.Exception(e)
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
            400 -> "Invalid simulation request parameters"
            401 -> "Session expired. Please log in again."
            403 -> "Simulation action forbidden"
            404 -> "Simulation instance not found or expired"
            422 -> "Requested population could not be snapped or routed in the local OSM map extract."
            503 -> "No local OSM graph configured on the backend server."
            500 -> "Backend simulation engine error"
            else -> "HTTP Error $code"
        }
    }
}
