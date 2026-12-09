package com.aditya.rikzo.ui.passenger

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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
fun CreateRequestScreen(
    viewModel: PassengerViewModel,
    onOpenMapPicker: (String) -> Unit, // "pickup" or "dropoff"
    onNavigateToStatus: (String) -> Unit,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showManualInput by remember { mutableStateOf(false) }
    var paymentMethod by remember { mutableStateOf("UPI") } // "UPI" or "CASH"

    LaunchedEffect(uiState.createdRequestId) {
        uiState.createdRequestId?.let { requestId ->
            viewModel.consumeCreatedRequestId()
            onNavigateToStatus(requestId)
        }
    }

    val pLat = uiState.pickupLat.toDoubleOrNull() ?: 28.6180
    val pLng = uiState.pickupLng.toDoubleOrNull() ?: 77.0340
    val dLat = uiState.dropoffLat.toDoubleOrNull() ?: 28.6139
    val dLng = uiState.dropoffLng.toDoubleOrNull() ?: 77.2090

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(pLat, pLng), 14f)
    }

    // Auto-fit camera viewport bounds over pickup, destination, and nearby drivers
    LaunchedEffect(pLat, pLng, dLat, dLng, uiState.nearbyDrivers) {
        try {
            val builder = LatLngBounds.builder()
            builder.include(LatLng(pLat, pLng))
            builder.include(LatLng(dLat, dLng))
            uiState.nearbyDrivers.forEach { d -> builder.include(LatLng(d.lat, d.lng)) }
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngBounds(builder.build(), 100)
            )
        } catch (e: Exception) {
            // Fallback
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
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onBack) {
                        Text("← Back", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Text(
                        text = "Select Your Choice",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Card 0: Embedded Interactive Route & Rider Map Container
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .padding(bottom = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraPositionState
                    ) {
                        // Route Preview Polyline (Electric Blue)
                        Polyline(
                            points = listOf(LatLng(pLat, pLng), LatLng(dLat, dLng)),
                            color = Color(0xFF1A73E8),
                            width = 14f
                        )

                        // Pickup Marker 🟢
                        Marker(
                            state = rememberMarkerState(position = LatLng(pLat, pLng)),
                            title = "Pickup Point 🟢",
                            snippet = uiState.pickupAddress
                        )

                        // Destination Marker 🎯
                        Marker(
                            state = rememberMarkerState(position = LatLng(dLat, dLng)),
                            title = "Destination 🎯",
                            snippet = uiState.dropoffAddress
                        )

                        // Nearby Driver Markers 🛺
                        uiState.nearbyDrivers.forEach { driverLoc ->
                            Marker(
                                state = rememberMarkerState(position = LatLng(driverLoc.lat, driverLoc.lng)),
                                title = "Nearby E-Rickshaw 🛺",
                                snippet = driverLoc.address ?: "Available Driver"
                            )
                        }

                        // Compatible Pool Rider Markers 👥
                        uiState.poolRiders.forEach { poolLoc ->
                            Marker(
                                state = rememberMarkerState(position = LatLng(poolLoc.lat, poolLoc.lng)),
                                title = "Shared Rider 👥",
                                snippet = poolLoc.address ?: "Pool Candidate"
                            )
                        }
                    }
                }

                // Card 1: Route Summary & Location Search Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF242424))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Route Details & Search",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        // Pickup Location Search Input & Status
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFFF7043),
                                    modifier = Modifier.size(14.dp)
                                ) {}

                                Column(modifier = Modifier.padding(start = 12.dp, end = 8.dp)) {
                                    Text("Pickup Point", fontSize = 11.sp, color = Color.Gray)
                                    Text(
                                        text = uiState.pickupAddress.ifBlank { "No pickup selected" },
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { onOpenMapPicker("pickup") },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("🗺️ Pickup Map", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Search Input Bar for Pickup
                        OutlinedTextField(
                            value = uiState.pickupSearchQuery,
                            onValueChange = { viewModel.onPickupSearchQueryChange(it) },
                            placeholder = { Text("Search pickup place or landmark...", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                        )

                        // Pickup Suggestions
                        if (uiState.pickupSearchResults.isNotEmpty()) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
                            ) {
                                LazyColumn(modifier = Modifier.heightIn(max = 140.dp)) {
                                    items(uiState.pickupSearchResults) { loc ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { viewModel.selectPickupSearchLocation(loc) }
                                                .padding(10.dp)
                                        ) {
                                            Text("🟢 ${loc.address}", fontSize = 12.sp, color = Color.White)
                                        }
                                        HorizontalDivider(color = Color.Gray.copy(alpha = 0.2f))
                                    }
                                }
                            }
                        }

                        // Dashed Connector line
                        Box(
                            modifier = Modifier
                                .padding(start = 6.dp, top = 2.dp, bottom = 2.dp)
                                .width(2.dp)
                                .height(16.dp)
                                .background(Color.Gray.copy(alpha = 0.5f))
                        )

                        // Destination / Drop-off Point Row with Map Selector Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White,
                                    modifier = Modifier.size(14.dp)
                                ) {}

                                Column(modifier = Modifier.padding(start = 12.dp, end = 8.dp)) {
                                    Text("Destination (Drop-off)", fontSize = 11.sp, color = Color.Gray)
                                    Text(
                                        text = uiState.dropoffAddress.ifBlank { "No destination selected" },
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { onOpenMapPicker("dropoff") },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFBC02D)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("🗺️ Dropoff Map", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Search Input Bar for Destination
                        OutlinedTextField(
                            value = uiState.dropoffSearchQuery,
                            onValueChange = { viewModel.onDropoffSearchQueryChange(it) },
                            placeholder = { Text("Search destination place or landmark...", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                        )

                        // Dropoff Suggestions
                        if (uiState.dropoffSearchResults.isNotEmpty()) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
                            ) {
                                LazyColumn(modifier = Modifier.heightIn(max = 140.dp)) {
                                    items(uiState.dropoffSearchResults) { loc ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { viewModel.selectDropoffSearchLocation(loc) }
                                                .padding(10.dp)
                                        ) {
                                            Text("🎯 ${loc.address}", fontSize = 12.sp, color = Color.White)
                                        }
                                        HorizontalDivider(color = Color.Gray.copy(alpha = 0.2f))
                                    }
                                }
                            }
                        }
                    }
                }

                // Card 2: E-Rickshaw Option Cards (Shared vs Express)
                Text(
                    text = "Select Ride Mode",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Option 1: Shared E-Rickshaw (Pool)
                    val isSharedSelected = uiState.shareRide
                    Card(
                        onClick = { viewModel.onShareChange(true) },
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                width = if (isSharedSelected) 2.dp else 0.dp,
                                color = if (isSharedSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = RoundedCornerShape(16.dp)
                            ),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSharedSelected) Color(0xFF33201B) else Color(0xFF242424)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("🛺", fontSize = 28.sp)
                                if (isSharedSelected) {
                                    Text("✓", fontSize = 16.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Shared E-Rickshaw", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                            Text("₹20 - ₹30 / rider", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("⏱ 3-5 Min", fontSize = 11.sp, color = Color.Gray)
                            Text("👥 Up to 2 Seats", fontSize = 11.sp, color = Color.Gray)
                        }
                    }

                    // Option 2: Express E-Rickshaw (Solo / Direct)
                    val isExpressSelected = !uiState.shareRide
                    Card(
                        onClick = { viewModel.onShareChange(false) },
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                width = if (isExpressSelected) 2.dp else 0.dp,
                                color = if (isExpressSelected) Color(0xFFFBC02D) else Color.Transparent,
                                shape = RoundedCornerShape(16.dp)
                            ),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isExpressSelected) Color(0xFF3A331E) else Color(0xFF242424)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("🛺⚡", fontSize = 28.sp)
                                if (isExpressSelected) {
                                    Text("✓", fontSize = 16.sp, color = Color(0xFFFBC02D), fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Express Direct", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                            Text("₹50 - ₹70 direct", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFFBC02D))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("⏱ 2-4 Min", fontSize = 11.sp, color = Color.Gray)
                            Text("🚀 Direct Route", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                }

                // Card 3: Preferences (Passengers count, Fallback Choice)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF242424))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Rider Count & Fallback Choice",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        // Passenger Count
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Rider Count", fontSize = 13.sp, color = Color.Gray)
                            Row {
                                FilterChip(
                                    selected = uiState.passengersCount == 1,
                                    onClick = { viewModel.onPassengersChange(1) },
                                    label = { Text("1 Rider") },
                                    modifier = Modifier.padding(end = 4.dp)
                                )
                                FilterChip(
                                    selected = uiState.passengersCount == 2,
                                    onClick = { viewModel.onPassengersChange(2) },
                                    label = { Text("2 Riders") }
                                )
                            }
                        }

                        // Fallback Preference
                        Text("If no group match is found:", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(bottom = 6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            FilterChip(
                                selected = uiState.fallbackChoice == "wait",
                                onClick = { viewModel.onFallbackChange("wait") },
                                label = { Text("Wait", fontSize = 11.sp) },
                                modifier = Modifier.weight(1f).padding(end = 2.dp)
                            )
                            FilterChip(
                                selected = uiState.fallbackChoice == "solo",
                                onClick = { viewModel.onFallbackChange("solo") },
                                label = { Text("Go Solo", fontSize = 11.sp) },
                                modifier = Modifier.weight(1f).padding(horizontal = 2.dp)
                            )
                            FilterChip(
                                selected = uiState.fallbackChoice == "cancel",
                                onClick = { viewModel.onFallbackChange("cancel") },
                                label = { Text("Cancel", fontSize = 11.sp) },
                                modifier = Modifier.weight(1f).padding(start = 2.dp)
                            )
                        }
                    }
                }

                // Card 4: Promo Code & Payment Options
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF242424))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Promo Code", fontSize = 13.sp, color = Color.Gray)
                            Text("BOOKNEW (20% OFF)", fontSize = 12.sp, color = Color(0xFF00C853), fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text("Payment Method", fontSize = 13.sp, color = Color.Gray, modifier = Modifier.padding(bottom = 8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { paymentMethod = "UPI" }
                            ) {
                                RadioButton(
                                    selected = paymentMethod == "UPI",
                                    onClick = { paymentMethod = "UPI" }
                                )
                                Text("Pay with UPI / Card", fontSize = 13.sp, color = Color.White)
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { paymentMethod = "CASH" }
                            ) {
                                RadioButton(
                                    selected = paymentMethod == "CASH",
                                    onClick = { paymentMethod = "CASH" }
                                )
                                Text("Cash Payment", fontSize = 13.sp, color = Color.White)
                            }
                        }
                    }
                }

                // Expandable Fallback Coordinates
                TextButton(
                    onClick = { showManualInput = !showManualInput },
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Text(
                        text = if (showManualInput) "▲ Hide Coordinate Fallback" else "▼ Show Manual Coordinate Inputs & Presets",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }

                AnimatedVisibility(visible = showManualInput) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF242424))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                AssistChip(
                                    onClick = {
                                        viewModel.selectPreset(
                                            pickupLat = "28.6180", pickupLng = "77.0340", pickupAddr = "Mohan Garden, Delhi",
                                            dropoffLat = "28.6139", dropoffLng = "77.2090", dropoffAddr = "Connaught Place, Delhi"
                                        )
                                    },
                                    label = { Text("Delhi Route", fontSize = 11.sp) }
                                )
                                AssistChip(
                                    onClick = {
                                        viewModel.selectPreset(
                                            pickupLat = "37.7749", pickupLng = "-122.4194", pickupAddr = "Market St, San Francisco",
                                            dropoffLat = "37.7849", dropoffLng = "-122.4094", dropoffAddr = "Financial District, SF"
                                        )
                                    },
                                    label = { Text("SF Downtown", fontSize = 11.sp) }
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = uiState.pickupLat,
                                    onValueChange = { viewModel.onPickupLatChange(it) },
                                    label = { Text("Pickup Lat") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).padding(end = 4.dp)
                                )
                                OutlinedTextField(
                                    value = uiState.pickupLng,
                                    onValueChange = { viewModel.onPickupLngChange(it) },
                                    label = { Text("Pickup Lng") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).padding(start = 4.dp)
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                OutlinedTextField(
                                    value = uiState.dropoffLat,
                                    onValueChange = { viewModel.onDropoffLatChange(it) },
                                    label = { Text("Dropoff Lat") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).padding(end = 4.dp)
                                )
                                OutlinedTextField(
                                    value = uiState.dropoffLng,
                                    onValueChange = { viewModel.onDropoffLngChange(it) },
                                    label = { Text("Dropoff Lng") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).padding(start = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Error Banner
                uiState.errorMessage?.let { error ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Confirm Action Button
                Button(
                    onClick = { viewModel.submitRideRequest() },
                    enabled = !uiState.isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (uiState.isSubmitting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Text("Confirm E-Rickshaw Request 🛺", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}
