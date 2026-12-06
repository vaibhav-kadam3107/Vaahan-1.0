package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.RideEntity
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HistoryListScreen(
    rides: List<RideEntity>,
    onRideClick: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(text = "Trip History", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))

        if (rides.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "No recorded rides yet.", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(rides, key = { it.id }) { ride ->
                    RideItemCard(ride = ride, onClick = { onRideClick(ride.id) })
                }
            }
        }
    }
}

@Composable
fun RideItemCard(ride: RideEntity, onClick: () -> Unit) {
    val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    val dateStr = dateFormat.format(Date(ride.startTime))
    val distanceKm = ride.distanceMeters / 1000.0
    val durationMin = ride.movingSeconds / 60

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = dateStr, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Badge(containerColor = if (ride.startedBy == "AUTO") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary) {
                    Text(text = ride.startedBy, color = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Distance: %.2f km".format(distanceKm), style = MaterialTheme.typography.bodyMedium)
                Text(text = "Duration: %d min".format(durationMin), style = MaterialTheme.typography.bodyMedium)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Avg Speed: %.1f km/h".format(ride.avgMovingSpeedKmh), style = MaterialTheme.typography.bodySmall)
                Text(text = "Max Speed: %.1f km/h".format(ride.maxSpeedKmh), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
