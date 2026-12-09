package com.aditya.rikzo.ui.driver

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aditya.rikzo.data.model.LocationDto
import com.aditya.rikzo.data.network.NetworkResult
import com.aditya.rikzo.data.network.SocketEvent
import com.aditya.rikzo.data.network.SocketManager
import com.aditya.rikzo.data.repository.DriverRepository
import com.aditya.rikzo.data.repository.TripRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class DriverViewModel(
    private val driverRepository: DriverRepository,
    private val tripRepository: TripRepository,
    private val socketManager: SocketManager? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(DriverUiState())
    val uiState: StateFlow<DriverUiState> = _uiState.asStateFlow()

    private var socketObserverJob: Job? = null
    private var offersPollingJob: Job? = null

    init {
        // ViewModel instantiation no longer auto-triggers driver APIs.
        // Polling is gated to DriverDashboardScreen lifecycle.
    }

    fun initializeDriverSession() {
        socketManager?.connect()

        socketObserverJob?.cancel()
        socketObserverJob = viewModelScope.launch {
            socketManager?.socketEvents?.collect { event ->
                if (event is SocketEvent.OfferReceived) {
                    fetchOffers()
                }
            }
        }

        startOffersPolling()
    }

    fun startOffersPolling() {
        offersPollingJob?.cancel()
        offersPollingJob = viewModelScope.launch {
            while (isActive) {
                fetchOffers()
                fetchActiveTrip()
                delay(5000)
            }
        }
    }

    fun stopOffersPolling() {
        offersPollingJob?.cancel()
        offersPollingJob = null
        socketObserverJob?.cancel()
        socketObserverJob = null
    }

    fun toggleAvailability() {
        if (_uiState.value.isAvailable) {
            // Backend rejects available -> offline transition with 409. Keep status available.
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = driverRepository.setAvailability("available")) {
                is NetworkResult.Success -> {
                    val profile = result.data
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAvailable = profile.status == "available",
                            errorMessage = null
                        )
                    }
                    if (profile.status == "available") {
                        fetchOffers()
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.message
                        )
                    }
                }
                is NetworkResult.Exception -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.e.localizedMessage ?: "Availability toggle failed"
                        )
                    }
                }
            }
        }
    }

    fun updateLocation(lat: Double, lng: Double) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(driverLocation = LocationDto(lat, lng, "${"%.4f".format(lat)}, ${"%.4f".format(lng)}"))
            }
            driverRepository.updateLocation(lat, lng)
            socketManager?.sendDriverLocation(lat, lng)
        }
    }

    fun fetchOffers() {
        viewModelScope.launch {
            when (val result = driverRepository.getOffers()) {
                is NetworkResult.Success -> {
                    _uiState.update { it.copy(offers = result.data) }
                }
                is NetworkResult.Error -> {}
                is NetworkResult.Exception -> {}
            }
        }
    }

    fun acceptOffer(offerId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = driverRepository.acceptOffer(offerId)) {
                is NetworkResult.Success -> {
                    val acceptedOffer = result.data
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                    socketManager?.joinRoom("group:${acceptedOffer.group}")
                    fetchOffers()
                }
                is NetworkResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.message
                        )
                    }
                }
                is NetworkResult.Exception -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.e.localizedMessage ?: "Failed to accept offer"
                        )
                    }
                }
            }
        }
    }

    fun rejectOffer(offerId: String) {
        viewModelScope.launch {
            when (val result = driverRepository.rejectOffer(offerId)) {
                is NetworkResult.Success -> {
                    fetchOffers()
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(errorMessage = result.message) }
                }
                is NetworkResult.Exception -> {}
            }
        }
    }

    fun triggerGroupDispatch() {
        viewModelScope.launch {
            _uiState.update { it.copy(isDispatching = true, errorMessage = null) }
            when (val result = driverRepository.triggerGroupDispatch()) {
                is NetworkResult.Success -> {
                    _uiState.update { it.copy(isDispatching = false) }
                    fetchOffers()
                }
                is NetworkResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isDispatching = false,
                            errorMessage = result.message
                        )
                    }
                }
                is NetworkResult.Exception -> {
                    _uiState.update {
                        it.copy(
                            isDispatching = false,
                            errorMessage = result.e.localizedMessage ?: "Dispatch trigger failed"
                        )
                    }
                }
            }
        }
    }

    fun fetchActiveTrip() {
        viewModelScope.launch {
            when (val result = tripRepository.getActiveTrip()) {
                is NetworkResult.Success -> {
                    _uiState.update { it.copy(activeTrip = result.data) }
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(activeTrip = null) }
                }
                is NetworkResult.Exception -> {}
            }
        }
    }

    fun startTrip(groupId: String, onStarted: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = tripRepository.startTrip(groupId)) {
                is NetworkResult.Success -> {
                    val trip = result.data
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            activeTrip = trip,
                            errorMessage = null
                        )
                    }
                    socketManager?.joinRoom("trip:${trip.id}")
                    onStarted(trip.id)
                }
                is NetworkResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.message
                        )
                    }
                }
                is NetworkResult.Exception -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.e.localizedMessage ?: "Failed to start trip"
                        )
                    }
                }
            }
        }
    }

    fun clearError() { _uiState.update { it.copy(errorMessage = null) } }

    override fun onCleared() {
        super.onCleared()
        stopOffersPolling()
        socketObserverJob?.cancel()
    }

    class Factory(
        private val driverRepository: DriverRepository,
        private val tripRepository: TripRepository,
        private val socketManager: SocketManager? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DriverViewModel(driverRepository, tripRepository, socketManager) as T
        }
    }
}
