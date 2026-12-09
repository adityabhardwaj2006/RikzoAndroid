package com.aditya.rikzo.ui.simulation

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState

@Composable
fun SimulationScreen(
    viewModel: SimulationViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    // Location Permission Launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        viewModel.onPermissionResult(fineGranted || coarseGranted)
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    val userLoc = uiState.userLocation
    val defaultLat = userLoc?.lat ?: 28.6180
    val defaultLng = userLoc?.lng ?: 77.0340

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(defaultLat, defaultLng), 14f)
    }

    val simData = uiState.simulationData
    val drivers = simData?.drivers ?: emptyList()
    val passengers = simData?.passengers ?: emptyList()
    val routes = simData?.routes ?: emptyList()
    val assignments = simData?.assignments ?: emptyList()
    val stats = simData?.stats

    val selectedDriver = uiState.selectedDriver
    val selectedPassenger = uiState.selectedPassenger
    val selectedRoute = uiState.selectedRoute

    // Camera Auto-fit Bounds when simulation loads
    LaunchedEffect(simData, uiState.shouldFitCameraBounds) {
        if (uiState.shouldFitCameraBounds && simData != null) {
            try {
                val builder = LatLngBounds.builder()
                var hasPoints = false

                userLoc?.let {
                    builder.include(LatLng(it.lat, it.lng))
                    hasPoints = true
                }
                drivers.forEach { d ->
                    if (d.lat != 0.0 && d.lng != 0.0) {
                        builder.include(LatLng(d.lat, d.lng))
                        hasPoints = true
                    }
                }
                passengers.forEach { p ->
                    builder.include(LatLng(p.pickup.lat, p.pickup.lng))
                    builder.include(LatLng(p.destination.lat, p.destination.lng))
                    hasPoints = true
                }
                routes.forEach { r ->
                    r.coordinates.forEach { coord ->
                        builder.include(LatLng(coord.lat, coord.lng))
                        hasPoints = true
                    }
                }

                if (hasPoints) {
                    cameraPositionState.animate(
                        CameraUpdateFactory.newLatLngBounds(builder.build(), 100)
                    )
                }
            } catch (e: Exception) {
                // Fallback
            }
            viewModel.consumeCameraBoundsFlag()
        }
    }

    Scaffold(
        topBar = {
            Surface(
                color = Color(0xFF1E1E1E),
                tonalElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = onBack) {
                            Text("← Back", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }

                        Text(
                            text = "Rikzo Simulation Engine 🧪",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        IconButton(onClick = { viewModel.refreshSimulation() }) {
                            Text("🔄", fontSize = 18.sp)
                        }
                    }

                    // Search Input Bar
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = { viewModel.onSearchQueryChange(it) },
                        placeholder = { Text("Search location, place or landmark...", fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    )

                    // Delhi Presets Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SuggestionChip(
                            onClick = {
                                viewModel.selectDelhiPreset("Connaught Place")
                                cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(28.6139, 77.2090), 14f)
                            },
                            label = { Text("📍 CP Delhi", fontSize = 11.sp, color = Color.White) },
                            colors = SuggestionChipDefaults.suggestionChipColors(containerColor = Color(0xFF282828))
                        )

                        SuggestionChip(
                            onClick = {
                                viewModel.selectDelhiPreset("Mandi House")
                                cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(28.6250, 77.2340), 14f)
                            },
                            label = { Text("📍 Mandi House", fontSize = 11.sp, color = Color.White) },
                            colors = SuggestionChipDefaults.suggestionChipColors(containerColor = Color(0xFF282828))
                        )

                        SuggestionChip(
                            onClick = {
                                viewModel.selectDelhiPreset("Mohan Garden")
                                cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(28.6180, 77.0340), 14f)
                            },
                            label = { Text("📍 Mohan Garden", fontSize = 11.sp, color = Color.White) },
                            colors = SuggestionChipDefaults.suggestionChipColors(containerColor = Color(0xFF282828))
                        )
                    }

                    // Search suggestion list
                    if (uiState.searchResults.isNotEmpty()) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF282828))
                        ) {
                            LazyColumn(modifier = Modifier.heightIn(max = 160.dp)) {
                                items(uiState.searchResults) { loc ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.selectSearchLocation(loc)
                                                cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(loc.lat, loc.lng), 15f)
                                            }
                                            .padding(12.dp)
                                    ) {
                                        Text("📍 ${loc.address}", fontSize = 13.sp, color = Color.White)
                                    }
                                    HorizontalDivider(color = Color.Gray.copy(alpha = 0.3f))
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Interactive Map
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState
            ) {
                // User Location Blue Pin 🔵
                userLoc?.let { u ->
                    Marker(
                        state = rememberMarkerState(position = LatLng(u.lat, u.lng)),
                        title = "Simulation Center 🔵",
                        snippet = u.address ?: "${u.lat}, ${u.lng}"
                    )
                }

                // Render Simulation Map Entities ONLY if active simulation data exists
                if (simData != null) {
                    // Render Multi-Route Polylines with Distinguishable Colors
                    routes.forEach { route ->
                        val polylinePoints = route.coordinates.map { LatLng(it.lat, it.lng) }
                        if (polylinePoints.size >= 2) {
                            val isSelected = selectedRoute?.id == route.id
                            val polylineColor = when {
                                isSelected -> Color(0xFFFF5722) // Coral for selected route
                                route.driverId.isNotBlank() -> Color(0xFF1A73E8) // Electric Blue for driver route
                                else -> Color(0xFF00C853) // Emerald Green for group route
                            }
                            val strokeWidth = if (isSelected) 18f else 12f

                            Polyline(
                                points = polylinePoints,
                                color = polylineColor,
                                width = strokeWidth
                            )
                        }

                        // Render Route Stops 📍
                        route.stops.forEach { stop ->
                            val stopIcon = if (stop.type == "pickup") "🟢" else "🎯"
                            Marker(
                                state = rememberMarkerState(position = LatLng(stop.location.lat, stop.location.lng)),
                                title = "Stop ${stop.type.uppercase()} $stopIcon",
                                snippet = "Passenger: ${stop.passengerId}"
                            )
                        }
                    }

                    // Clickable Driver Markers 🛺
                    drivers.forEach { driver ->
                        if (driver.lat != 0.0 && driver.lng != 0.0) {
                            Marker(
                                state = rememberMarkerState(position = LatLng(driver.lat, driver.lng)),
                                title = "Driver ${driver.name ?: driver.id} 🛺",
                                snippet = "Status: ${driver.status.uppercase()} • Cap: ${driver.capacity}",
                                onClick = {
                                    viewModel.selectDriver(driver)
                                    true
                                }
                            )
                        }
                    }

                    // Clickable Passenger Pickup 🟢 & Destination 🎯 Markers
                    passengers.forEach { passenger ->
                        Marker(
                            state = rememberMarkerState(position = LatLng(passenger.pickup.lat, passenger.pickup.lng)),
                            title = "Rider ${passenger.name ?: passenger.id} Pickup 🟢",
                            snippet = passenger.pickup.address ?: "Pickup Point",
                            onClick = {
                                viewModel.selectPassenger(passenger)
                                true
                            }
                        )

                        Marker(
                            state = rememberMarkerState(position = LatLng(passenger.destination.lat, passenger.destination.lng)),
                            title = "Rider ${passenger.name ?: passenger.id} Destination 🎯",
                            snippet = passenger.destination.address ?: "Drop-off Location",
                            onClick = {
                                viewModel.selectPassenger(passenger)
                                true
                            }
                        )
                    }
                }
            }

            // Floating Controls Bar
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (simData != null) {
                            viewModel.restartSimulation()
                        } else {
                            viewModel.startSimulation()
                        }
                    },
                    enabled = !uiState.isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(if (simData != null) "⚡ Restart Simulation" else "🚀 Start Simulation", fontWeight = FontWeight.Bold)
                    }
                }

                if (simData != null) {
                    OutlinedButton(
                        onClick = { viewModel.clearSimulation() },
                        enabled = !uiState.isLoading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Clear Map", fontWeight = FontWeight.Bold)
                    }
                }

                IconButton(
                    onClick = { viewModel.useCurrentLocation() },
                    modifier = Modifier
                        .size(48.dp)
                        .background(Color(0xFF1E1E1E), shape = RoundedCornerShape(12.dp))
                ) {
                    Text("🎯", fontSize = 18.sp)
                }
            }

            // Error Banner
            uiState.errorMessage?.let { error ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(top = 110.dp, start = 16.dp, end = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = error,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { viewModel.clearError() }) {
                                Text("❌", fontSize = 12.sp)
                            }
                        }

                        // Quick 1-tap Delhi Preset buttons when OSM bounding error occurs
                        Row(
                            modifier = Modifier.padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = {
                                    viewModel.selectDelhiPreset("Connaught Place")
                                    cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(28.6139, 77.2090), 14f)
                                    viewModel.startSimulation()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("📍 CP Delhi", fontSize = 11.sp, color = Color.White)
                            }

                            Button(
                                onClick = {
                                    viewModel.selectDelhiPreset("Mohan Garden")
                                    cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(28.6180, 77.0340), 14f)
                                    viewModel.startSimulation()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("📍 Mohan Garden", fontSize = 11.sp, color = Color.White)
                            }
                        }
                    }
                }
            }

            // Bottom Dashboard & Details Card Sheet
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Selected Location Confirmation
                    userLoc?.let { u ->
                        Text("📍 Center: ${u.address ?: "${"%.4f".format(u.lat)}, ${"%.4f".format(u.lng)}"}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(bottom = 10.dp))
                    }

                    // Selected Entity Details Card (if driver/passenger clicked or route selected)
                    AnimatedVisibility(visible = selectedDriver != null || selectedPassenger != null || selectedRoute != null) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF282828))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = when {
                                            selectedDriver != null -> "🛺 Driver Entity Details"
                                            selectedPassenger != null -> "👤 Passenger Entity Details"
                                            else -> "🗺️ Route Details"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(onClick = { viewModel.clearSelectedEntity() }, modifier = Modifier.size(24.dp)) {
                                        Text("❌", fontSize = 12.sp)
                                    }
                                }

                                selectedDriver?.let { driver ->
                                    Text("Driver ID: ${driver.id}", fontSize = 13.sp, color = Color.White)
                                    Text("Name: ${driver.name ?: "Simulated Driver"}", fontSize = 12.sp, color = Color.Gray)
                                    Text("Status: ${driver.status.uppercase()}", fontSize = 12.sp, color = Color.Gray)
                                    Text("Capacity: ${driver.capacity} Seats", fontSize = 12.sp, color = Color.Gray)
                                }

                                selectedPassenger?.let { passenger ->
                                    Text("Passenger ID: ${passenger.id}", fontSize = 13.sp, color = Color.White)
                                    Text("Name: ${passenger.name ?: "Simulated Passenger"}", fontSize = 12.sp, color = Color.Gray)
                                    Text("Status: ${passenger.requestStatus.uppercase()}", fontSize = 12.sp, color = Color.Gray)
                                    Text("Passengers: ${passenger.passengerCount} Rider(s)", fontSize = 12.sp, color = Color.Gray)
                                    Text("Pickup: ${passenger.pickup.address ?: "${passenger.pickup.lat}, ${passenger.pickup.lng}"}", fontSize = 12.sp, color = Color.Gray)
                                    Text("Destination: ${passenger.destination.address ?: "${passenger.destination.lat}, ${passenger.destination.lng}"}", fontSize = 12.sp, color = Color.Gray)
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                selectedRoute?.let { route ->
                                    if (route.coordinates.size >= 2) {
                                        Text("Route ID: ${route.id}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                        Text(
                                            "Distance: ${"%.2f".format(route.distanceKm)} km • ETA: ${String.format("%.1f", route.etaSec / 60.0)} mins • Points: ${route.coordinates.size}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    } else {
                                        Text("⚠️ No route available (empty coordinates)", fontSize = 12.sp, color = Color(0xFFFFB74D))
                                    }
                                } ?: run {
                                    Text("⚠️ No route available for this assignment", fontSize = 12.sp, color = Color(0xFFFFB74D))
                                }
                            }
                        }
                    }

                    // Simulation Metrics Dashboard
                    Text("Simulation Metrics Dashboard", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Total Drivers", fontSize = 11.sp, color = Color.Gray)
                            Text("🛺 ${stats?.totalDrivers ?: drivers.size}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                        }

                        Column {
                            Text("Available", fontSize = 11.sp, color = Color.Gray)
                            Text("🟢 ${stats?.availableDrivers ?: drivers.count { it.status == "available" }}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                        }

                        Column {
                            Text("Passengers", fontSize = 11.sp, color = Color.Gray)
                            Text("👥 ${stats?.totalPassengers ?: passengers.size}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                        }

                        Column {
                            Text("Matched", fontSize = 11.sp, color = Color.Gray)
                            Text("🧩 ${stats?.matchedPassengers ?: passengers.count { it.requestStatus != "unmatched" }}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    if (assignments.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Active Assignments: ${assignments.size} • Active Groups: ${stats?.activeGroups ?: assignments.size}", fontSize = 12.sp, color = Color.Gray)
                    }
                }
            }
        }
    }
}
