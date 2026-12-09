package com.aditya.rikzo.ui.trip

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
fun LiveTripScreen(
    tripId: String,
    isDriver: Boolean = false,
    viewModel: TripViewModel,
    onTripCompleted: (String) -> Unit,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val trip = uiState.trip
    val driverLoc = uiState.driverLocation
    val waypoints = uiState.waypoints

    DisposableEffect(tripId) {
        viewModel.initializeTripTracking(tripId, isDriver)
        onDispose {
            viewModel.stopPolling()
        }
    }

    LaunchedEffect(uiState.isTripCompleted) {
        if (uiState.isTripCompleted) {
            onTripCompleted(tripId)
        }
    }

    val defaultLat = driverLoc?.lat ?: waypoints.firstOrNull()?.lat ?: 28.6180
    val defaultLng = driverLoc?.lng ?: waypoints.firstOrNull()?.lng ?: 77.0340

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(defaultLat, defaultLng), 15f)
    }

    val driverMarkerState = rememberMarkerState(position = LatLng(defaultLat, defaultLng))

    LaunchedEffect(driverLoc) {
        if (driverLoc != null) {
            driverMarkerState.position = LatLng(driverLoc.lat, driverLoc.lng)
        }
    }

    // Route Points constructed 100% from MongoDB document: startLocation + waypoints
    val routePoints = remember(trip?.startLocation, waypoints) {
        val points = mutableListOf<LatLng>()

        // 1. Driver Start Location
        trip?.startLocation?.let {
            points.add(LatLng(it.lat, it.lng))
        }

        // 2. All Waypoints from MongoDB
        waypoints.forEach { wp ->
            val pt = LatLng(wp.lat, wp.lng)
            if (points.isEmpty() || points.last() != pt) {
                points.add(pt)
            }
        }

        points
    }

    // Auto-fit camera viewport to show full route bounds
    LaunchedEffect(routePoints) {
        if (routePoints.size >= 2) {
            try {
                val builder = LatLngBounds.builder()
                routePoints.forEach { builder.include(it) }
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngBounds(builder.build(), 120)
                )
            } catch (e: Exception) {
                // Fallback camera position
            }
        }
    }

    val pickupWp = waypoints.firstOrNull()
    val dropoffWp = if (waypoints.size >= 2) waypoints.last() else null
    val intermediateWps = if (waypoints.size > 2) waypoints.subList(1, waypoints.size - 1) else emptyList()

    Scaffold(
        topBar = {
            Surface(
                color = Color(0xFF1E1E1E),
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onBack) {
                        Text("← Back", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }

                    Text(
                        text = "Live E-Rickshaw Trip 🛺",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    IconButton(onClick = { viewModel.startPolling(tripId, isDriver) }) {
                        Text("🔄", fontSize = 18.sp)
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
            // Live Interactive Google Map with Route Polyline & Waypoint Markers
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState
            ) {
                // Bright Electric Blue Active Route Polyline from MongoDB waypoints
                if (routePoints.size >= 2) {
                    Polyline(
                        points = routePoints,
                        color = Color(0xFF1A73E8), // Electric Blue
                        width = 14f
                    )
                }

                // Driver Location Marker
                if (driverLoc != null) {
                    Marker(
                        state = driverMarkerState,
                        title = "Driver Ramesh 🛺",
                        snippet = "E-Rickshaw (CAB-1234)"
                    )
                }

                // Pickup Location Marker (First Waypoint in MongoDB)
                if (pickupWp != null) {
                    Marker(
                        state = rememberMarkerState(position = LatLng(pickupWp.lat, pickupWp.lng)),
                        title = "Passenger Pickup Point 🟢",
                        snippet = pickupWp.address ?: "Pickup Point"
                    )
                }

                // Drop-off Destination Marker (Last Waypoint in MongoDB)
                if (dropoffWp != null) {
                    Marker(
                        state = rememberMarkerState(position = LatLng(dropoffWp.lat, dropoffWp.lng)),
                        title = "Destination 🎯",
                        snippet = dropoffWp.address ?: "Drop-off Location"
                    )
                }

                // Intermediate Stop Markers
                intermediateWps.forEachIndexed { index, wp ->
                    Marker(
                        state = rememberMarkerState(position = LatLng(wp.lat, wp.lng)),
                        title = "WayPoint Stop #${index + 2} 📍",
                        snippet = wp.address ?: "Route Waypoint"
                    )
                }
            }

            // Top Status & Polling Indicator Banner
            Surface(
                color = Color(0xFF1E1E1E).copy(alpha = 0.9f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Trip Status: ${trip?.state?.uppercase() ?: "IN_PROGRESS"}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = if (uiState.isPolling) "🟢 Live Stream" else "⏸️ Paused",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }

            // Error Banner
            uiState.errorMessage?.let { error ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(top = 64.dp, start = 16.dp, end = 16.dp)
                ) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Bottom Allotted Driver & Trip Metrics Sheet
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
                    // Allotted Driver Details
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("🛺", fontSize = 22.sp)
                                }
                            }

                            Column(modifier = Modifier.padding(start = 12.dp)) {
                                Text("Ramesh Kumar (Driver)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                                Text("Vehicle: CAB-1234 • 4.8 ★", fontSize = 12.sp, color = Color.Gray)
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF282828),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("📞", fontSize = 16.sp)
                            }
                        }
                    }

                    HorizontalDivider(
                        color = Color.Gray.copy(alpha = 0.2f),
                        modifier = Modifier.padding(vertical = 16.dp)
                    )

                    // Live Metrics Grid (Speed, Distance, Fare from MongoDB Trip)
                    val totalKm = trip?.totalDistanceKm ?: 0.0
                    val travelledKm = trip?.distanceTravelledKm ?: 0.0
                    val remainingKm = (totalKm - travelledKm).coerceAtLeast(0.0)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Speed", fontSize = 11.sp, color = Color.Gray)
                            Text("${"%.1f".format(trip?.speedKmh ?: 0.0)} km/h", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                        }

                        Column {
                            Text("Travelled", fontSize = 11.sp, color = Color.Gray)
                            Text("${"%.2f".format(travelledKm)} km", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                        }

                        Column {
                            Text("Remaining", fontSize = 11.sp, color = Color.Gray)
                            Text("${"%.2f".format(remainingKm)} km", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                        }

                        Column {
                            Text("Live Fare", fontSize = 11.sp, color = Color.Gray)
                            Text("₹${"%.2f".format(uiState.calculatedFare)}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    // Action Controls for Driver / Passenger
                    Spacer(modifier = Modifier.height(20.dp))

                    if (isDriver) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.cancelTrip(tripId) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("Cancel")
                            }

                            Button(
                                onClick = { viewModel.completeTrip(tripId) },
                                enabled = !uiState.isCompleting,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
                                modifier = Modifier
                                    .weight(2f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (uiState.isCompleting) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("Complete Trip 🏁", fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
