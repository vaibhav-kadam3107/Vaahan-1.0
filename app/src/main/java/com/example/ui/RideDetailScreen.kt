package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.RideViewModel
import com.example.data.RideEntity
import com.example.data.RidePointEntity
import com.example.ui.map.RideRouteMapCard
import com.example.ui.theme.*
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
    var ridePoints by remember { mutableStateOf<List<RidePointEntity>>(emptyList()) }
    var pointsLoading by remember { mutableStateOf(true) }

    LaunchedEffect(rideId) {
        pointsLoading = true
        ride = viewModel.getRideById(rideId)
        ridePoints = viewModel.getPointsForRide(rideId)
        pointsLoading = false
    }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = AsphaltSurface,
                        titleContentColor = WarmIvory,
                        navigationIconContentColor = WarmIvory,
                        actionIconContentColor = CrimsonBright
                    ),
                    title = { Text("RIDE TELEMETRY", fontWeight = FontWeight.ExtraBold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                HorizontalDivider(color = ChromeBorder)
            }
        }
    ) { innerPadding ->
        val r = ride
        if (r == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = IndicatorAmber)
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
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RideRouteMapCard(
                    points = ridePoints,
                    isLoading = pointsLoading
                )

                BikeInstrumentCard(containerColor = GunmetalSurface) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TRIP SUMMARY",
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmIvory
                            )
                            BikeTelltalePill(
                                label = r.startedBy,
                                dotColor = if (r.startedBy == "AUTO") GaugeGreen else IndicatorAmber,
                                containerColor = AsphaltSurface
                            )
                        }
                        HorizontalDivider(color = ChromeBorder)
                        DetailRow("Start Time", startStr)
                        DetailRow("End Time", endStr)
                        DetailRow("Distance", "%.2f km".format(distanceKm), highlight = true)
                        DetailRow("Moving Time", "%d min".format(movingMin))
                        DetailRow("Stopped Time", "%d min".format(stoppedMin))
                        DetailRow("Avg Moving Speed", "%.1f km/h".format(r.avgMovingSpeedKmh))
                        DetailRow("Max Speed", "%.1f km/h".format(r.maxSpeedKmh))
                    }
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            viewModel.deleteRide(rideId)
                            onBack()
                        }
                    },
                    border = BorderStroke(1.dp, HondaCrimson.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CrimsonContainer.copy(alpha = 0.45f),
                        contentColor = CrimsonBright
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Ride", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun DetailRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (highlight) IndicatorAmber else WarmIvory
        )
    }
}
