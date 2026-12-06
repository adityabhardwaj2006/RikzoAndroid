package com.aditya.rikzo.data.model

import com.google.gson.annotations.SerializedName

data class AvailabilityRequest(
    @SerializedName("status") val status: String
)

data class LocationUpdateRequest(
    @SerializedName("lat") val lat: Double,
    @SerializedName("lng") val lng: Double
)

data class LocationUpdateResponse(
    @SerializedName("location") val location: LocationDto,
    @SerializedName("status") val status: String
)

data class DriverProfileDto(
    @SerializedName("_id") val id: String,
    @SerializedName("user") val user: String,
    @SerializedName("vehicleNumber") val vehicleNumber: String,
    @SerializedName("capacity") val capacity: Int,
    @SerializedName("status") val status: String,
    @SerializedName("reservationGroupId") val reservationGroupId: String? = null,
    @SerializedName("location") val location: LocationDto? = null
)

data class OfferDto(
    @SerializedName("_id") val id: String,
    @SerializedName("group") val group: String,
    @SerializedName("driver") val driver: String,
    @SerializedName("state") val state: String,
    @SerializedName("expiresAt") val expiresAt: String,
    @SerializedName("respondedAt") val respondedAt: String? = null
)

data class GroupDispatchResponse(
    @SerializedName("offersCreated") val offersCreated: Int
)
