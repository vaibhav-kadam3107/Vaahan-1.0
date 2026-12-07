package com.example.ui

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattService
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ConnectViewModel
import com.example.ble.BikeInfo
import com.example.ble.ConnectionState
import com.example.ble.LogEntry
import com.example.ble.Uuids
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectedScreen(
    device: BluetoothDevice,
    viewModel: ConnectViewModel,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    val connectionState by viewModel.connectionState.collectAsState()
    val bondState by viewModel.bondState.collectAsState()
    val rssi by viewModel.rssi.collectAsState()
    val bikeInfo by viewModel.bikeInfo.collectAsState()
    val services by viewModel.discoveredServices.collectAsState()
    val logs by viewModel.logs.collectAsState()

    LaunchedEffect(device) {
        viewModel.connect(device)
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
                        actionIconContentColor = IndicatorAmber
                    ),
                    title = { Text(device.name ?: "Honda Meter", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        when (connectionState) {
                            ConnectionState.CONNECTED, ConnectionState.READING -> {
                                IconButton(onClick = { viewModel.disconnect() }) {
                                    Icon(Icons.Default.Close, contentDescription = "Disconnect", tint = CrimsonBright)
                                }
                            }
                            ConnectionState.DISCONNECTED, ConnectionState.ERROR -> {
                                IconButton(onClick = { viewModel.reconnect() }) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Connect", tint = IndicatorAmber)
                                }
                            }
                            else -> {}
                        }
                    }
                )
                HorizontalDivider(color = ChromeBorder)
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = ChromeBorder)
                NavigationBar(containerColor = AsphaltSurface, tonalElevation = 0.dp) {
                    val navColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = WarmIvory,
                        selectedTextColor = IndicatorAmber,
                        indicatorColor = CrimsonContainer,
                        unselectedIconColor = MutedSteel,
                        unselectedTextColor = MutedSteel
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Info, contentDescription = null) },
                        label = { Text("Status") },
                        selected = selectedTab == 0,
                        colors = navColors,
                        onClick = { selectedTab = 0 }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.List, contentDescription = null) },
                        label = { Text("GATT (${services.size})") },
                        selected = selectedTab == 1,
                        colors = navColors,
                        onClick = { selectedTab = 1 }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.History, contentDescription = null) },
                        label = { Text("Log (${logs.size})") },
                        selected = selectedTab == 2,
                        colors = navColors,
                        onClick = { selectedTab = 2 }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> StatusTab(device, connectionState, bondState, rssi, bikeInfo, viewModel)
                1 -> GattTab(services)
                2 -> LogTab(logs, viewModel)
            }
        }
    }
}

@Composable
fun StatusTab(
    device: BluetoothDevice,
    connectionState: ConnectionState,
    bondState: Int,
    rssi: Int,
    bikeInfo: BikeInfo,
    viewModel: ConnectViewModel
) {
    val bondStr = when (bondState) {
        BluetoothDevice.BOND_BONDED -> "Bonded"
        BluetoothDevice.BOND_BONDING -> "Bonding..."
        else -> "None"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BikeInstrumentCard(containerColor = GunmetalSurface) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CONNECTION STATUS",
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmIvory
                        )
                        val stateColor = when (connectionState) {
                            ConnectionState.CONNECTED -> GaugeGreen
                            ConnectionState.READING, ConnectionState.DISCOVERING, ConnectionState.CONNECTING, ConnectionState.BONDING -> IndicatorAmber
                            ConnectionState.ERROR -> CrimsonBright
                            else -> MutedSteel
                        }
                        BikeTelltalePill(
                            label = connectionState.name,
                            dotColor = stateColor,
                            containerColor = AsphaltSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = "Device: ${device.name ?: "Unknown"} (${device.address})", style = MaterialTheme.typography.bodyMedium, color = ChromeSilver)
                    Text(text = "Bond State: $bondStr", style = MaterialTheme.typography.bodyMedium, color = ChromeSilver)
                    if (rssi != 0) {
                        Text(text = "RSSI: $rssi dBm", style = MaterialTheme.typography.bodyMedium, color = IndicatorAmber)
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (connectionState == ConnectionState.CONNECTED || connectionState == ConnectionState.READING) {
                            Button(
                                onClick = { viewModel.reread() },
                                colors = ButtonDefaults.buttonColors(containerColor = HondaCrimson),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Re-read Values", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { viewModel.disconnect() },
                                border = BorderStroke(1.dp, ChromeBorder),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Disconnect", color = ChromeSilver)
                            }
                        } else if (connectionState == ConnectionState.DISCONNECTED || connectionState == ConnectionState.ERROR) {
                            Button(
                                onClick = { viewModel.reconnect() },
                                colors = ButtonDefaults.buttonColors(containerColor = HondaCrimson),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Connect", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        item {
            BikeInstrumentCard(containerColor = AsphaltSurface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "BIKE & METER TELEMETRY",
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleMedium,
                        color = WarmIvory
                    )
                    HorizontalDivider(color = ChromeBorder)

                    InfoRow("Model", bikeInfo.modelDescription)
                    InfoRow("Vehicle Type", bikeInfo.vehicleTypeDescription)
                    InfoRow("Fuel Type (Category)", bikeInfo.categoryDescription)
                    InfoRow("Display Capability", bikeInfo.displayCapabilityDescription)
                    InfoRow("Destination", bikeInfo.destinationDescription)
                    InfoRow("DFU Firmware Version", bikeInfo.dfuFirmwareVersion ?: "—")
                    InfoRow("Meter Battery Level", bikeInfo.batteryLevel?.let { "$it%" } ?: "—")
                    InfoRow("Manufacturer", bikeInfo.manufacturer ?: "—")
                    InfoRow("Model Number", bikeInfo.modelNumber ?: "—")
                    InfoRow("Serial Number", bikeInfo.serialNumber ?: "—")
                    InfoRow("Hardware Rev", bikeInfo.hardwareRevision ?: "—")
                    InfoRow("Firmware Rev", bikeInfo.firmwareRevision ?: "—")
                    InfoRow("Software Rev", bikeInfo.softwareRevision ?: "—")
                }
            }
        }

        item {
            // Disclaimer footer
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Speed, RPM, fuel level and odometer are not available over this Bluetooth link.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = WarmIvory)
    }
}

