package com.aditya.rikzo.data.model

import com.google.gson.annotations.SerializedName

data class SimulationStartRequest(
    @SerializedName("userLocation") val userLocation: LocationDto,
    @SerializedName("driverCount") val driverCount: Int = 12,
    @SerializedName("passengerCount") val passengerCount: Int = 8,
    @SerializedName("radiusKm") val radiusKm: Double = 3.0,
    @SerializedName("seed") val seed: Long? = 42
)

data class SimulatedDriverDto(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String? = null,
    @SerializedName("location") val location: LocationDto? = null,
    @SerializedName("status") val status: String = "available",
    @SerializedName("capacity") val capacity: Int = 4,
    @SerializedName("headingDeg") val headingDeg: Double? = null,
    @SerializedName("speedKmh") val speedKmh: Double? = null,
    @SerializedName("lastHeartbeatAt") val lastHeartbeatAt: String? = null
) {
    val lat: Double get() = location?.lat ?: 0.0
    val lng: Double get() = location?.lng ?: 0.0
}

data class SimulatedPassengerDto(
    @SerializedName("id") val id: String,
    @SerializedName("requestId") val requestId: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("pickup") val pickup: LocationDto,
    @SerializedName("destination") val destination: LocationDto,
    @SerializedName("passengerCount") val passengerCount: Int = 1,
    @SerializedName("requestTimestamp") val requestTimestamp: String? = null,
    @SerializedName("sharePreference") val sharePreference: Boolean = true,
    @SerializedName("requestStatus") val requestStatus: String = "assigned"
) {
    val dropoff: LocationDto get() = destination
}

data class SimulatedAssignmentDto(
    @SerializedName("driverId") val driverId: String,
    @SerializedName("passengerIds") val passengerIds: List<String> = emptyList(),
    @SerializedName("passengerRequestIds") val passengerRequestIds: List<String> = emptyList(),
    @SerializedName("totalPassengers") val totalPassengers: Int = 1,
    @SerializedName("etaSec") val etaSec: Double = 0.0,
    @SerializedName("routeId") val routeId: String
)

data class SimulatedStopDto(
    @SerializedName("type") val type: String,
    @SerializedName("passengerId") val passengerId: String,
    @SerializedName("location") val location: LocationDto
)

data class SimulatedRouteDto(
    @SerializedName("id") val id: String,
    @SerializedName("driverId") val driverId: String,
    @SerializedName("passengerIds") val passengerIds: List<String> = emptyList(),
    @SerializedName("coordinates") val coordinates: List<LocationDto> = emptyList(),
    @SerializedName("stops") val stops: List<SimulatedStopDto> = emptyList(),
    @SerializedName("distanceKm") val distanceKm: Double = 0.0,
    @SerializedName("etaSec") val etaSec: Double = 0.0
)

data class SimulationStatsDto(
    @SerializedName("totalDrivers") val totalDrivers: Int = 0,
    @SerializedName("availableDrivers") val availableDrivers: Int = 0,
    @SerializedName("totalPassengers") val totalPassengers: Int = 0,
    @SerializedName("matchedPassengers") val matchedPassengers: Int = 0,
    @SerializedName("unmatchedPassengers") val unmatchedPassengers: Int = 0,
    @SerializedName("activeGroups") val activeGroups: Int = 0
)

data class SimulationResponse(
    @SerializedName("success") val success: Boolean = true,
    @SerializedName("simulationId") val simulationId: String? = null,
    @SerializedName("userLocation") val userLocation: LocationDto? = null,
    @SerializedName("config") val config: Map<String, Any>? = null,
    @SerializedName("drivers") val drivers: List<SimulatedDriverDto> = emptyList(),
    @SerializedName("passengers") val passengers: List<SimulatedPassengerDto> = emptyList(),
    @SerializedName("assignments") val assignments: List<SimulatedAssignmentDto> = emptyList(),
    @SerializedName("routes") val routes: List<SimulatedRouteDto> = emptyList(),
    @SerializedName("stats") val stats: SimulationStatsDto? = null
)
