package com.example.ui.garage

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.GarageViewModel
import com.example.data.ServiceItem
import com.example.garage.calculator.ServiceStatus
import com.example.garage.calculator.ServiceStatusCalculator
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OdometerServiceSection(viewModel: GarageViewModel) {
    val virtualOdo by viewModel.virtualOdometer.collectAsState()
    val startingOdo by viewModel.startingOdometer.collectAsState()
    val calFactor by viewModel.calibrationFactor.collectAsState()
    val serviceItems by viewModel.serviceItems.collectAsState()

    var showSetupDialog by remember { mutableStateOf(false) }
    var showCalibrateDialog by remember { mutableStateOf(false) }
    var showAddServiceDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            BikeInstrumentCard(
                containerColor = GunmetalSurface,
                borderColor = ChromeBorder
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "VIRTUAL ODOMETER",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedSteel
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "%.1f km".format(virtualOdo),
                        fontSize = 38.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = IndicatorAmber
                    )
                    Text(
                        text = "Starting: %.1f km  •  Factor: %.2f".format(startingOdo, calFactor),
                        style = MaterialTheme.typography.bodySmall,
                        color = ChromeSilver
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { showSetupDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HondaCrimson,
                                contentColor = WarmIvory
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Set Starting Odo", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { showCalibrateDialog = true },
                            border = BorderStroke(1.dp, IndicatorAmber.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Calibrate", color = IndicatorAmber, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SERVICE REMINDERS",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSteel
                )
                FilledTonalIconButton(
                    onClick = { showAddServiceDialog = true },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = CrimsonContainer,
                        contentColor = WarmIvory
                    )
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Service Item")
                }
            }
        }

        items(serviceItems, key = { it.id }) { item ->
            ServiceItemCard(
                item = item,
                currentOdometer = virtualOdo,
                onMarkDone = { viewModel.markServiceDone(item, virtualOdo) },
                onDelete = { viewModel.deleteServiceItem(item.id) }
            )
        }
    }

    if (showSetupDialog) {
        var textVal by remember { mutableStateOf(startingOdo.toString()) }
        AlertDialog(
            containerColor = GunmetalSurface,
            onDismissRequest = { showSetupDialog = false },
            title = { Text("Set Starting Odometer", color = WarmIvory) },
            text = {
                OutlinedTextField(
                    value = textVal,
                    onValueChange = { textVal = it },
                    label = { Text("Odometer (km)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val d = textVal.toDoubleOrNull()
                        if (d != null) {
                            viewModel.setStartingOdometer(d)
                            showSetupDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HondaCrimson)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showSetupDialog = false }) { Text("Cancel", color = ChromeSilver) }
            }
        )
    }

    if (showCalibrateDialog) {
        var textVal by remember { mutableStateOf(virtualOdo.toString()) }
        AlertDialog(
            containerColor = GunmetalSurface,
            onDismissRequest = { showCalibrateDialog = false },
            title = { Text("Calibrate Odometer", color = WarmIvory) },
            text = {
                Column {
                    Text(
                        "Enter the real odometer reading currently displayed on your bike's meter:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChromeSilver
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = textVal,
                        onValueChange = { textVal = it },
                        label = { Text("Real Odometer (km)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val d = textVal.toDoubleOrNull()
                        if (d != null) {
                            viewModel.calibrateOdometer(d)
                            showCalibrateDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HondaCrimson)
                ) {
                    Text("Calibrate")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCalibrateDialog = false }) { Text("Cancel", color = ChromeSilver) }
            }
        )
    }

    if (showAddServiceDialog) {
        var name by remember { mutableStateOf("") }
        var kmInterval by remember { mutableStateOf("") }
        var monthInterval by remember { mutableStateOf("") }

        AlertDialog(
            containerColor = GunmetalSurface,
            onDismissRequest = { showAddServiceDialog = false },
            title = { Text("Add Service Reminder", color = WarmIvory) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Service Name (e.g. Engine oil)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = kmInterval,
                        onValueChange = { kmInterval = it },
                        label = { Text("Interval km (optional)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = monthInterval,
                        onValueChange = { monthInterval = it },
                        label = { Text("Interval months (optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            viewModel.insertServiceItem(
                                ServiceItem(
                                    name = name.trim(),
                                    intervalKm = kmInterval.toDoubleOrNull(),
                                    intervalMonths = monthInterval.toIntOrNull(),
                                    lastDoneKm = virtualOdo,
                                    lastDoneDate = System.currentTimeMillis(),
                                    notes = null
                                )
                            )
                            showAddServiceDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HondaCrimson)
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddServiceDialog = false }) { Text("Cancel", color = ChromeSilver) }
            }
        )
    }
}

@Composable
fun ServiceItemCard(
    item: ServiceItem,
    currentOdometer: Double,
    onMarkDone: () -> Unit,
    onDelete: () -> Unit
) {
    val statusResult = ServiceStatusCalculator.calculateStatus(item, currentOdometer)
    val statusColor = when (statusResult.status) {
        ServiceStatus.OK -> GaugeGreen
        ServiceStatus.DUE_SOON -> IndicatorAmber
        ServiceStatus.OVERDUE -> CrimsonBright
    }

    BikeInstrumentCard(
        containerColor = AsphaltSurface,
        borderColor = if (statusResult.status == ServiceStatus.OVERDUE) HondaCrimson.copy(alpha = 0.6f) else ChromeBorder
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.name,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = WarmIvory
                )
                BikeTelltalePill(
                    label = statusResult.status.name.replace('_', ' '),
                    dotColor = statusColor,
                    containerColor = GunmetalSurface
                )
            }

            Text(
                text = statusResult.displayText,
                style = MaterialTheme.typography.bodyMedium,
                color = ChromeSilver
            )
            Text(
                text = "Last done at: %.1f km".format(item.lastDoneKm),
                style = MaterialTheme.typography.bodySmall,
                color = MutedSteel
            )

            Spacer(modifier = Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onMarkDone,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElevatedChrome,
                        contentColor = IndicatorAmber
                    ),
                    border = BorderStroke(1.dp, IndicatorAmber.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Mark as Done", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onDelete,
                    border = BorderStroke(1.dp, ChromeBorder),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Delete", color = MutedSteel)
                }
            }
        }
    }
}
