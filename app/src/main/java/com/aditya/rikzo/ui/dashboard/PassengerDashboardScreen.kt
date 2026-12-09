package com.aditya.rikzo.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.aditya.rikzo.data.model.UserData
import com.aditya.rikzo.ui.passenger.PassengerViewModel

@Composable
fun PassengerDashboardScreen(
    user: UserData?,
    viewModel: PassengerViewModel,
    onNavigateToCreateRequest: () -> Unit,
    onNavigateToSimulation: () -> Unit,
    onNavigateToStatusScreen: (String) -> Unit,
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val activeRequest = uiState.activeRequest
    var selectedNavTab by remember { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            // Uber-style Floating Dark Bottom Navigation Bar
            Surface(
                color = Color(0xFF1E1E1E),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                shape = RoundedCornerShape(28.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { selectedNavTab = 0 }) {
                        Text(
                            text = "🏠",
                            fontSize = 20.sp,
                            color = if (selectedNavTab == 0) MaterialTheme.colorScheme.primary else Color.Gray
                        )
                    }

                    IconButton(onClick = { selectedNavTab = 1 }) {
                        Text(
                            text = "📜",
                            fontSize = 20.sp,
                            color = if (selectedNavTab == 1) MaterialTheme.colorScheme.primary else Color.Gray
                        )
                    }

                    // Floating Center E-Rickshaw Action FAB
                    FloatingActionButton(
                        onClick = onNavigateToCreateRequest,
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        modifier = Modifier.size(54.dp)
                    ) {
                        Text("🛺", fontSize = 24.sp)
                    }

                    IconButton(onClick = onNavigateToSimulation) {
                        Text(
                            text = "🧪",
                            fontSize = 20.sp,
                            color = Color.Magenta
                        )
                    }

                    IconButton(onClick = onLogout) {
                        Text(
                            text = "⚙️",
                            fontSize = 20.sp,
                            color = Color.Gray
                        )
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
                    .padding(20.dp),
                horizontalAlignment = Alignment.Start
            ) {
                // Header Greeting
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Good Day, ${user?.name ?: "Rider"}! 👋",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "What is your destination?",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF2C2C2C),
                        modifier = Modifier
                            .size(44.dp)
                            .clickable { onNavigateToCreateRequest() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("🔍", fontSize = 18.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Search Prompt Card
                Card(
                    onClick = onNavigateToCreateRequest,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF242424))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("📍", fontSize = 18.sp)
                            Text(
                                text = "Where to? Search location...",
                                fontSize = 15.sp,
                                color = Color.Gray,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }
                        Text("➔", fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Location Simulation Engine Card (Purple Accent)
                Card(
                    onClick = onNavigateToSimulation,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF4A148C))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                color = Color(0xFFAB47BC),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.padding(bottom = 6.dp)
                            ) {
                                Text(
                                    text = "SIMULATION MODE",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "Live Location Simulation Map",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Generate dummy drivers, riders & Dijkstra routes",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        Text("🧪🗺️", fontSize = 36.sp)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Feature Grid Cards: Shared Pool vs Express Ride
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Card 1: Shared E-Rickshaw Pool (Coral Accent)
                    Card(
                        onClick = onNavigateToCreateRequest,
                        modifier = Modifier
                            .weight(1f)
                            .height(130.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFF7043))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Shared Pool 🛺", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                                Text("↗", fontSize = 16.sp, color = Color.White)
                            }
                            Column {
                                Text("Eco-Friendly", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Share & Save", fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
                            }
                        }
                    }

                    // Card 2: Express E-Rickshaw (Gold Accent)
                    Card(
                        onClick = onNavigateToCreateRequest,
                        modifier = Modifier
                            .weight(1f)
                            .height(130.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFBC02D))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Express Ride ⚡", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
                                Text("↗", fontSize = 16.sp, color = Color.Black)
                            }
                            Column {
                                Text("Direct Route", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                Text("No stopovers", fontSize = 11.sp, color = Color.Black.copy(alpha = 0.8f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Promo Banner (Emerald Green)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1B4D2E))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                color = Color(0xFF00C853),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.padding(bottom = 6.dp)
                            ) {
                                Text(
                                    text = "20% OFF",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "On your first E-Rickshaw ride!",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Use code: BOOKNEW",
                                fontSize = 12.sp,
                                color = Color(0xFFB9F6CA),
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        Text("🛺⚡", fontSize = 38.sp)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Active / Recent Ride Section
                Text(
                    text = "Active Ride Request",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                if (activeRequest != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF242424))
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("🛺", fontSize = 24.sp)
                                    Column(modifier = Modifier.padding(start = 10.dp)) {
                                        Text(
                                            text = "E-Rickshaw #${activeRequest.id.takeLast(6)}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = Color.White
                                        )
                                        Text(
                                            text = if (activeRequest.share) "Shared E-Rickshaw Pool" else "Express Solo",
                                            fontSize = 12.sp,
                                            color = Color.Gray
                                        )
                                    }
                                }

                                StatusChip(status = activeRequest.state)
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text("🟢 Pickup: ${activeRequest.pickup.address ?: "${activeRequest.pickup.lat}, ${activeRequest.pickup.lng}"}", fontSize = 13.sp, color = Color.White)
                            Text("📍 Destination: ${activeRequest.dropoff.address ?: "${activeRequest.dropoff.lat}, ${activeRequest.dropoff.lng}"}", fontSize = 13.sp, color = Color.White, modifier = Modifier.padding(top = 4.dp))

                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = { onNavigateToStatusScreen(activeRequest.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("View Ride Status & Details", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF242424))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("No Active Ride", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                                Text("Tap below to book an E-Rickshaw", fontSize = 12.sp, color = Color.Gray)
                            }
                            Button(
                                onClick = onNavigateToCreateRequest,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Book 🛺", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusChip(status: String) {
    val (bgColor, textColor) = when (status.lowercase()) {
        "pending" -> Color(0xFFFFB74D) to Color.Black
        "grouped" -> Color(0xFF64B5F6) to Color.Black
        "offered" -> Color(0xFFBA68C8) to Color.White
        "accepted", "started" -> Color(0xFF81C784) to Color.Black
        "completed" -> Color(0xFF4DB6AC) to Color.White
        "cancelled", "expired" -> Color(0xFFE57373) to Color.White
        else -> Color.Gray to Color.White
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = status.uppercase(),
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
