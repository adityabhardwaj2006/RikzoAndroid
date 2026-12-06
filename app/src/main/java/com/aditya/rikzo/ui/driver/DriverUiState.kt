package com.aditya.rikzo.ui.driver

import com.aditya.rikzo.data.model.LocationDto
import com.aditya.rikzo.data.model.OfferDto
import com.aditya.rikzo.data.model.TripDto

data class DriverUiState(
    val isAvailable: Boolean = false,
    val driverLocation: LocationDto = LocationDto(37.7749, -122.4194, "Market St, San Francisco"),
    val offers: List<OfferDto> = emptyList(),
    val activeTrip: TripDto? = null,
    val isLoading: Boolean = false,
    val isDispatching: Boolean = false,
    val errorMessage: String? = null,
    val isSimulatingMovement: Boolean = false
)
