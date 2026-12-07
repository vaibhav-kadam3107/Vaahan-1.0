package com.example.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.RideEntity
import com.example.ui.theme.*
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
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        RacingStripeHeader(
            title = "RIDE LOGBOOK",
            subtitle = "${rides.size} recorded ${if (rides.size == 1) "trip" else "trips"}"
        )
        Spacer(modifier = Modifier.height(14.dp))

        if (rides.isEmpty()) {
            BikeInstrumentCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Route,
                        contentDescription = null,
                        tint = MutedSteel,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "No recorded rides yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = WarmIvory
                    )
                    Text(
                        text = "Connect your CB350 or start a manual ride to log trips.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSteel
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
    val dateFormat = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.getDefault())
    val dateStr = dateFormat.format(Date(ride.startTime))
    val distanceKm = ride.distanceMeters / 1000.0
    val durationMin = ride.movingSeconds / 60

    BikeInstrumentCard(
        onClick = onClick,
        containerColor = GunmetalSurface,
        borderColor = ChromeBorder
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dateStr,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = WarmIvory
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BikeTelltalePill(
                        label = ride.startedBy,
                        dotColor = if (ride.startedBy == "AUTO") GaugeGreen else IndicatorAmber,
                        containerColor = AsphaltSurface
                    )
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Open ride",
                        tint = MutedSteel
                    )
                }
            }

            HorizontalDivider(color = ChromeBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "DISTANCE", style = MaterialTheme.typography.labelSmall, color = MutedSteel)
                    Text(
                        text = "%.2f km".format(distanceKm),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = IndicatorAmber
                    )
                }
                Column {
                    Text(text = "DURATION", style = MaterialTheme.typography.labelSmall, color = MutedSteel)
                    Text(
                        text = "%d min".format(durationMin),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = WarmIvory
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "AVG / MAX", style = MaterialTheme.typography.labelSmall, color = MutedSteel)
                    Text(
                        text = "%.0f / %.0f km/h".format(ride.avgMovingSpeedKmh, ride.maxSpeedKmh),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ChromeSilver
                    )
                }
            }
        }
    }
}
