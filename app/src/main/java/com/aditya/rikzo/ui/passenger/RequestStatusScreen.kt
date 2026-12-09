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
import androidx.compose.ui.graphics.Color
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
    val matching = uiState.matchingStatus
    var showCancelDialog by remember { mutableStateOf(false) }

    // Start 5-second REST polling on enter, stop on exit
    DisposableEffect(requestId) {
        viewModel.startPolling(requestId)
        onDispose {
            viewModel.stopPolling()
        }
    }

    val activeTripId = matching?.trip?.id ?: request?.trip

    LaunchedEffect(request?.state, activeTripId) {
        if ((request?.state == "started" || request?.state == "accepted") && !activeTripId.isNullOrBlank()) {
            onNavigateToLiveTrip(activeTripId)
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

                // Error Message Banner (Displays non-success HTTP status codes & polling errors)
                uiState.errorMessage?.let { error ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "HTTP/Network Error: $error",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { viewModel.refreshRequest(requestId) }) {
                                    Text("Retry", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Live Trip Navigation Banner (If driver assigned / trip started)
                if (activeTripId != null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("🛺 Driver Assigned / Trip Active", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text("Your E-Rickshaw ride is active. Tap below to track live route.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f), modifier = Modifier.padding(top = 2.dp, bottom = 12.dp))

                            Button(
                                onClick = { onNavigateToLiveTrip(activeTripId) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("🚀 Open Live Trip Tracking Screen", fontWeight = FontWeight.Bold)
                            }
                        }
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

                    // Card 2: Truthful Backend Matching Progress (Polled from GET /api/requests/:id/matching)
                    if (matching != null) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    text = "Matching Engine Status",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )

                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "PHASE: ${matching.phase.replace("_", " ").uppercase()}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                matching.explanation?.let { exp ->
                                    Text(
                                        text = exp,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Attempts: ${matching.matchingAttempts ?: 0}", fontSize = 12.sp)
                                    Text("Compatible Candidates: ${matching.candidatePool?.compatiblePendingRequests ?: 0}", fontSize = 12.sp)
                                }

                                if (request.state == "pending") {
                                    Button(
                                        onClick = { viewModel.triggerFastDispatch(requestId) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 12.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("⚡ Force Group Dispatch Now", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }

                    // Card 3: Dynamic Group Information (If in group)
                    if (group != null) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text("Dynamic Group Info", fontSize = 16.sp, fontWeight = FontWeight.Bold)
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
