package com.example.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.RideViewModel

@Composable
fun RideDashboardScreen(viewModel: RideViewModel) {
    val context = LocalContext.current
    val isRideActive by viewModel.isRideActive.collectAsState()
    val currentSpeed by viewModel.currentSpeed.collectAsState()
    val distanceMeters by viewModel.distanceMeters.collectAsState()
    val movingSeconds by viewModel.movingSeconds.collectAsState()
    val stoppedSeconds by viewModel.stoppedSeconds.collectAsState()
    val maxSpeedKmh by viewModel.maxSpeedKmh.collectAsState()
    val gpsAccuracy by viewModel.gpsAccuracy.collectAsState()
    val isBikeConnected by viewModel.isBikeConnected.collectAsState()
    val graceCountdown by viewModel.graceCountdown.collectAsState()

    val distanceKm = distanceMeters / 1000.0
    val movingMin = movingSeconds / 60
    val stoppedMin = stoppedSeconds / 60

    val avgSpeed = if (movingSeconds > 0) {
        val hours = movingSeconds / 3600.0
        if (hours > 0) (distanceKm / hours).toFloat() else 0f
    } else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Status & Connection Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Bike Connection Chip
                Badge(
                    containerColor = if (isBikeConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                ) {
                    Text(
                        text = if (isBikeConnected) "Bike Connected" else {
                            if (graceCountdown != null) "Disconnected (Grace: ${graceCountdown}s)" else "Bike Disconnected"
                        },
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(4.dp)
                    )
                }

                // GPS Accuracy Chip
                Badge(
                    containerColor = if (gpsAccuracy <= 25f) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                ) {
                    Text(
                        text = if (gpsAccuracy > 500f) "GPS Off / No Fix" else "GPS: %.1fm".format(gpsAccuracy),
                        color = MaterialTheme.colorScheme.onTertiary,
                        modifier = Modifier.padding(4.dp)
                    )
                }
            }
        }

        if (gpsAccuracy > 500f) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Location / GPS appears to be disabled.", color = MaterialTheme.colorScheme.onErrorContainer)
                        Button(onClick = {
                            val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                            context.startActivity(intent)
                        }) {
                            Text("Enable GPS")
                        }
                    }
                }
            }
        }

        item {
            // Main Speedometer Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = "CURRENT SPEED", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "%.1f".format(currentSpeed),
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(text = "km/h", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }

        item {
            // Stats Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StatCard(
                    title = "DISTANCE",
                    value = "%.2f".format(distanceKm),
                    unit = "km",
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "MOVING TIME",
                    value = "%02d:%02d".format(movingMin / 60, movingMin % 60),
                    unit = "hh:mm",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StatCard(
                    title = "AVG SPEED",
                    value = "%.1f".format(avgSpeed),
                    unit = "km/h",
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "MAX SPEED",
                    value = "%.1f".format(maxSpeedKmh),
                    unit = "km/h",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            // Start / Stop Button
            Button(
                onClick = {
                    if (isRideActive) {
                        viewModel.stopRide()
                    } else {
                        viewModel.startManualRide()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRideActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    text = if (isRideActive) "STOP RIDE" else "START MANUAL RIDE",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        item {
            // Battery Optimization Hint Card
            OutlinedCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "Battery Optimization", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "To ensure continuous GPS tracking when screen is off, disable battery optimization for CB350 Link.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = {
                        try {
                            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            context.startActivity(intent)
                        } catch (e: Exception) {}
                    }) {
                        Text("Open Battery Settings")
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(title: String, value: String, unit: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(text = unit, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        }
    }
}
