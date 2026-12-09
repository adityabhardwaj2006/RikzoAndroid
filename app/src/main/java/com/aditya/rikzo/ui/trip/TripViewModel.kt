package com.aditya.rikzo.ui.trip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aditya.rikzo.data.model.LocationDto
import com.aditya.rikzo.data.model.TripDto
import com.aditya.rikzo.data.network.NetworkResult
import com.aditya.rikzo.data.network.SocketEvent
import com.aditya.rikzo.data.network.SocketManager
import com.aditya.rikzo.data.repository.TripRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TripViewModel(
    private val repository: TripRepository,
    private val socketManager: SocketManager? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(TripUiState())
    val uiState: StateFlow<TripUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null
    private var socketJob: Job? = null

    fun initializeTripTracking(tripId: String, isDriver: Boolean = false) {
        socketManager?.connect()
        socketManager?.joinRoom("trip:$tripId")

        listenToSocketEvents()
        startPolling(tripId, isDriver)
    }

    private fun listenToSocketEvents() {
        if (socketManager == null) return
        socketJob?.cancel()
        socketJob = viewModelScope.launch {
            socketManager.socketEvents.collect { event ->
                when (event) {
                    is SocketEvent.TripUpdated -> {
                        _uiState.update { current ->
                            val updatedTrip = current.trip?.copy(
                                state = event.status,
                                distanceTravelledKm = event.distanceTravelledKm ?: current.trip.distanceTravelledKm,
                                remainingDistanceKm = event.remainingDistanceKm ?: current.trip.remainingDistanceKm,
                                lastLocation = event.lastLocation ?: current.trip.lastLocation
                            )
                            current.copy(
                                trip = updatedTrip,
                                driverLocation = event.lastLocation ?: current.driverLocation,
                                waypoints = updatedTrip?.waypoints ?: current.waypoints,
                                calculatedFare = calculateFare(updatedTrip)
                            )
                        }
                    }
                    is SocketEvent.DriverLocationUpdate -> {
                        val newLoc = LocationDto(event.lat, event.lng)
                        _uiState.update { current ->
                            val updatedTrip = current.trip?.copy(lastLocation = newLoc)
                            current.copy(
                                driverLocation = newLoc,
                                trip = updatedTrip
                            )
                        }
                    }
                    is SocketEvent.TripCompleted -> {
                        _uiState.update { it.copy(isTripCompleted = true) }
                    }
                    else -> {}
                }
            }
        }
    }

    fun startPolling(tripId: String, isDriver: Boolean = false) {
        stopPolling()
        _uiState.update { it.copy(isPolling = true) }

        pollingJob = viewModelScope.launch {
            while (isActive) {
                fetchTripDetails(tripId, isDriver)
                delay(3000)
            }
        }
    }

    fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
        _uiState.update { it.copy(isPolling = false) }
    }

    private suspend fun fetchTripDetails(tripId: String, isDriver: Boolean) {
        val result = if (isDriver) repository.getActiveTrip() else repository.getPassengerTrip(tripId)

        when (result) {
            is NetworkResult.Success -> {
                val trip = result.data
                val fare = calculateFare(trip)

                _uiState.update {
                    it.copy(
                        trip = trip,
                        driverLocation = trip.lastLocation ?: trip.startLocation ?: it.driverLocation,
                        waypoints = trip.waypoints ?: emptyList(),
                        calculatedFare = fare,
                        isTripCompleted = (trip.state == "completed")
                    )
                }

                if (trip.state in listOf("completed", "cancelled")) {
                    stopPolling()
                }
            }
            is NetworkResult.Error -> {
                _uiState.update { it.copy(errorMessage = result.message) }
            }
            is NetworkResult.Exception -> {}
        }
    }

    fun completeTrip(tripId: String) {
        _uiState.update { it.copy(isCompleting = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = repository.completeTrip(tripId)) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isCompleting = false,
                            trip = result.data,
                            calculatedFare = calculateFare(result.data),
                            isTripCompleted = true
                        )
                    }
                    stopPolling()
                }
                is NetworkResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isCompleting = false,
                            errorMessage = result.message
                        )
                    }
                }
                is NetworkResult.Exception -> {
                    _uiState.update {
                        it.copy(
                            isCompleting = false,
                            errorMessage = result.e.localizedMessage ?: "Completion failed"
                        )
                    }
                }
            }
        }
    }

    fun cancelTrip(tripId: String, reason: String = "driver_cancelled") {
        viewModelScope.launch {
            when (val result = repository.cancelTrip(tripId, reason)) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            trip = result.data,
                            errorMessage = "Trip cancelled: $reason"
                        )
                    }
                    stopPolling()
                }
                is NetworkResult.Error -> {
                    _uiState.update { it.copy(errorMessage = result.message) }
                }
                is NetworkResult.Exception -> {}
            }
        }
    }

    private fun calculateFare(trip: TripDto?): Double {
        val summaryFare = trip?.fareSummary?.totalFare
        if (summaryFare != null && summaryFare > 0) {
            return summaryFare
        }
        val distanceKm = trip?.distanceTravelledKm ?: trip?.totalDistanceKm ?: 1.5
        val baseFare = 20.0
        val perKmRate = 10.0
        val rawFare = baseFare + (distanceKm * perKmRate)
        return rawFare.coerceAtLeast(20.0)
    }

    fun clearError() { _uiState.update { it.copy(errorMessage = null) } }

    override fun onCleared() {
        super.onCleared()
        stopPolling()
        socketJob?.cancel()
    }

    class Factory(
        private val repository: TripRepository,
        private val socketManager: SocketManager? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TripViewModel(repository, socketManager) as T
        }
    }
}
