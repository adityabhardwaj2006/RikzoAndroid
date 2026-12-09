package com.aditya.rikzo.ui.trip

import com.aditya.rikzo.data.model.LocationDto
import com.aditya.rikzo.data.model.TripDto

data class TripUiState(
    val trip: TripDto? = null,
    val driverLocation: LocationDto? = null,
    val waypoints: List<LocationDto> = emptyList(),
    val calculatedFare: Double = 30.0,
    val isLoading: Boolean = false,
    val isCompleting: Boolean = false,
    val errorMessage: String? = null,
    val isTripCompleted: Boolean = false,
    val isPolling: Boolean = false
)
