package com.aditya.rikzo.ui.simulation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aditya.rikzo.data.model.LocationDto
import com.aditya.rikzo.data.model.SimulatedDriverDto
import com.aditya.rikzo.data.model.SimulatedPassengerDto
import com.aditya.rikzo.data.network.NetworkResult
import com.aditya.rikzo.data.repository.LocationRepository
import com.aditya.rikzo.data.repository.SimulationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SimulationViewModel(
    private val simulationRepository: SimulationRepository,
    private val locationRepository: LocationRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(SimulationUiState())
    val uiState: StateFlow<SimulationUiState> = _uiState.asStateFlow()

    private var activeRequestToken: Long = 0L

    init {
        detectDeviceLocation()
    }

    fun onPermissionResult(isGranted: Boolean) {
        _uiState.update { it.copy(isPermissionGranted = isGranted) }
        if (isGranted) {
            detectDeviceLocation()
        } else {
            _uiState.update {
                it.copy(
                    errorMessage = "Location permission is required to detect user simulation center."
                )
            }
        }
    }

    fun detectDeviceLocation(onLocationDetected: ((LocationDto) -> Unit)? = null) {
        _uiState.update { it.copy(isLocationLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val loc = locationRepository?.getCurrentLocation()
                ?: LocationDto(lat = 28.6180, lng = 77.0340, address = "Mohan Garden, Delhi")

            _uiState.update {
                it.copy(
                    isLocationLoading = false,
                    userLocation = loc,
                    shouldFitCameraBounds = true
                )
            }
            onLocationDetected?.invoke(loc)
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query, errorMessage = null) }
        if (query.isBlank()) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true) }
            val results = locationRepository?.searchLocations(query) ?: emptyList()
            _uiState.update { it.copy(searchResults = results, isSearching = false) }
        }
    }

    fun selectSearchLocation(location: LocationDto) {
        clearSimulation()
        _uiState.update {
            it.copy(
                userLocation = location,
                selectedSearchLocation = location,
                searchQuery = "",
                searchResults = emptyList(),
                isSearching = false,
                shouldFitCameraBounds = true,
                errorMessage = null
            )
        }
    }

    fun selectDelhiPreset(presetName: String) {
        val presetLoc = when (presetName.lowercase()) {
            "connaught place", "cp" -> LocationDto(28.6139, 77.2090, "Connaught Place, Delhi")
            "mandi house" -> LocationDto(28.6250, 77.2340, "Mandi House, Delhi")
            "mohan garden" -> LocationDto(28.6180, 77.0340, "Mohan Garden, Delhi")
            "dwarka mor" -> LocationDto(28.6190, 77.0320, "Dwarka Mor, Delhi")
            else -> LocationDto(28.6139, 77.2090, "Connaught Place, Delhi")
        }
        selectSearchLocation(presetLoc)
    }

    fun useCurrentLocation() {
        clearSimulation()
        _uiState.update { it.copy(selectedSearchLocation = null, searchQuery = "", searchResults = emptyList()) }
        detectDeviceLocation()
    }

    fun clearSearch() {
        _uiState.update { it.copy(searchQuery = "", searchResults = emptyList(), isSearching = false) }
    }

    fun clearSimulation() {
        _uiState.update {
            it.copy(
                simulationData = null,
                selectedDriver = null,
                selectedPassenger = null,
                selectedAssignment = null,
                selectedRoute = null,
                errorMessage = null
            )
        }
    }

    fun startSimulation() {
        val userLoc = _uiState.value.userLocation
        if (userLoc == null) {
            detectDeviceLocation { startSimulation() }
            return
        }

        clearSimulation()
        val requestToken = ++activeRequestToken
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            when (val result = simulationRepository.startSimulation(userLoc.lat, userLoc.lng, driverCount = 12, passengerCount = 8, radiusKm = 3.0)) {
                is NetworkResult.Success -> {
                    if (requestToken != activeRequestToken) return@launch

                    val simData = result.data
                    val defaultAssignment = simData.assignments.firstOrNull()
                    val defaultRoute = simData.routes.find { it.id == defaultAssignment?.routeId } ?: simData.routes.firstOrNull()

                    Log.d(
                        "RikzoSimulation",
                        "Start Simulation Success | Assignments: ${simData.assignments.size}, Routes: ${simData.routes.size}, Selected RouteID: ${defaultRoute?.id}, Coordinates: ${defaultRoute?.coordinates?.size ?: 0}"
                    )

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            simulationData = simData,
                            userLocation = simData.userLocation ?: userLoc,
                            selectedAssignment = defaultAssignment,
                            selectedRoute = defaultRoute,
                            shouldFitCameraBounds = true,
                            errorMessage = if (simData.drivers.isEmpty() && simData.passengers.isEmpty()) {
                                "Simulation returned zero drivers or passengers nearby."
                            } else null
                        )
                    }
                }
                is NetworkResult.Error -> {
                    if (requestToken != activeRequestToken) return@launch

                    Log.e("RikzoSimulation", "Start Simulation Error | HTTP Status Code: ${result.code}, Error: ${result.message}")
                    if (result.code == 422) {
                        when (val retryResult = simulationRepository.startSimulation(userLoc.lat, userLoc.lng, driverCount = 6, passengerCount = 4, radiusKm = 2.0)) {
                            is NetworkResult.Success -> {
                                if (requestToken != activeRequestToken) return@launch
                                val simData = retryResult.data
                                val defaultAssignment = simData.assignments.firstOrNull()
                                val defaultRoute = simData.routes.find { it.id == defaultAssignment?.routeId } ?: simData.routes.firstOrNull()
                                _uiState.update {
                                    it.copy(
                                        isLoading = false,
                                        simulationData = simData,
                                        userLocation = simData.userLocation ?: userLoc,
                                        selectedAssignment = defaultAssignment,
                                        selectedRoute = defaultRoute,
                                        shouldFitCameraBounds = true,
                                        errorMessage = null
                                    )
                                }
                                return@launch
                            }
                            else -> {}
                        }
                    }

                    val userFriendlyError = if (result.code == 422) {
                        "📍 Selected location is outside the backend's loaded Delhi OSM map extract. Please tap a Delhi preset below (Connaught Place, Mandi House, Mohan Garden)."
                    } else result.message

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            simulationData = null,
                            selectedDriver = null,
                            selectedPassenger = null,
                            selectedAssignment = null,
                            selectedRoute = null,
                            errorMessage = userFriendlyError
                        )
                    }
                }
                is NetworkResult.Exception -> {
                    if (requestToken != activeRequestToken) return@launch

                    Log.e("RikzoSimulation", "Start Simulation Exception | Exception: ${result.e.localizedMessage}")
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            simulationData = null,
                            selectedDriver = null,
                            selectedPassenger = null,
                            selectedAssignment = null,
                            selectedRoute = null,
                            errorMessage = result.e.localizedMessage ?: "Network request failed. Ensure server connectivity."
                        )
                    }
                }
            }
        }
    }

    fun fetchSimulation(simulationId: String) {
        val requestToken = ++activeRequestToken
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            when (val result = simulationRepository.getSimulation(simulationId)) {
                is NetworkResult.Success -> {
                    if (requestToken != activeRequestToken) return@launch

                    val simData = result.data
                    val currentDriver = _uiState.value.selectedDriver
                    val currentPassenger = _uiState.value.selectedPassenger

                    val preservedDriver = simData.drivers.find { it.id == currentDriver?.id }
                    val preservedPassenger = simData.passengers.find { it.id == currentPassenger?.id }

                    val assignment = when {
                        preservedDriver != null -> simData.assignments.find { it.driverId == preservedDriver.id }
                        preservedPassenger != null -> simData.assignments.find {
                            it.passengerIds.contains(preservedPassenger.id) || it.passengerRequestIds.contains(preservedPassenger.requestId ?: "")
                        }
                        else -> simData.assignments.firstOrNull()
                    }

                    val route = simData.routes.find { it.id == assignment?.routeId } ?: simData.routes.firstOrNull()

                    Log.d(
                        "RikzoSimulation",
                        "Fetch Simulation Success | ID: $simulationId, Drivers: ${simData.drivers.size}, Routes: ${simData.routes.size}, Selected RouteID: ${route?.id}"
                    )

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            simulationData = simData,
                            userLocation = simData.userLocation ?: it.userLocation,
                            selectedDriver = preservedDriver,
                            selectedPassenger = preservedPassenger,
                            selectedAssignment = assignment,
                            selectedRoute = route,
                            errorMessage = null
                        )
                    }
                }
                is NetworkResult.Error -> {
                    if (requestToken != activeRequestToken) return@launch

                    Log.e("RikzoSimulation", "Fetch Simulation Error | Code: ${result.code}, Message: ${result.message}")
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            simulationData = null,
                            selectedDriver = null,
                            selectedPassenger = null,
                            selectedAssignment = null,
                            selectedRoute = null,
                            errorMessage = result.message
                        )
                    }
                }
                is NetworkResult.Exception -> {
                    if (requestToken != activeRequestToken) return@launch

                    Log.e("RikzoSimulation", "Fetch Simulation Exception: ${result.e.localizedMessage}")
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            simulationData = null,
                            selectedDriver = null,
                            selectedPassenger = null,
                            selectedAssignment = null,
                            selectedRoute = null,
                            errorMessage = result.e.localizedMessage ?: "Failed to fetch simulation"
                        )
                    }
                }
            }
        }
    }

    fun restartSimulation() {
        val simId = _uiState.value.simulationData?.simulationId
        if (simId.isNullOrBlank()) {
            startSimulation()
            return
        }

        clearSimulation()
        val requestToken = ++activeRequestToken
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            when (val result = simulationRepository.restartSimulation(simId)) {
                is NetworkResult.Success -> {
                    if (requestToken != activeRequestToken) return@launch

                    val simData = result.data
                    val defaultAssignment = simData.assignments.firstOrNull()
                    val defaultRoute = simData.routes.find { it.id == defaultAssignment?.routeId } ?: simData.routes.firstOrNull()

                    Log.d(
                        "RikzoSimulation",
                        "Restart Simulation Success | Assignments: ${simData.assignments.size}, Routes: ${simData.routes.size}, Selected RouteID: ${defaultRoute?.id}, Coordinates: ${defaultRoute?.coordinates?.size ?: 0}"
                    )

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            simulationData = simData,
                            userLocation = simData.userLocation ?: it.userLocation,
                            selectedAssignment = defaultAssignment,
                            selectedRoute = defaultRoute,
                            shouldFitCameraBounds = true,
                            errorMessage = null
                        )
                    }
                }
                is NetworkResult.Error -> {
                    if (requestToken != activeRequestToken) return@launch

                    Log.e("RikzoSimulation", "Restart Simulation Error | HTTP Status Code: ${result.code}, Error: ${result.message}. Falling back to fresh start.")
                    startSimulation()
                }
                is NetworkResult.Exception -> {
                    if (requestToken != activeRequestToken) return@launch

                    Log.e("RikzoSimulation", "Restart Simulation Exception: ${result.e.localizedMessage}. Falling back to fresh start.")
                    startSimulation()
                }
            }
        }
    }

    fun refreshSimulation() {
        val simId = _uiState.value.simulationData?.simulationId
        if (!simId.isNullOrBlank()) {
            fetchSimulation(simId)
        } else {
            restartSimulation()
        }
    }

    fun selectDriver(driver: SimulatedDriverDto?) {
        if (driver == null) {
            clearSelectedEntity()
            return
        }

        val simData = _uiState.value.simulationData
        val assignment = simData?.assignments?.find { it.driverId == driver.id }
        val route = simData?.routes?.find { it.id == assignment?.routeId || it.driverId == driver.id }

        Log.d("RikzoSimulation", "Selected Driver ${driver.id} | Route ID: ${route?.id}, Coordinates: ${route?.coordinates?.size ?: 0}")

        _uiState.update {
            it.copy(
                selectedDriver = driver,
                selectedPassenger = null,
                selectedAssignment = assignment,
                selectedRoute = route
            )
        }
    }

    fun selectPassenger(passenger: SimulatedPassengerDto?) {
        if (passenger == null) {
            clearSelectedEntity()
            return
        }

        val simData = _uiState.value.simulationData
        val assignment = simData?.assignments?.find {
            it.passengerIds.contains(passenger.id) || it.passengerRequestIds.contains(passenger.requestId ?: "")
        }
        val route = simData?.routes?.find { it.id == assignment?.routeId || it.passengerIds.contains(passenger.id) }

        Log.d("RikzoSimulation", "Selected Passenger ${passenger.id} | Route ID: ${route?.id}, Coordinates: ${route?.coordinates?.size ?: 0}")

        _uiState.update {
            it.copy(
                selectedPassenger = passenger,
                selectedDriver = null,
                selectedAssignment = assignment,
                selectedRoute = route
            )
        }
    }

    fun clearSelectedEntity() {
        _uiState.update {
            it.copy(
                selectedDriver = null,
                selectedPassenger = null,
                selectedAssignment = null,
                selectedRoute = null
            )
        }
    }

    fun consumeCameraBoundsFlag() {
        _uiState.update { it.copy(shouldFitCameraBounds = false) }
    }

    fun requestCameraBoundsReset() {
        _uiState.update { it.copy(shouldFitCameraBounds = true) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    class Factory(
        private val simulationRepository: SimulationRepository,
        private val locationRepository: LocationRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SimulationViewModel(simulationRepository, locationRepository) as T
        }
    }
}
