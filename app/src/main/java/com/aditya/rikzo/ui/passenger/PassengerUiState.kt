package com.aditya.rikzo.ui.passenger

import com.aditya.rikzo.data.model.GroupDto
import com.aditya.rikzo.data.model.LocationDto
import com.aditya.rikzo.data.model.RideRequestDto

data class PassengerUiState(
    val activeRequest: RideRequestDto? = null,
    val activeGroup: GroupDto? = null,
    val pickupLat: String = "37.7749",
    val pickupLng: String = "-122.4194",
    val pickupAddress: String = "Market St, San Francisco",
    val dropoffLat: String = "37.7849",
    val dropoffLng: String = "-122.4094",
    val dropoffAddress: String = "Financial District, San Francisco",
    val passengersCount: Int = 1,
    val shareRide: Boolean = true,
    val fallbackChoice: String = "wait",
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
