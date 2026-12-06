package com.aditya.rikzo.ui.passenger

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.aditya.rikzo.data.model.LocationDto
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState

@Composable
fun LocationPickerScreen(
    selectionMode: String, // "pickup" or "dropoff"
    viewModel: PassengerViewModel,
    onLocationConfirmed: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    // Default initial location: San Francisco Market St
    val defaultLat = if (selectionMode == "pickup") uiState.pickupLat.toDoubleOrNull() ?: 37.7749 else uiState.dropoffLat.toDoubleOrNull() ?: 37.7849
    val defaultLng = if (selectionMode == "pickup") uiState.pickupLng.toDoubleOrNull() ?: -122.4194 else uiState.dropoffLng.toDoubleOrNull() ?: -122.4094

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(defaultLat, defaultLng), 15f)
    }

    var currentAddress by remember { mutableStateOf(if (selectionMode == "pickup") uiState.pickupAddress else uiState.dropoffAddress) }
    var searchQuery by remember { mutableStateOf("") }

    // Reverse geocode when camera stops moving
    LaunchedEffect(cameraPositionState.isMoving) {
        if (!cameraPositionState.isMoving) {
            val center = cameraPositionState.position.target
            viewModel.reverseGeocodeCenter(center.latitude, center.longitude) { resolvedAddress ->
                currentAddress = resolvedAddress ?: "${"%.4f".format(center.latitude)}, ${"%.4f".format(center.longitude)}"
            }
        }
    }

    // Permission launcher for Location FAB
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.fetchCurrentDeviceLocation { loc ->
                cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(loc.lat, loc.lng), 16f)
                currentAddress = loc.address ?: "${loc.lat}, ${loc.lng}"
            }
        }
    }

    Scaffold(
        topBar = {
            Surface(
                color = Color(0xFF1E1E1E),
                tonalElevation = 3.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TextButton(onClick = onBack) {
                            Text("← Cancel", fontWeight = FontWeight.Bold, color = Color.White)
                        }

                        Text(
                            text = if (selectionMode == "pickup") "Choose Pickup Point" else "Choose Destination",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Spacer(modifier = Modifier.width(48.dp))
                    }

                    // Search Input Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            viewModel.searchAddress(it)
                        },
                        placeholder = { Text("Search location or address...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )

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
                                                searchQuery = ""
                                                viewModel.clearSearch()
                                                cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(loc.lat, loc.lng), 16f)
                                                currentAddress = loc.address ?: "${loc.lat}, ${loc.lng}"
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
            // Interactive Google Map
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = true,
                    myLocationButtonEnabled = false
                )
            )

            // Center Pin Overlay Target Selector
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (selectionMode == "pickup") MaterialTheme.colorScheme.primary else Color(0xFFFBC02D),
                    shadowElevation = 8.dp,
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (selectionMode == "pickup") "🛺" else "🎯",
                            fontSize = 24.sp
                        )
                    }
                }
            }

            // API Key Missing Warning Banner
            if (!uiState.isApiKeyConfigured) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(12.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "ℹ️ MAPS_API_KEY is not configured in local.properties. Map tiles may show watermark. Position center pin to choose coordinates.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // FAB for "Use My Current Location"
            FloatingActionButton(
                onClick = {
                    val hasPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED

                    if (hasPermission) {
                        viewModel.fetchCurrentDeviceLocation { loc ->
                            cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(loc.lat, loc.lng), 16f)
                            currentAddress = loc.address ?: "${loc.lat}, ${loc.lng}"
                        }
                    } else {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 150.dp, end = 16.dp),
                shape = CircleShape,
                containerColor = Color(0xFF282828),
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Text("🎯", fontSize = 22.sp)
            }

            // Bottom Confirmation Panel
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
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (selectionMode == "pickup") "Chosen Pickup Location" else "Chosen Destination",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.Gray
                    )

                    Text(
                        text = currentAddress,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )

                    val target = cameraPositionState.position.target
                    Text(
                        text = "Coordinates: ${"%.4f".format(target.latitude)}, ${"%.4f".format(target.longitude)}",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    Button(
                        onClick = {
                            val selectedLocation = LocationDto(
                                lat = target.latitude,
                                lng = target.longitude,
                                address = currentAddress
                            )
                            if (selectionMode == "pickup") {
                                viewModel.selectPickupLocation(selectedLocation)
                            } else {
                                viewModel.selectDropoffLocation(selectedLocation)
                            }
                            onLocationConfirmed()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (selectionMode == "pickup") "Confirm Pickup Location" else "Confirm Destination",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
