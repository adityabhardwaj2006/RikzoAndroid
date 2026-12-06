package com.aditya.rikzo.data.model

import com.google.gson.annotations.SerializedName

data class LocationDto(
    @SerializedName("lat") val lat: Double,
    @SerializedName("lng") val lng: Double,
    @SerializedName("address") val address: String? = null
)

data class RideRequestCreate(
    @SerializedName("pickup") val pickup: LocationDto,
    @SerializedName("dropoff") val dropoff: LocationDto,
    @SerializedName("passengers") val passengers: Int = 1,
    @SerializedName("share") val share: Boolean = false,
    @SerializedName("fallbackChoice") val fallbackChoice: String = "wait"
)

data class RideRequestDto(
    @SerializedName("_id") val id: String,
    @SerializedName("passenger") val passenger: String,
    @SerializedName("pickup") val pickup: LocationDto,
    @SerializedName("dropoff") val dropoff: LocationDto,
    @SerializedName("passengers") val passengers: Int,
    @SerializedName("share") val share: Boolean,
    @SerializedName("fallbackChoice") val fallbackChoice: String,
    @SerializedName("state") val state: String,
    @SerializedName("group") val group: String? = null,
    @SerializedName("trip") val trip: String? = null,
    @SerializedName("idempotencyKey") val idempotencyKey: String? = null,
    @SerializedName("cancelledAt") val cancelledAt: String? = null,
    @SerializedName("createdAt") val createdAt: String? = null,
    @SerializedName("updatedAt") val updatedAt: String? = null
)

data class GroupRouteDto(
    @SerializedName("pickupOrderIds") val pickupOrderIds: List<String>? = null,
    @SerializedName("orderIds") val orderIds: List<String>? = null,
    @SerializedName("totalDistance") val totalDistance: Double? = null
)

data class GroupDto(
    @SerializedName("_id") val id: String,
    @SerializedName("requests") val requests: List<RideRequestDto>? = null,
    @SerializedName("state") val state: String,
    @SerializedName("driver") val driver: String? = null,
    @SerializedName("dispatchedAt") val dispatchedAt: String? = null,
    @SerializedName("pickup") val pickup: LocationDto? = null,
    @SerializedName("dropoff") val dropoff: LocationDto? = null,
    @SerializedName("route") val route: GroupRouteDto? = null,
    @SerializedName("dissolveReason") val dissolveReason: String? = null,
    @SerializedName("createdAt") val createdAt: String? = null,
    @SerializedName("updatedAt") val updatedAt: String? = null
)
