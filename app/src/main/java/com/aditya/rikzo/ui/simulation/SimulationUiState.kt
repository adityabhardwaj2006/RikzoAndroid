package com.aditya.rikzo.ui.simulation

import com.aditya.rikzo.data.model.LocationDto
import com.aditya.rikzo.data.model.SimulatedAssignmentDto
import com.aditya.rikzo.data.model.SimulatedDriverDto
import com.aditya.rikzo.data.model.SimulatedPassengerDto
import com.aditya.rikzo.data.model.SimulatedRouteDto
import com.aditya.rikzo.data.model.SimulationResponse

data class SimulationUiState(
    val isLoading: Boolean = false,
    val isLocationLoading: Boolean = false,
    val userLocation: LocationDto? = null,
    val selectedSearchLocation: LocationDto? = null,
    val searchQuery: String = "",
    val searchResults: List<LocationDto> = emptyList(),
    val isSearching: Boolean = false,
    val simulationData: SimulationResponse? = null,
    val selectedDriver: SimulatedDriverDto? = null,
    val selectedPassenger: SimulatedPassengerDto? = null,
    val selectedAssignment: SimulatedAssignmentDto? = null,
    val selectedRoute: SimulatedRouteDto? = null,
    val errorMessage: String? = null,
    val isPermissionGranted: Boolean = false,
    val shouldFitCameraBounds: Boolean = true
)
