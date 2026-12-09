package com.aditya.rikzo.ui.passenger

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.rikzo.ui.dashboard.StatusChip

@Composable
fun RequestStatusScreen(
    requestId: String,
    viewModel: PassengerViewModel,
    onNavigateToLiveTrip: (String) -> Unit,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val request = uiState.activeRequest
    val group = uiState.activeGroup
    var showCancelDialog by remember { mutableStateOf(false) }

    // Start 5-second REST polling on enter, stop on exit
    DisposableEffect(requestId) {
        viewModel.startPolling(requestId)
        onDispose {
            viewModel.stopPolling()
        }
    }

    LaunchedEffect(request?.state, request?.trip) {
        val tripId = request?.takeIf { it.state == "started" }?.trip
        if (!tripId.isNullOrBlank()) {
            onNavigateToLiveTrip(tripId)
        }
    }

    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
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
                        Text("← Dashboard", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }

                    Text(
                        text = "Ride Status",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    IconButton(onClick = { viewModel.refreshRequest(requestId) }) {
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
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Polling Status Indicator Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (uiState.isPolling) "🟢 Real-time polling active (5s)" else "⏸️ Polling stopped",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    TextButton(onClick = { viewModel.refreshRequest(requestId) }) {
                        Text("Refresh Now", fontSize = 12.sp)
                    }
                }

                // Error Message Banner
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

                if (request != null) {
                    // Card 1: Request Status & Basic Details
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Status", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    StatusChip(status = request.state)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Passengers", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${request.passengers} Rider(s)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text("Request ID:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(request.id, fontSize = 13.sp, fontWeight = FontWeight.Medium)

                            Spacer(modifier = Modifier.height(12.dp))

                            Text("Pickup", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(request.pickup.address ?: "${request.pickup.lat}, ${request.pickup.lng}", fontSize = 14.sp)

                            Spacer(modifier = Modifier.height(8.dp))

                            Text("Drop-off", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(request.dropoff.address ?: "${request.dropoff.lat}, ${request.dropoff.lng}", fontSize = 14.sp)

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Shared Ride: ${if (request.share) "Yes (Pool)" else "No (Private)"}", fontSize = 12.sp)
                                Text("Fallback: ${request.fallbackChoice}", fontSize = 12.sp)
                            }
                        }
                    }

                    // Card 2: Group Information (If in group)
                    if (group != null) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text("Dynamic Group Info", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Group ID: ${group.id}", fontSize = 12.sp)
                                Text("Group State: ${group.state}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                group.driver?.let { driverId ->
                                    Text("Assigned Driver ID: $driverId", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                }
                                group.requests?.let { requestsList ->
                                    Text("Grouped Riders: ${requestsList.size}", fontSize = 12.sp)
                                }
                                group.route?.totalDistance?.let { dist ->
                                    Text("Estimated Route Distance: ${"%.2f".format(dist)} km", fontSize = 12.sp)
                                }
                            }
                        }
                    } else if (request.state == "pending") {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Searching for Matching Group...", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("The Rikzo engine is scanning for nearby passengers along your route.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    // Cancellation Section
                    val isCancellable = request.state in listOf("pending", "grouped", "offered")

                    if (isCancellable) {
                        Button(
                            onClick = { showCancelDialog = true },
                            enabled = !uiState.isCancelling,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (uiState.isCancelling) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onError,
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Cancel Ride Request", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Cancellation is disabled for state '${request.state}'",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }

    // Cancel Confirmation Dialog
    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Cancel Ride Request?") },
            text = { Text("Are you sure you want to cancel this ride request? Pre-trip group assignments will be dissolved.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelDialog = false
                        viewModel.cancelActiveRequest(requestId)
                    }
                ) {
                    Text("Yes, Cancel", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text("Keep Request")
                }
            }
        )
    }
}
