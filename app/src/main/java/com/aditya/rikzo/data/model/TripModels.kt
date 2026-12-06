package com.aditya.rikzo.data.model

import com.google.gson.annotations.SerializedName

data class TripDto(
    @SerializedName("_id") val id: String,
    @SerializedName("group") val group: String,
    @SerializedName("driver") val driver: String,
    @SerializedName("requests") val requests: List<String>? = null,
    @SerializedName("state") val state: String,
    @SerializedName("startedAt") val startedAt: String? = null,
    @SerializedName("expectedEndAt") val expectedEndAt: String? = null,
    @SerializedName("completedAt") val completedAt: String? = null,
    @SerializedName("startLocation") val startLocation: LocationDto? = null,
    @SerializedName("lastLocation") val lastLocation: LocationDto? = null,
    @SerializedName("waypoints") val waypoints: List<LocationDto>? = null,
    @SerializedName("totalDistanceKm") val totalDistanceKm: Double? = null,
    @SerializedName("speedKmh") val speedKmh: Double? = null,
    @SerializedName("estimatedDurationMs") val estimatedDurationMs: Long? = null,
    @SerializedName("passengerCount") val passengerCount: Int? = null,
    @SerializedName("distanceTravelledKm") val distanceTravelledKm: Double? = null,
    @SerializedName("remainingDistanceKm") val remainingDistanceKm: Double? = null,
    @SerializedName("cancelReason") val cancelReason: String? = null
)

data class TripCancelRequest(
    @SerializedName("reason") val reason: String = "driver_cancelled"
)

data class TripProgressDto(
    @SerializedName("status") val status: String,
    @SerializedName("tripId") val tripId: String,
    @SerializedName("lastLocation") val lastLocation: LocationDto? = null,
    @SerializedName("distanceTravelledKm") val distanceTravelledKm: Double? = null,
    @SerializedName("remainingDistanceKm") val remainingDistanceKm: Double? = null
)

data class TripIncompleteErrorResponse(
    @SerializedName("error") val error: String? = null,
    @SerializedName("trip") val trip: TripProgressDto? = null
)
