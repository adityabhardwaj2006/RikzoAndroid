package com.aditya.rikzo.ui.passenger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aditya.rikzo.data.model.LocationDto
import com.aditya.rikzo.data.network.NetworkResult
import com.aditya.rikzo.data.repository.LocationRepository
import com.aditya.rikzo.data.repository.PassengerRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PassengerViewModel(
    private val repository: PassengerRepository,
    private val locationRepository: LocationRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(PassengerUiState())
    val uiState: StateFlow<PassengerUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null

    init {
        loadActiveRequest()
        checkApiKey()
    }

    private fun checkApiKey() {
        val configured = locationRepository?.isApiKeyConfigured() ?: false
        _uiState.update { it.copy(isApiKeyConfigured = configured) }
    }

    fun loadActiveRequest() {
        val activeId = repository.getActiveRequestId()
        if (!activeId.isNullOrBlank()) {
            fetchRequestDetails(activeId)
        }
    }

    fun onPickupLatChange(value: String) { _uiState.update { it.copy(pickupLat = value, errorMessage = null) } }
    fun onPickupLngChange(value: String) { _uiState.update { it.copy(pickupLng = value, errorMessage = null) } }
    fun onPickupAddressChange(value: String) { _uiState.update { it.copy(pickupAddress = value, errorMessage = null) } }

    fun onDropoffLatChange(value: String) { _uiState.update { it.copy(dropoffLat = value, errorMessage = null) } }
    fun onDropoffLngChange(value: String) { _uiState.update { it.copy(dropoffLng = value, errorMessage = null) } }
    fun onDropoffAddressChange(value: String) { _uiState.update { it.copy(dropoffAddress = value, errorMessage = null) } }

    fun onPassengersChange(count: Int) { _uiState.update { it.copy(passengersCount = count.coerceIn(1, 2)) } }
    fun onShareChange(share: Boolean) { _uiState.update { it.copy(shareRide = share) } }
    fun onFallbackChange(fallback: String) { _uiState.update { it.copy(fallbackChoice = fallback) } }

    fun toggleInputMode(isMapMode: Boolean) {
        _uiState.update { it.copy(isMapMode = isMapMode) }
    }

    fun selectPreset(pickupLat: String, pickupLng: String, pickupAddr: String, dropoffLat: String, dropoffLng: String, dropoffAddr: String) {
        _uiState.update {
            it.copy(
                pickupLat = pickupLat,
                pickupLng = pickupLng,
                pickupAddress = pickupAddr,
                dropoffLat = dropoffLat,
                dropoffLng = dropoffLng,
                dropoffAddress = dropoffAddr,
                errorMessage = null
            )
        }
    }

    fun selectPickupLocation(location: LocationDto) {
        _uiState.update {
            it.copy(
                pickupLat = location.lat.toString(),
                pickupLng = location.lng.toString(),
                pickupAddress = location.address ?: "${location.lat}, ${location.lng}",
                errorMessage = null
            )
        }
    }

    fun selectDropoffLocation(location: LocationDto) {
        _uiState.update {
            it.copy(
                dropoffLat = location.lat.toString(),
                dropoffLng = location.lng.toString(),
                dropoffAddress = location.address ?: "${location.lat}, ${location.lng}",
                errorMessage = null
            )
        }
    }

    fun reverseGeocodeCenter(lat: Double, lng: Double, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val address = locationRepository?.reverseGeocode(lat, lng)
            onResult(address)
        }
    }

    fun searchAddress(query: String) {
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

    fun clearSearch() {
        _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
    }

    fun fetchCurrentDeviceLocation(onLocationFound: (LocationDto) -> Unit) {
        viewModelScope.launch {
            val location = locationRepository?.getCurrentLocation()
            if (location != null) {
                _uiState.update { it.copy(currentDeviceLocation = location) }
                onLocationFound(location)
            } else {
                _uiState.update { it.copy(errorMessage = "Could not detect device location. Ensure location permissions are granted.") }
            }
        }
    }

    fun clearError() { _uiState.update { it.copy(errorMessage = null) } }
    fun consumeCreatedRequestId() { _uiState.update { it.copy(createdRequestId = null) } }

    fun submitRideRequest() {
        val state = _uiState.value

        val pLat = state.pickupLat.toDoubleOrNull()
        val pLng = state.pickupLng.toDoubleOrNull()
        val dLat = state.dropoffLat.toDoubleOrNull()
        val dLng = state.dropoffLng.toDoubleOrNull()

        if (pLat == null || pLat !in -90.0..90.0 || pLng == null || pLng !in -180.0..180.0) {
            _uiState.update { it.copy(errorMessage = "Invalid pickup coordinates (Lat: [-90,90], Lng: [-180,180])") }
            return
        }
        if (dLat == null || dLat !in -90.0..90.0 || dLng == null || dLng !in -180.0..180.0) {
            _uiState.update { it.copy(errorMessage = "Invalid drop-off coordinates (Lat: [-90,90], Lng: [-180,180])") }
            return
        }
        if (pLat == dLat && pLng == dLng) {
            _uiState.update { it.copy(errorMessage = "Pickup and drop-off coordinates must be different") }
            return
        }

        val draftKey = repository.getOrCreateDraftIdempotencyKey()
        _uiState.update { it.copy(isSubmitting = true, currentIdempotencyKey = draftKey, errorMessage = null) }

        viewModelScope.launch {
            val pickupDto = LocationDto(lat = pLat, lng = pLng, address = state.pickupAddress.ifBlank { null })
            val dropoffDto = LocationDto(lat = dLat, lng = dLng, address = state.dropoffAddress.ifBlank { null })

            val result = repository.createRideRequest(
                pickup = pickupDto,
                dropoff = dropoffDto,
                passengers = state.passengersCount,
                share = state.shareRide,
                fallbackChoice = state.fallbackChoice,
                retryKey = draftKey
            )

            when (result) {
                is NetworkResult.Success -> {
                    val created = result.data
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            activeRequest = created,
                            createdRequestId = created.id,
                            currentIdempotencyKey = null,
                            errorMessage = null
                        )
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = result.message
                        )
                    }
                }
                is NetworkResult.Exception -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = result.e.localizedMessage ?: "Network request failed. Retrying will reuse key."
                        )
                    }
                }
            }
        }
    }

    fun startPolling(requestId: String) {
        stopPolling()
        _uiState.update { it.copy(isPolling = true) }

        pollingJob = viewModelScope.launch {
            while (isActive) {
                fetchRequestAndGroupDetails(requestId)
                delay(5000)
            }
        }
    }

    fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
        _uiState.update { it.copy(isPolling = false) }
    }

    fun refreshRequest(requestId: String) {
        viewModelScope.launch {
            fetchRequestAndGroupDetails(requestId)
        }
    }

    private suspend fun fetchRequestAndGroupDetails(requestId: String) {
        when (val reqResult = repository.getRideRequest(requestId)) {
            is NetworkResult.Success -> {
                val req = reqResult.data
                _uiState.update { it.copy(activeRequest = req) }

                if (req.state in listOf("completed", "cancelled", "expired")) {
                    stopPolling()
                }

                if (req.group != null || req.state in listOf("grouped", "offered", "accepted", "started", "completed")) {
                    when (val grpResult = repository.getRequestGroup(requestId)) {
                        is NetworkResult.Success -> {
                            _uiState.update { it.copy(activeGroup = grpResult.data) }
                        }
                        is NetworkResult.Error -> {
                            _uiState.update { it.copy(activeGroup = null) }
                        }
                        is NetworkResult.Exception -> {}
                    }
                }
            }
            is NetworkResult.Error -> {
                _uiState.update { it.copy(errorMessage = reqResult.message) }
            }
            is NetworkResult.Exception -> {}
        }
    }

    fun cancelActiveRequest(requestId: String) {
        val req = uiState.value.activeRequest
        val currentStatus = req?.state ?: "pending"

        if (currentStatus !in listOf("pending", "grouped", "offered")) {
            _uiState.update { it.copy(errorMessage = "Request cannot be cancelled in state: $currentStatus") }
            return
        }

        _uiState.update { it.copy(isCancelling = true, errorMessage = null) }

        viewModelScope.launch {
            when (val result = repository.cancelRideRequest(requestId)) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isCancelling = false,
                            activeRequest = result.data,
                            errorMessage = null
                        )
                    }
                    stopPolling()
                    fetchRequestAndGroupDetails(requestId)
                }
                is NetworkResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isCancelling = false,
                            errorMessage = result.message
                        )
                    }
                }
                is NetworkResult.Exception -> {
                    _uiState.update {
                        it.copy(
                            isCancelling = false,
                            errorMessage = result.e.localizedMessage ?: "Cancellation failed"
                        )
                    }
                }
            }
        }
    }

    private fun fetchRequestDetails(requestId: String) {
        viewModelScope.launch {
            fetchRequestAndGroupDetails(requestId)
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopPolling()
    }

    class Factory(
        private val repository: PassengerRepository,
        private val locationRepository: LocationRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PassengerViewModel(repository, locationRepository) as T
        }
    }
}
