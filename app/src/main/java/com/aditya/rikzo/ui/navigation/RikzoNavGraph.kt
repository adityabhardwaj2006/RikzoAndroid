package com.aditya.rikzo.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aditya.rikzo.data.repository.AuthRepository
import com.aditya.rikzo.ui.auth.AuthScreen
import com.aditya.rikzo.ui.auth.AuthViewModel
import com.aditya.rikzo.ui.dashboard.PassengerDashboardScreen
import com.aditya.rikzo.ui.driver.DriverDashboardScreen
import com.aditya.rikzo.ui.driver.DriverViewModel
import com.aditya.rikzo.ui.passenger.CreateRequestScreen
import com.aditya.rikzo.ui.passenger.LocationPickerScreen
import com.aditya.rikzo.ui.passenger.PassengerViewModel
import com.aditya.rikzo.ui.passenger.RequestStatusScreen
import com.aditya.rikzo.ui.simulation.SimulationScreen
import com.aditya.rikzo.ui.simulation.SimulationViewModel
import com.aditya.rikzo.ui.trip.LiveTripScreen
import com.aditya.rikzo.ui.trip.TripCompletedScreen
import com.aditya.rikzo.ui.trip.TripViewModel

sealed class Screen(val route: String) {
    object Auth : Screen("auth")
    object PassengerDashboard : Screen("passenger_dashboard")
    object CreateRequest : Screen("create_request")
    object Simulation : Screen("simulation")
    object LocationPicker : Screen("location_picker/{selectionMode}") {
        fun createRoute(selectionMode: String) = "location_picker/$selectionMode"
    }
    object RequestStatus : Screen("request_status/{requestId}") {
        fun createRoute(requestId: String) = "request_status/$requestId"
    }
    object DriverDashboard : Screen("driver_dashboard")
    object LiveTrip : Screen("live_trip/{tripId}?isDriver={isDriver}") {
        fun createRoute(tripId: String, isDriver: Boolean = false) = "live_trip/$tripId?isDriver=$isDriver"
    }
    object TripCompleted : Screen("trip_completed/{tripId}") {
        fun createRoute(tripId: String) = "trip_completed/$tripId"
    }
}

@Composable
fun RikzoNavGraph(
    authViewModel: AuthViewModel,
    passengerViewModel: PassengerViewModel,
    driverViewModel: DriverViewModel,
    tripViewModel: TripViewModel,
    simulationViewModel: SimulationViewModel,
    authRepository: AuthRepository,
    navController: NavHostController = rememberNavController()
) {
    val uiState by authViewModel.uiState.collectAsState()

    val initialRoute = when {
        authRepository.isLoggedIn() -> {
            val user = authRepository.getCurrentUser()
            if (user?.role == "driver") Screen.DriverDashboard.route else Screen.PassengerDashboard.route
        }
        else -> Screen.Auth.route
    }

    NavHost(
        navController = navController,
        startDestination = initialRoute
    ) {
        composable(Screen.Auth.route) {
            AuthScreen(
                viewModel = authViewModel,
                onAuthSuccess = { user ->
                    val destination = if (user.role == "driver") {
                        Screen.DriverDashboard.route
                    } else {
                        Screen.PassengerDashboard.route
                    }
                    navController.navigate(destination) {
                        popUpTo(Screen.Auth.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.PassengerDashboard.route) {
            PassengerDashboardScreen(
                user = uiState.currentUser ?: authRepository.getCurrentUser(),
                viewModel = passengerViewModel,
                onNavigateToCreateRequest = {
                    navController.navigate(Screen.CreateRequest.route)
                },
                onNavigateToSimulation = {
                    navController.navigate(Screen.Simulation.route)
                },
                onNavigateToStatusScreen = { requestId ->
                    navController.navigate(Screen.RequestStatus.createRoute(requestId))
                },
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Screen.Auth.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Simulation.route) {
            SimulationScreen(
                viewModel = simulationViewModel,
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.CreateRequest.route) {
            CreateRequestScreen(
                viewModel = passengerViewModel,
                onOpenMapPicker = { mode ->
                    navController.navigate(Screen.LocationPicker.createRoute(mode))
                },
                onNavigateToStatus = { requestId ->
                    navController.navigate(Screen.RequestStatus.createRoute(requestId)) {
                        popUpTo(Screen.CreateRequest.route) { inclusive = true }
                    }
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.LocationPicker.route,
            arguments = listOf(navArgument("selectionMode") { type = NavType.StringType })
        ) { backStackEntry ->
            val selectionMode = backStackEntry.arguments?.getString("selectionMode") ?: "pickup"
            LocationPickerScreen(
                selectionMode = selectionMode,
                viewModel = passengerViewModel,
                onLocationConfirmed = {
                    navController.popBackStack()
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.RequestStatus.route,
            arguments = listOf(navArgument("requestId") { type = NavType.StringType })
        ) { backStackEntry ->
            val requestId = backStackEntry.arguments?.getString("requestId") ?: ""
            RequestStatusScreen(
                requestId = requestId,
                viewModel = passengerViewModel,
                onNavigateToLiveTrip = { tripId ->
                    navController.navigate(Screen.LiveTrip.createRoute(tripId, isDriver = false))
                },
                onBack = {
                    navController.navigate(Screen.PassengerDashboard.route) {
                        popUpTo(Screen.PassengerDashboard.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.DriverDashboard.route) {
            DriverDashboardScreen(
                user = uiState.currentUser ?: authRepository.getCurrentUser(),
                viewModel = driverViewModel,
                onNavigateToLiveTrip = { tripId ->
                    navController.navigate(Screen.LiveTrip.createRoute(tripId, isDriver = true))
                },
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Screen.Auth.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.LiveTrip.route,
            arguments = listOf(
                navArgument("tripId") { type = NavType.StringType },
                navArgument("isDriver") { type = NavType.BoolType; defaultValue = false }
            )
        ) { backStackEntry ->
            val tripId = backStackEntry.arguments?.getString("tripId") ?: ""
            val isDriver = backStackEntry.arguments?.getBoolean("isDriver") ?: false
            LiveTripScreen(
                tripId = tripId,
                isDriver = isDriver,
                viewModel = tripViewModel,
                onTripCompleted = { completedTripId ->
                    navController.navigate(Screen.TripCompleted.createRoute(completedTripId)) {
                        popUpTo(Screen.LiveTrip.route) { inclusive = true }
                    }
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.TripCompleted.route,
            arguments = listOf(navArgument("tripId") { type = NavType.StringType })
        ) { backStackEntry ->
            val tripId = backStackEntry.arguments?.getString("tripId") ?: ""
            TripCompletedScreen(
                tripId = tripId,
                viewModel = tripViewModel,
                onBackToHome = {
                    val destination = if (authRepository.getCurrentUser()?.role == "driver") {
                        Screen.DriverDashboard.route
                    } else {
                        Screen.PassengerDashboard.route
                    }
                    navController.navigate(destination) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}
