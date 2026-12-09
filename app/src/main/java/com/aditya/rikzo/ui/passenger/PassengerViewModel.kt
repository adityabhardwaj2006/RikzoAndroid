package com.aditya.rikzo.ui.passenger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aditya.rikzo.data.model.LocationDto
import com.aditya.rikzo.data.model.RideRequestDto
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
        initDefaultDeviceLocation()
    }

    private fun checkApiKey() {
        val configured = locationRepository?.isApiKeyConfigured() ?: false
        _uiState.update { it.copy(isApiKeyConfigured = configured) }
    }

    private fun initDefaultDeviceLocation() {
        fetchCurrentDeviceLocation { loc ->
            selectPickupLocation(loc)
        }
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
    fun onPromoCodeChange(promo: String) { _uiState.update { it.copy(promoCodeInput = promo) } }

    fun toggleInputMode(isMapMode: Boolean) {
        _uiState.update { it.copy(isMapMode = isMapMode) }
    }

    fun selectPreset(pickupLat: String, pickupLng: String, pickupAddr: String, dropoffLat: String, dropoffLng: String, dropoffAddr: String) {
        val pLat = pickupLat.toDoubleOrNull() ?: 28.6180
        val pLng = pickupLng.toDoubleOrNull() ?: 77.0340
        selectPickupLocation(LocationDto(pLat, pLng, pickupAddr))

        val dLat = dropoffLat.toDoubleOrNull() ?: 28.6139
        val dLng = dropoffLng.toDoubleOrNull() ?: 77.2090
        selectDropoffLocation(LocationDto(dLat, dLng, dropoffAddr))
    }

    fun selectPickupLocation(location: LocationDto) {
        val drivers = listOf(
            LocationDto(location.lat + 0.003, location.lng + 0.002, "Nearby E-Rickshaw 1"),
            LocationDto(location.lat - 0.004, location.lng - 0.003, "Nearby E-Rickshaw 2"),
            LocationDto(location.lat + 0.002, location.lng - 0.004, "Nearby E-Rickshaw 3")
        )
        val pool = listOf(
            LocationDto(location.lat + 0.001, location.lng + 0.001, "Shared Rider Pickup 1"),
            LocationDto(location.lat - 0.002, location.lng + 0.003, "Shared Rider Pickup 2")
        )

        _uiState.update {
            it.copy(
                pickupLat = location.lat.toString(),
                pickupLng = location.lng.toString(),
                pickupAddress = location.address ?: "${location.lat}, ${location.lng}",
                nearbyDrivers = drivers,
                poolRiders = pool,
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

    fun onPickupSearchQueryChange(query: String) {
        _uiState.update { it.copy(pickupSearchQuery = query, errorMessage = null) }
        if (query.isBlank()) {
            _uiState.update { it.copy(pickupSearchResults = emptyList(), isPickupSearching = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isPickupSearching = true) }
            val results = locationRepository?.searchLocations(query) ?: emptyList()
            _uiState.update { it.copy(pickupSearchResults = results, isPickupSearching = false) }
        }
    }

    fun selectPickupSearchLocation(location: LocationDto) {
        selectPickupLocation(location)
        _uiState.update {
            it.copy(
                pickupSearchQuery = "",
                pickupSearchResults = emptyList(),
                isPickupSearching = false
            )
        }
    }

    fun clearPickupSearch() {
        _uiState.update { it.copy(pickupSearchQuery = "", pickupSearchResults = emptyList(), isPickupSearching = false) }
    }

    fun onDropoffSearchQueryChange(query: String) {
        _uiState.update { it.copy(dropoffSearchQuery = query, errorMessage = null) }
        if (query.isBlank()) {
            _uiState.update { it.copy(dropoffSearchResults = emptyList(), isDropoffSearching = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isDropoffSearching = true) }
            val results = locationRepository?.searchLocations(query) ?: emptyList()
            _uiState.update { it.copy(dropoffSearchResults = results, isDropoffSearching = false) }
        }
    }

    fun selectDropoffSearchLocation(location: LocationDto) {
        selectDropoffLocation(location)
        _uiState.update {
            it.copy(
                dropoffLat = location.lat.toString(),
                dropoffLng = location.lng.toString(),
                dropoffAddress = location.address ?: "${location.lat}, ${location.lng}",
                dropoffSearchQuery = "",
                dropoffSearchResults = emptyList(),
                isDropoffSearching = false
            )
        }
    }

    fun clearDropoffSearch() {
        _uiState.update { it.copy(dropoffSearchQuery = "", dropoffSearchResults = emptyList(), isDropoffSearching = false) }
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
            _uiState.update { it.copy(errorMessage = "Please select a valid pickup location (Lat: [-90,90], Lng: [-180,180])") }
            return
        }
        if (dLat == null || dLat !in -90.0..90.0 || dLng == null || dLng !in -180.0..180.0) {
            _uiState.update { it.copy(errorMessage = "Please select a valid destination (Lat: [-90,90], Lng: [-180,180])") }
            return
        }
        if (pLat == dLat && pLng == dLng) {
            _uiState.update { it.copy(errorMessage = "Pickup and destination coordinates cannot be identical") }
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
                promoCode = state.promoCodeInput.ifBlank { null },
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
        if (_uiState.value.activeRequest?.id != requestId) {
            _uiState.update {
                it.copy(
                    activeRequest = null,
                    activeGroup = null,
                    matchingStatus = null,
                    errorMessage = null
                )
            }
        }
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

    fun triggerFastDispatch(requestId: String) {
        viewModelScope.launch {
            repository.triggerGroupDispatch()
            fetchRequestAndGroupDetails(requestId)
        }
    }

    private suspend fun fetchRequestAndGroupDetails(requestId: String) {
        var updatedReq: RideRequestDto? = null

        when (val reqResult = repository.getRideRequest(requestId)) {
            is NetworkResult.Success -> {
                val req = reqResult.data
                updatedReq = req
                _uiState.update { it.copy(activeRequest = req, errorMessage = null) }

                if (req.state in listOf("completed", "cancelled", "expired")) {
                    stopPolling()
                }

                if (req.group != null || req.state in listOf("grouped", "offered", "accepted", "started", "completed")) {
                    when (val grpResult = repository.getRequestGroup(requestId)) {
                        is NetworkResult.Success -> {
                            _uiState.update { it.copy(activeGroup = grpResult.data) }
                        }
                        is NetworkResult.Error -> {}
                        is NetworkResult.Exception -> {}
                    }
                }
            }
            is NetworkResult.Error -> {
                _uiState.update { it.copy(errorMessage = reqResult.message) }
            }
            is NetworkResult.Exception -> {
                _uiState.update { it.copy(errorMessage = reqResult.e.localizedMessage ?: "Failed to query request status") }
            }
        }

        // Fetch Matching Status for Truthful Progress
        when (val matchingResult = repository.getRequestMatchingStatus(requestId)) {
            is NetworkResult.Success -> {
                var matching = matchingResult.data
                if (updatedReq?.state == "grouped" && matching.phase == "searching_for_group") {
                    matching = matching.copy(phase = "group_formed")
                } else if (updatedReq?.state in listOf("accepted", "started") && matching.phase != "trip_in_progress") {
                    matching = matching.copy(phase = "trip_in_progress")
                }
                _uiState.update { it.copy(matchingStatus = matching) }

                if (matching.phase in listOf("completed", "cancelled", "expired")) {
                    stopPolling()
                }
            }
            is NetworkResult.Error -> {
                if (_uiState.value.errorMessage == null) {
                    _uiState.update { it.copy(errorMessage = matchingResult.message) }
                }
            }
            is NetworkResult.Exception -> {
                if (_uiState.value.errorMessage == null) {
                    _uiState.update { it.copy(errorMessage = matchingResult.e.localizedMessage ?: "Failed to query matching status") }
                }
            }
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
