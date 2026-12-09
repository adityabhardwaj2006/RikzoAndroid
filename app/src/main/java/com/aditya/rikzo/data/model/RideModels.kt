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
    @SerializedName("fallbackChoice") val fallbackChoice: String = "wait",
    @SerializedName("promoCode") val promoCode: String? = null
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

data class SimulationInfoDto(
    @SerializedName("enabled") val enabled: Boolean? = null,
    @SerializedName("seeded") val seeded: Boolean? = null,
    @SerializedName("dummyRidersCreated") val dummyRidersCreated: Int? = null,
    @SerializedName("availableNearbyDrivers") val availableNearbyDrivers: Int? = null,
    @SerializedName("availableNearbySimulatedDrivers") val availableNearbySimulatedDrivers: Int? = null
)

data class CandidatePoolDto(
    @SerializedName("pendingSharedRequests") val pendingSharedRequests: Int? = null,
    @SerializedName("compatiblePendingRequests") val compatiblePendingRequests: Int? = null
)

data class MatchingGroupDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("state") val state: String? = null,
    @SerializedName("memberCount") val memberCount: Int? = null,
    @SerializedName("driverId") val driverId: String? = null
)

data class MatchingOfferDto(
    @SerializedName("state") val state: String? = null,
    @SerializedName("expiresAt") val expiresAt: String? = null
)

data class MatchingTripDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("state") val state: String? = null,
    @SerializedName("speedKmh") val speedKmh: Double? = null,
    @SerializedName("totalDistanceKm") val totalDistanceKm: Double? = null,
    @SerializedName("distanceTravelledKm") val distanceTravelledKm: Double? = null,
    @SerializedName("remainingDistanceKm") val remainingDistanceKm: Double? = null,
    @SerializedName("expectedEndAt") val expectedEndAt: String? = null
)

data class MatchingStatusDto(
    @SerializedName("requestId") val requestId: String,
    @SerializedName("requestState") val requestState: String,
    @SerializedName("phase") val phase: String,
    @SerializedName("explanation") val explanation: String? = null,
    @SerializedName("dispatchMode") val dispatchMode: String? = null,
    @SerializedName("matchingAttempts") val matchingAttempts: Int? = null,
    @SerializedName("lastMatchingAttemptAt") val lastMatchingAttemptAt: String? = null,
    @SerializedName("simulation") val simulation: SimulationInfoDto? = null,
    @SerializedName("candidatePool") val candidatePool: CandidatePoolDto? = null,
    @SerializedName("group") val group: MatchingGroupDto? = null,
    @SerializedName("offer") val offer: MatchingOfferDto? = null,
    @SerializedName("trip") val trip: MatchingTripDto? = null
)
