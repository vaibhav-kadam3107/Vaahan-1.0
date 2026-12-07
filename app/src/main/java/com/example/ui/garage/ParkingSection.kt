package com.example.ui.garage

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ParkingSpot
import com.example.ui.theme.*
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

                BikeInstrumentCard(
                    containerColor = GunmetalSurface,
                    borderColor = IndicatorAmber.copy(alpha = 0.65f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = IndicatorAmber
                                )
                                Text(
                                    text = "PARKED BIKE BEACON",
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WarmIvory
                                )
                            }
                            BikeTelltalePill(
                                label = "ACTIVE",
                                dotColor = IndicatorAmber,
                                containerColor = AsphaltSurface
                            )
                        }
                        HorizontalDivider(color = ChromeBorder)
                        Text(
                            text = "Parked at: $timeStr",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChromeSilver
                        )
                        Text(
                            text = latestSpot.address ?: "Lat: %.5f, Lon: %.5f".format(latestSpot.lat, latestSpot.lon),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = WarmIvory
                        )
                        if (!latestSpot.note.isNullOrBlank()) {
                            Text(
                                text = "Note: ${latestSpot.note}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSteel
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    val uri = Uri.parse("geo:${latestSpot.lat},${latestSpot.lon}?q=${latestSpot.lat},${latestSpot.lon}(Bike Parking)")
                                    val intent = Intent(Intent.ACTION_VIEW, uri)
                                    try {
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        val fallback = Uri.parse("https://maps.google.com/?q=${latestSpot.lat},${latestSpot.lon}")
                                        context.startActivity(Intent(Intent.ACTION_VIEW, fallback))
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HondaCrimson,
                                    contentColor = WarmIvory
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Navigate", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { onDeleteSpot(latestSpot.id) },
                                border = BorderStroke(1.dp, ChromeBorder),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Clear", color = ChromeSilver)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "PREVIOUS PARKING SPOTS",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium,
                color = MutedSteel
            )
        }

        if (parkingSpots.isEmpty()) {
            item {
                BikeInstrumentCard(containerColor = AsphaltSurface) {
                    Text(
                        text = "No saved parking spots yet. Your bike's parking spot is saved automatically when you turn off the bike.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSteel,
                        modifier = Modifier.padding(16.dp)
                    )
                }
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
    BikeInstrumentCard(containerColor = AsphaltSurface) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = dateFormat.format(Date(spot.timestamp)),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmIvory
                )
                Text(
                    text = spot.address ?: "Lat: %.5f, Lon: %.5f".format(spot.lat, spot.lon),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSteel
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CrimsonBright)
            }
        }
    }
}
