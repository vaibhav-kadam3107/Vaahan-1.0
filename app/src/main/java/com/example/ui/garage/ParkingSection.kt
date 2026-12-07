package com.example.ui.garage

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ParkingSpot
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ParkingSection(
    parkingSpots: List<ParkingSpot>,
    onDeleteSpot: (Long) -> Unit
) {
    val context = LocalContext.current
    val latestSpot = parkingSpots.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (latestSpot != null) {
            item {
                val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
                val timeStr = dateFormat.format(Date(latestSpot.timestamp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "Parked Bike Location", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text(text = "Parked at: $timeStr", style = MaterialTheme.typography.bodyMedium)
                        Text(text = latestSpot.address ?: "Lat: %.4f, Lon: %.4f".format(latestSpot.lat, latestSpot.lon), style = MaterialTheme.typography.bodyMedium)
                        if (!latestSpot.note.isNullOrBlank()) {
                            Text(text = "Note: ${latestSpot.note}", style = MaterialTheme.typography.bodySmall)
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                val uri = Uri.parse("geo:${latestSpot.lat},${latestSpot.lon}?q=${latestSpot.lat},${latestSpot.lon}(Bike Parking)")
                                val intent = Intent(Intent.ACTION_VIEW, uri)
                                try {
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    val fallback = Uri.parse("https://maps.google.com/?q=${latestSpot.lat},${latestSpot.lon}")
                                    context.startActivity(Intent(Intent.ACTION_VIEW, fallback))
                                }
                            }) {
                                Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Navigate")
                            }

                            OutlinedButton(onClick = { onDeleteSpot(latestSpot.id) }) {
                                Text("Clear")
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(text = "Previous Parking Spots", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }

        if (parkingSpots.isEmpty()) {
            item {
                Text(text = "No saved parking spots.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
            }
        } else {
            items(parkingSpots, key = { it.id }) { spot ->
                ParkingSpotCard(spot = spot, onDelete = { onDeleteSpot(spot.id) })
            }
        }
    }
}

@Composable
fun ParkingSpotCard(spot: ParkingSpot, onDelete: () -> Unit) {
    val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = dateFormat.format(Date(spot.timestamp)), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                Text(text = spot.address ?: "Lat: %.4f, Lon: %.4f".format(spot.lat, spot.lon), style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}
