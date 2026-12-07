package com.example

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.*

sealed class BikeNavScreen {
    object Scan : BikeNavScreen()
    data class Connected(val device: BluetoothDevice) : BikeNavScreen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            com.example.ui.theme.MyApplicationTheme {
                val context = LocalContext.current
                val rideViewModel: RideViewModel = viewModel()
                val connectViewModel: ConnectViewModel = viewModel()
                val garageViewModel: GarageViewModel = viewModel()
                val rides by rideViewModel.rides.collectAsState()

                var selectedNavTab by remember { mutableIntStateOf(0) }
                var bikeScreen by remember { mutableStateOf<BikeNavScreen>(BikeNavScreen.Scan) }
                var selectedHistoryRideId by remember { mutableStateOf<Long?>(null) }

                val permissionsToRequest = mutableListOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { results ->
                    val fineLoc = results[Manifest.permission.ACCESS_FINE_LOCATION] == true
                    val coarseLoc = results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
                    if (fineLoc || coarseLoc) {
                        rideViewModel.initService(context)
                    }
                }

                LaunchedEffect(Unit) {
                    val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (fineGranted || coarseGranted) {
                        rideViewModel.initService(context)
                    } else {
                        permissionLauncher.launch(permissionsToRequest.toTypedArray())
                    }

                    // Daily service-reminder check (see GarageNotificationWorker).
                    androidx.work.WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                        "garage_reminders",
                        androidx.work.ExistingPeriodicWorkPolicy.KEEP,
                        androidx.work.PeriodicWorkRequestBuilder<com.example.service.GarageNotificationWorker>(
                            1, java.util.concurrent.TimeUnit.DAYS
                        ).build()
                    )
                }

                val connectionState by connectViewModel.connectionState.collectAsState()
                LaunchedEffect(connectionState) {
                    val isConnected = connectionState == com.example.ble.ConnectionState.CONNECTED ||
                            connectionState == com.example.ble.ConnectionState.READING
                    rideViewModel.updateBikeConnection(isConnected)
                }

                Scaffold(
                    containerColor = com.example.ui.theme.ObsidianBlack,
                    bottomBar = {
                        Column {
                            HorizontalDivider(color = com.example.ui.theme.ChromeBorder, thickness = 1.dp)
                            NavigationBar(
                                containerColor = com.example.ui.theme.AsphaltSurface,
                                tonalElevation = 0.dp
                            ) {
                                val navColors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = com.example.ui.theme.WarmIvory,
                                    selectedTextColor = com.example.ui.theme.IndicatorAmber,
                                    indicatorColor = com.example.ui.theme.CrimsonContainer,
                                    unselectedIconColor = com.example.ui.theme.MutedSteel,
                                    unselectedTextColor = com.example.ui.theme.MutedSteel
                                )
                                NavigationBarItem(
                                    icon = { Icon(Icons.Default.Speed, contentDescription = null) },
                                    label = { Text("Ride") },
                                    selected = selectedNavTab == 0 && selectedHistoryRideId == null,
                                    colors = navColors,
                                    onClick = {
                                        selectedNavTab = 0
                                        selectedHistoryRideId = null
                                    }
                                )
                                NavigationBarItem(
                                    icon = { Icon(Icons.Default.History, contentDescription = null) },
                                    label = { Text("History") },
                                    selected = selectedNavTab == 1,
                                    colors = navColors,
                                    onClick = {
                                        selectedNavTab = 1
                                        selectedHistoryRideId = null
                                    }
                                )
                                NavigationBarItem(
                                    icon = { Icon(Icons.AutoMirrored.Filled.DirectionsBike, contentDescription = null) },
                                    label = { Text("Bike") },
                                    selected = selectedNavTab == 2,
                                    colors = navColors,
                                    onClick = {
                                        selectedNavTab = 2
                                        selectedHistoryRideId = null
                                    }
                                )
                                NavigationBarItem(
                                    icon = { Icon(Icons.Default.Build, contentDescription = null) },
                                    label = { Text("Garage") },
                                    selected = selectedNavTab == 3,
                                    colors = navColors,
                                    onClick = {
                                        selectedNavTab = 3
                                        selectedHistoryRideId = null
                                    }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        when (selectedNavTab) {
                            0 -> RideDashboardScreen(viewModel = rideViewModel)
                            1 -> {
                                val rideId = selectedHistoryRideId
                                if (rideId != null) {
                                    RideDetailScreen(
                                        rideId = rideId,
                                        viewModel = rideViewModel,
                                        onBack = { selectedHistoryRideId = null }
                                    )
                                } else {
                                    HistoryListScreen(
                                        rides = rides,
                                        onRideClick = { id -> selectedHistoryRideId = id }
                                    )
                                }
                            }
                            2 -> {
                                when (val bScreen = bikeScreen) {
                                    is BikeNavScreen.Scan -> {
                                        ScanScreen(
                                            onDeviceSelected = { scannedDev ->
                                                val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
                                                val btAdapter = bluetoothManager.adapter
                                                val btDevice = btAdapter?.getRemoteDevice(scannedDev.mac)
                                                if (btDevice != null) {
                                                    bikeScreen = BikeNavScreen.Connected(btDevice)
                                                }
                                            }
                                        )
                                    }
                                    is BikeNavScreen.Connected -> {
                                        BackHandler {
                                            connectViewModel.disconnect()
                                            bikeScreen = BikeNavScreen.Scan
                                        }
                                        ConnectedScreen(
                                            device = bScreen.device,
                                            viewModel = connectViewModel,
                                            onBack = {
                                                connectViewModel.disconnect()
                                                bikeScreen = BikeNavScreen.Scan
                                            }
                                        )
                                    }
                                }
                            }
                            3 -> GarageScreen(viewModel = garageViewModel)
                        }
                    }
                }
            }
        }
    }
}
