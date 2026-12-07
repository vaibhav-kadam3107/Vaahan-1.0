package com.example.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.GarageViewModel
import com.example.ui.garage.FuelSection
import com.example.ui.garage.OdometerServiceSection
import com.example.ui.garage.ParkingSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageScreen(viewModel: GarageViewModel) {
    val context = LocalContext.current
    var garageTab by remember { mutableIntStateOf(0) }
    val parkingSpots by viewModel.parkingSpots.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Garage & Maintenance", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = {
                        val uri = viewModel.exportCsv(context)
                        if (uri != null) {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "Export Garage CSV"))
                        } else {
                            Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Export CSV")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = garageTab) {
                Tab(
                    selected = garageTab == 0,
                    onClick = { garageTab = 0 },
                    text = { Text("Odometer & Service") }
                )
                Tab(
                    selected = garageTab == 1,
                    onClick = { garageTab = 1 },
                    text = { Text("Fuel") }
                )
                Tab(
                    selected = garageTab == 2,
                    onClick = { garageTab = 2 },
                    text = { Text("Parking") }
                )
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when (garageTab) {
                    0 -> OdometerServiceSection(viewModel = viewModel)
                    1 -> FuelSection(viewModel = viewModel)
                    2 -> ParkingSection(parkingSpots = parkingSpots, onDeleteSpot = { viewModel.deleteParkingSpot(it) })
                }
            }
        }
    }
}
