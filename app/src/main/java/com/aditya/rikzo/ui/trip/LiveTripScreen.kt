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

    val waypointLocations = trip?.waypoints.orEmpty().map { LatLng(it.lat, it.lng) }
    val startLocation = trip?.startLocation?.let { LatLng(it.lat, it.lng) }
    val routePoints = listOfNotNull(startLocation) + waypointLocations
    val pickupCount = trip?.requests?.size ?: waypointLocations.size / 2
    val routeStops = waypointLocations.mapIndexed { index, location ->
        val isPickup = index < pickupCount
        val stopNumber = if (isPickup) index + 1 else index - pickupCount + 1
        val stopType = if (isPickup) "Pickup" else "Drop-off"
        "$stopType $stopNumber" to location
    }
    val initialMapCenter = routePoints.firstOrNull()
        ?: driverLoc?.let { LatLng(it.lat, it.lng) }
        ?: LatLng(28.6139, 77.209)

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(initialMapCenter, 13f)
    }

    val driverMarkerState = rememberMarkerState(position = initialMapCenter)
    var isMapLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(driverLoc) {
        if (driverLoc != null) {
            driverMarkerState.position = LatLng(driverLoc.lat, driverLoc.lng)
        }
    }

    LaunchedEffect(isMapLoaded, trip?.id, routePoints) {
        if (!isMapLoaded || routePoints.isEmpty()) return@LaunchedEffect

        val distinctPoints = routePoints.distinct()
        if (distinctPoints.size == 1) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(distinctPoints.first(), 15f)
            )
        } else {
            val bounds = LatLngBounds.Builder().apply {
                distinctPoints.forEach(::include)
            }.build()
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngBounds(bounds, 96)
            )
        }
    }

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
            // Live Interactive Google Map with Driver Position Marker
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                onMapLoaded = { isMapLoaded = true }
            ) {
                if (routePoints.size > 1) {
                    Polyline(
                        points = routePoints,
                        color = MaterialTheme.colorScheme.primary,
                        width = 8f
                    )
                }
                routeStops.forEach { (title, location) ->
                    Marker(
                        state = rememberMarkerState(position = location),
                        title = title,
                        snippet = "${location.latitude}, ${location.longitude}"
                    )
                }
                if (driverLoc != null) {
                    Marker(
                        state = driverMarkerState,
                        title = "Assigned driver",
                        snippet = trip?.driver?.let { "Driver ID: $it" } ?: "Live location"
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
                                Text("Assigned driver", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                                Text(
                                    "Driver ID: ${trip?.driver ?: "Loading"}",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        color = Color.Gray.copy(alpha = 0.2f),
                        modifier = Modifier.padding(vertical = 16.dp)
                    )

                    // Live Metrics Grid (Speed, Distance, Fare)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Est. Speed", fontSize = 11.sp, color = Color.Gray)
                            Text("${"%.1f".format(trip?.speedKmh ?: 0.0)} km/h", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                        }

                        Column {
                            Text("Travelled", fontSize = 11.sp, color = Color.Gray)
                            Text("${"%.2f".format(trip?.distanceTravelledKm ?: 0.0)} km", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                        }

                        Column {
                            Text("Remaining", fontSize = 11.sp, color = Color.Gray)
                            Text("${"%.2f".format(trip?.remainingDistanceKm ?: trip?.totalDistanceKm ?: 0.0)} km", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                        }

                        Column {
                            Text("Live Fare", fontSize = 11.sp, color = Color.Gray)
                            Text("₹${"%.2f".format(uiState.calculatedFare)}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    if (routeStops.isNotEmpty()) {
                        HorizontalDivider(
                            color = Color.Gray.copy(alpha = 0.2f),
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                        Text("Route stops", fontWeight = FontWeight.Bold, color = Color.White)
                        routeStops.forEach { (title, location) ->
                            Text(
                                "$title • ${location.latitude}, ${location.longitude}",
                                fontSize = 12.sp,
                                color = Color.Gray,
                                modifier = Modifier.padding(top = 6.dp)
                            )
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
