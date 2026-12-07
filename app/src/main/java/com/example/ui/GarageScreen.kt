package com.example.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.GarageViewModel
import com.example.ui.garage.FuelSection
import com.example.ui.garage.OdometerServiceSection
import com.example.ui.garage.ParkingSection
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageScreen(viewModel: GarageViewModel) {
    val context = LocalContext.current
    var garageTab by remember { mutableIntStateOf(0) }
    val parkingSpots by viewModel.parkingSpots.collectAsState()

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = AsphaltSurface,
                        titleContentColor = WarmIvory,
                        actionIconContentColor = IndicatorAmber
                    ),
                    title = {
                        RacingStripeHeader(
                            title = "CB350 GARAGE",
                            subtitle = "Service, Fuel & Parking"
                        )
                    },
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
                TabRow(
                    selectedTabIndex = garageTab,
                    containerColor = AsphaltSurface,
                    contentColor = WarmIvory,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[garageTab]),
                            color = HondaCrimson
                        )
                    },
                    divider = { HorizontalDivider(color = ChromeBorder) }
                ) {
                    Tab(
                        selected = garageTab == 0,
                        onClick = { garageTab = 0 },
                        selectedContentColor = IndicatorAmber,
                        unselectedContentColor = MutedSteel,
                        text = { Text("Odo & Service", fontWeight = FontWeight.SemiBold) }
                    )
                    Tab(
                        selected = garageTab == 1,
                        onClick = { garageTab = 1 },
                        selectedContentColor = IndicatorAmber,
                        unselectedContentColor = MutedSteel,
                        text = { Text("Fuel", fontWeight = FontWeight.SemiBold) }
                    )
                    Tab(
                        selected = garageTab == 2,
                        onClick = { garageTab = 2 },
                        selectedContentColor = IndicatorAmber,
                        unselectedContentColor = MutedSteel,
                        text = { Text("Parking", fontWeight = FontWeight.SemiBold) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (garageTab) {
                0 -> OdometerServiceSection(viewModel = viewModel)
                1 -> FuelSection(viewModel = viewModel)
                2 -> ParkingSection(parkingSpots = parkingSpots, onDeleteSpot = { viewModel.deleteParkingSpot(it) })
            }
        }
    }
}
