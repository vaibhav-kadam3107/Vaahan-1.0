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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ble.ScannedDevice
import com.example.ble.Uuids
import com.example.ble.toHex
import com.example.ui.ConnectedScreen
import com.example.ui.theme.MyApplicationTheme

sealed class AppScreen {
    object Scan : AppScreen()
    data class Connected(val device: BluetoothDevice, val scannedDevice: ScannedDevice) : AppScreen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Scan) }
                val connectViewModel: ConnectViewModel = viewModel()

                when (val screen = currentScreen) {
                    is AppScreen.Scan -> {
                        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                            ScanScreen(
                                modifier = Modifier.padding(innerPadding),
                                onDeviceSelected = { scannedDev ->
                                    val bluetoothManager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
                                    val btAdapter = bluetoothManager.adapter
                                    val btDevice = btAdapter?.getRemoteDevice(scannedDev.mac)
                                    if (btDevice != null) {
                                        currentScreen = AppScreen.Connected(btDevice, scannedDev)
                                    }
                                }
                            )
                        }
                    }
                    is AppScreen.Connected -> {
                        BackHandler {
                            connectViewModel.disconnect()
                            currentScreen = AppScreen.Scan
                        }
                        ConnectedScreen(
                            device = screen.device,
                            viewModel = connectViewModel,
                            onBack = {
                                connectViewModel.disconnect()
                                currentScreen = AppScreen.Scan
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(
    modifier: Modifier = Modifier,
    viewModel: ScanViewModel = viewModel(),
    onDeviceSelected: (ScannedDevice) -> Unit
) {
    val context = LocalContext.current
    val isScanning by viewModel.isScanning.collectAsState()
    val scanError by viewModel.scanError.collectAsState()
    val devices by viewModel.devices.collectAsState()
    val nameHints by viewModel.nameHints.collectAsState()
    val onlyLikely by viewModel.onlyLikelyMatches.collectAsState()

    var hasPermissions by remember {
        mutableStateOf(checkPermissions(context))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasPermissions = results.values.all { it }
    }

    val enableBtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { _ -> }

    // Step 1: runtime permissions. Step 2 (only once granted): ask to enable Bluetooth,
    // because ACTION_REQUEST_ENABLE needs BLUETOOTH_CONNECT on Android 12+.
    LaunchedEffect(hasPermissions) {
        if (!hasPermissions) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
            )
            return@LaunchedEffect
        }

        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val adapter = bluetoothManager.adapter
        if (adapter != null && !adapter.isEnabled) {
            enableBtLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "CB350 Link - Milestone 2",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Tap a Honda Meter card to connect and read GATT services",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    if (!hasPermissions) {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.BLUETOOTH_SCAN,
                                Manifest.permission.BLUETOOTH_CONNECT
                            )
                        )
                    } else {
                        viewModel.toggleScan()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isScanning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = if (isScanning) Icons.Default.Refresh else Icons.Default.Bluetooth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = if (isScanning) "Stop Scan" else "Start Scan")
            }

            Text(
                text = "${devices.size} devices found",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Note: Android limits BLE scanning to ~5 scan starts per 30 seconds.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline
        )

        if (scanError != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = scanError ?: "",
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = nameHints,
            onValueChange = { viewModel.updateNameHints(it) },
            label = { Text("Name Hints (comma-separated)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Only show likely bike matches", style = MaterialTheme.typography.bodyMedium)
            Switch(
                checked = onlyLikely,
                onCheckedChange = { viewModel.setOnlyLikelyMatches(it) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Divider()
        Spacer(modifier = Modifier.height(12.dp))

        if (devices.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isScanning) "Scanning for BLE devices..." else "Tap 'Start Scan' to begin",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(devices, key = { it.mac }) { device ->
                    DeviceCard(device = device, onClick = { onDeviceSelected(device) })
                }
            }
        }
    }
}

@Composable
fun DeviceCard(device: ScannedDevice, onClick: () -> Unit) {
    val isHondaMeter = (device.name?.startsWith("HONDA BTU", ignoreCase = true) == true) ||
            device.serviceUuids.any { it.equals(Uuids.SERVICE_VEHICLE_INFO.toString(), ignoreCase = true) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (isHondaMeter || device.isLikelyBike)
                MaterialTheme.colorScheme.primaryContainer
            else
                MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = device.name?.takeIf { it.isNotBlank() } ?: "(no name)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isHondaMeter || device.isLikelyBike) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isHondaMeter) {
                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                        Text(text = "HONDA METER", color = MaterialTheme.colorScheme.onPrimary)
                    }
                } else if (device.isLikelyBike) {
                    Badge(containerColor = MaterialTheme.colorScheme.secondary) {
                        Text(text = "Likely Bike", color = MaterialTheme.colorScheme.onSecondary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "MAC: ${device.mac}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
            Text(text = "RSSI: ${device.rssi} dBm | Connectable: ${device.isConnectable}", style = MaterialTheme.typography.bodySmall)

            if (device.serviceUuids.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "Service UUIDs:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                device.serviceUuids.forEach { uuid ->
                    Text(text = " - $uuid", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                }
            }

            if (device.manufacturerData.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "Manufacturer Data:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                device.manufacturerData.forEach { (companyId, data) ->
                    Text(text = " ID $companyId: 0x${data.toHex()}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "Raw Advert: 0x${device.rawBytes.toHex()}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
        }
    }
}

fun checkPermissions(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val scanGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
        val connectGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        return scanGranted && connectGranted
    }
    return true
}
