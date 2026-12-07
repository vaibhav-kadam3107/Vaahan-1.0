package com.example.ui.garage

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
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
            // Virtual Odometer Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = "VIRTUAL ODOMETER", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "%.1f km".format(virtualOdo),
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Starting: %.1f km | Factor: %.2f".format(startingOdo, calFactor),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { showSetupDialog = true }) {
                            Text("Set Starting Odo")
                        }
                        Button(onClick = { showCalibrateDialog = true }) {
                            Text("Calibrate")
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
                Text(text = "Service Reminders", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { showAddServiceDialog = true }) {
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
            onDismissRequest = { showSetupDialog = false },
            title = { Text("Set Starting Odometer") },
            text = {
                OutlinedTextField(
                    value = textVal,
                    onValueChange = { textVal = it },
                    label = { Text("Odometer (km)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val d = textVal.toDoubleOrNull()
                    if (d != null) {
                        viewModel.setStartingOdometer(d)
                        showSetupDialog = false
                    }
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showSetupDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showCalibrateDialog) {
        var textVal by remember { mutableStateOf(virtualOdo.toString()) }
        AlertDialog(
            onDismissRequest = { showCalibrateDialog = false },
            title = { Text("Calibrate Odometer") },
            text = {
                Column {
                    Text("Enter the real odometer reading currently displayed on your bike's meter:", style = MaterialTheme.typography.bodyMedium)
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
                Button(onClick = {
                    val d = textVal.toDoubleOrNull()
                    if (d != null) {
                        viewModel.calibrateOdometer(d)
                        showCalibrateDialog = false
                    }
                }) {
                    Text("Calibrate")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCalibrateDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddServiceDialog) {
        var name by remember { mutableStateOf("") }
        var kmInterval by remember { mutableStateOf("") }
        var monthInterval by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddServiceDialog = false },
            title = { Text("Add Service Reminder") },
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
                Button(onClick = {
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
                }) {
                    Text("Add")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddServiceDialog = false }) { Text("Cancel") }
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
    val badgeColor = when (statusResult.status) {
        ServiceStatus.OK -> MaterialTheme.colorScheme.primary
        ServiceStatus.DUE_SOON -> MaterialTheme.colorScheme.tertiary
        ServiceStatus.OVERDUE -> MaterialTheme.colorScheme.error
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = item.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Badge(containerColor = badgeColor) {
                    Text(text = statusResult.status.name, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(4.dp))
                }
            }

            Text(text = statusResult.displayText, style = MaterialTheme.typography.bodyMedium)
            Text(text = "Last done at: %.1f km".format(item.lastDoneKm), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)

            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onMarkDone) {
                    Text("Mark as Done")
                }
                OutlinedButton(onClick = onDelete) {
                    Text("Delete")
                }
            }
        }
    }
}