@Composable
fun GattTab(services: List<BluetoothGattService>) {
    if (services.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No services discovered yet or still connecting...")
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(services) { service ->
            ServiceItem(service = service)
        }
    }
}

@Composable
fun ServiceItem(service: BluetoothGattService) {
    var expanded by remember { mutableStateOf(false) }
    val sUuid = service.uuid
    val serviceName = Uuids.getServiceName(sUuid) ?: "Unknown Service"
    val isNotTouched = sUuid == Uuids.SERVICE_HID ||
            sUuid == Uuids.SERVICE_DFU ||
            sUuid == Uuids.SERVICE_UNKNOWN_1 ||
            sUuid == Uuids.SERVICE_UNKNOWN_2 ||
            sUuid == Uuids.SERVICE_UNKNOWN_3 ||
            sUuid == Uuids.SERVICE_SECURITY

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = serviceName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                    Text(text = sUuid.toString(), style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                }
                if (isNotTouched) {
                    Badge(containerColor = MaterialTheme.colorScheme.tertiary) {
                        Text(text = "not touched", color = MaterialTheme.colorScheme.onTertiary)
                    }
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null
                    )
                }
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(8.dp))
                Divider()
                Spacer(modifier = Modifier.height(8.dp))
                service.characteristics.forEach { characteristic ->
                    CharacteristicItem(characteristic = characteristic)
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
fun CharacteristicItem(characteristic: BluetoothGattCharacteristic) {
    val cUuid = characteristic.uuid
    val charName = Uuids.getHumanName(cUuid) ?: "Unknown Characteristic"
    val props = mutableListOf<String>()
    val p = characteristic.properties
    if ((p and BluetoothGattCharacteristic.PROPERTY_READ) != 0) props.add("READ")
    if ((p and BluetoothGattCharacteristic.PROPERTY_WRITE) != 0) props.add("WRITE")
    if ((p and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) props.add("WRITE_NO_RESP")
    if ((p and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0) props.add("NOTIFY")
    if ((p and BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0) props.add("INDICATE")

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(text = charName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
            Text(text = cUuid.toString(), style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                props.forEach { prop ->
                    Badge { Text(text = prop, fontSize = 10.sp) }
                }
            }
        }
    }
}

@Composable
fun LogTab(logs: List<LogEntry>, viewModel: ConnectViewModel) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Live Operation Log", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val fullText = logs.joinToString("\n") { "${it.timestamp} - ${it.message}" }
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("GATT Logs", fullText))
                    Toast.makeText(context, "Logs copied to clipboard", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Copy All")
                }
                OutlinedButton(onClick = { viewModel.clearLogs() }) {
                    Text("Clear")
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (logs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No logs recorded yet.")
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(logs) { entry ->
                    Text(
                        text = "[${entry.timestamp}] ${entry.message}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}
