package com.aditya.rikzo.ui.passenger

import com.aditya.rikzo.data.model.GroupDto
import com.aditya.rikzo.data.model.LocationDto
import com.aditya.rikzo.data.model.MatchingStatusDto
import com.aditya.rikzo.data.model.RideRequestDto

data class PassengerUiState(
    val activeRequest: RideRequestDto? = null,
    val activeGroup: GroupDto? = null,
    val matchingStatus: MatchingStatusDto? = null,
    val pickupLat: String = "28.6180",
    val pickupLng: String = "77.0340",
    val pickupAddress: String = "Mohan Garden, Delhi",
    val dropoffLat: String = "28.6139",
    val dropoffLng: String = "77.2090",
    val dropoffAddress: String = "Connaught Place, Delhi",
    val pickupSearchQuery: String = "",
    val pickupSearchResults: List<LocationDto> = emptyList(),
    val isPickupSearching: Boolean = false,
    val dropoffSearchQuery: String = "",
    val dropoffSearchResults: List<LocationDto> = emptyList(),
    val isDropoffSearching: Boolean = false,
    val nearbyDrivers: List<LocationDto> = emptyList(),
    val poolRiders: List<LocationDto> = emptyList(),
    val passengersCount: Int = 1,
    val shareRide: Boolean = true,
    val fallbackChoice: String = "wait",
    val promoCodeInput: String = "BOOKNEW",
    val isSubmitting: Boolean = false,
    val isPolling: Boolean = false,
    val isCancelling: Boolean = false,
    val errorMessage: String? = null,
    val currentIdempotencyKey: String? = null,
    val createdRequestId: String? = null,
    val isMapMode: Boolean = true,
    val isApiKeyConfigured: Boolean = true,
    val searchResults: List<LocationDto> = emptyList(),
    val isSearching: Boolean = false,
    val currentDeviceLocation: LocationDto? = null
)
