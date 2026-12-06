package com.example.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.RideViewModel
import com.example.data.RideEntity
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RideDetailScreen(
    rideId: Long,
    viewModel: RideViewModel,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var ride by remember { mutableStateOf<RideEntity?>(null) }

    LaunchedEffect(rideId) {
        ride = viewModel.getRideById(rideId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ride Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            viewModel.deleteRide(rideId)
                            onBack()
                        }
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Ride")
                    }
                }
            )
        }
    ) { innerPadding ->
        val r = ride
        if (r == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault())
            val startStr = dateFormat.format(Date(r.startTime))
            val endStr = r.endTime?.let { dateFormat.format(Date(it)) } ?: "Ongoing"
            val distanceKm = r.distanceMeters / 1000.0
            val movingMin = r.movingSeconds / 60
            val stoppedMin = r.stoppedSeconds / 60

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = "Summary", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Divider()
                        DetailRow("Started By", r.startedBy)
                        DetailRow("Start Time", startStr)
                        DetailRow("End Time", endStr)
                        DetailRow("Distance", "%.2f km".format(distanceKm))
                        DetailRow("Moving Time", "%d min".format(movingMin))
                        DetailRow("Stopped Time", "%d min".format(stoppedMin))
                        DetailRow("Avg Moving Speed", "%.1f km/h".format(r.avgMovingSpeedKmh))
                        DetailRow("Max Speed", "%.1f km/h".format(r.maxSpeedKmh))
                    }
                }

                Button(
                    onClick = {
                        scope.launch {
                            viewModel.deleteRide(rideId)
                            onBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Delete Ride")
                }
            }
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
