package com.aditya.rikzo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.aditya.rikzo.data.local.TokenManager
import com.aditya.rikzo.data.network.RetrofitClient
import com.aditya.rikzo.data.network.SocketManager
import com.aditya.rikzo.data.repository.AuthRepository
import com.aditya.rikzo.data.repository.DriverRepository
import com.aditya.rikzo.data.repository.LocationRepository
import com.aditya.rikzo.data.repository.PassengerRepository
import com.aditya.rikzo.data.repository.SimulationRepository
import com.aditya.rikzo.data.repository.TripRepository
import com.aditya.rikzo.ui.auth.AuthViewModel
import com.aditya.rikzo.ui.driver.DriverViewModel
import com.aditya.rikzo.ui.navigation.RikzoNavGraph
import com.aditya.rikzo.ui.passenger.PassengerViewModel
import com.aditya.rikzo.ui.simulation.SimulationViewModel
import com.aditya.rikzo.ui.theme.RikzoTheme
import com.aditya.rikzo.ui.trip.TripViewModel

class MainActivity : ComponentActivity() {

    private lateinit var tokenManager: TokenManager
    private lateinit var authRepository: AuthRepository
    private lateinit var passengerRepository: PassengerRepository
    private lateinit var driverRepository: DriverRepository
    private lateinit var tripRepository: TripRepository
    private lateinit var simulationRepository: SimulationRepository
    private lateinit var locationRepository: LocationRepository
    private lateinit var socketManager: SocketManager

    private val authViewModel: AuthViewModel by viewModels {
        AuthViewModel.Factory(authRepository)
    }

    private val passengerViewModel: PassengerViewModel by viewModels {
        PassengerViewModel.Factory(passengerRepository, locationRepository)
    }

    private val driverViewModel: DriverViewModel by viewModels {
        DriverViewModel.Factory(driverRepository, tripRepository, socketManager)
    }

    private val tripViewModel: TripViewModel by viewModels {
        TripViewModel.Factory(tripRepository, socketManager)
    }

    private val simulationViewModel: SimulationViewModel by viewModels {
        SimulationViewModel.Factory(simulationRepository, locationRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        tokenManager = TokenManager(applicationContext)
        locationRepository = LocationRepository(applicationContext)
        socketManager = SocketManager(tokenManager)

        val apiService = RetrofitClient.create(tokenManager)
        authRepository = AuthRepository(apiService, tokenManager)
        passengerRepository = PassengerRepository(apiService, tokenManager)
        driverRepository = DriverRepository(apiService, tokenManager)
        tripRepository = TripRepository(apiService, tokenManager)
        simulationRepository = SimulationRepository(apiService, tokenManager)

        setContent {
            RikzoTheme {
                RikzoNavGraph(
                    authViewModel = authViewModel,
                    passengerViewModel = passengerViewModel,
                    driverViewModel = driverViewModel,
                    tripViewModel = tripViewModel,
                    simulationViewModel = simulationViewModel,
                    authRepository = authRepository
                )
            }
        }
    }
}
