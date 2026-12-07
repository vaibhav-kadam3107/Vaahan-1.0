package com.example.ui.garage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.GarageViewModel
import com.example.data.FuelEntry
import com.example.garage.calculator.MileageCalculator
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuelSection(viewModel: GarageViewModel) {
    val entries by viewModel.fuelEntries.collectAsState()
    val virtualOdo by viewModel.virtualOdometer.collectAsState()
    val summary = remember(entries) { MileageCalculator.calculate(entries) }

    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Fuel & Mileage Tracker", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                Button(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Fill-up")
                }
            }
        }

        item {
            // Summary Cards Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FuelSummaryCard(
                    title = "Avg Mileage",
                    value = summary.averageKmpl?.let { "%.1f km/l".format(it) } ?: "Need 2 full",
                    modifier = Modifier.weight(1f)
                )
                FuelSummaryCard(
                    title = "Cost / km",
                    value = summary.costPerKm?.let { "₹%.2f".format(it) } ?: "—",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FuelSummaryCard(
                    title = "Spent (Month)",
                    value = "₹%.0f".format(summary.totalSpentThisMonth),
                    modifier = Modifier.weight(1f)
                )
                FuelSummaryCard(
                    title = "Litres (Month)",
                    value = "%.1f L".format(summary.totalLitresThisMonth),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (summary.fillUpsWithKmpl.isNotEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "Mileage Trend (km/l)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        FuelChart(fillUps = summary.fillUpsWithKmpl)
                    }
                }
            }
        }

        item {
            Text(text = "Fill-up History", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }

        if (entries.isEmpty()) {
            item {
                Text(text = "No fuel entries yet. Tap 'Add Fill-up' to start.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
            }
        } else {
            items(entries, key = { it.id }) { entry ->
                FuelEntryCard(entry = entry, onDelete = { viewModel.deleteFuelEntry(entry.id) })
            }
        }
    }

    if (showAddDialog) {
        var odoVal by remember { mutableStateOf(virtualOdo.toString()) }
        var litresVal by remember { mutableStateOf("") }
        var priceVal by remember { mutableStateOf("") }
        var costVal by remember { mutableStateOf("") }
        var fullTank by remember { mutableStateOf(true) }
        var notesVal by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Fuel Fill-up") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = odoVal,
                        onValueChange = { odoVal = it },
                        label = { Text("Odometer (km)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = litresVal,
                        onValueChange = {
                            litresVal = it
                            val l = it.toDoubleOrNull()
                            val p = priceVal.toDoubleOrNull()
                            if (l != null && p != null) {
                                costVal = (l * p).toString()
                            }
                        },
                        label = { Text("Litres") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = priceVal,
                        onValueChange = {
                            priceVal = it
                            val l = litresVal.toDoubleOrNull()
                            val p = it.toDoubleOrNull()
                            if (l != null && p != null) {
                                costVal = (l * p).toString()
                            }
                        },
                        label = { Text("Price per Litre (₹)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = costVal,
                        onValueChange = {
                            costVal = it
                            val c = it.toDoubleOrNull()
                            val l = litresVal.toDoubleOrNull()
                            if (c != null && l != null && l > 0) {
                                priceVal = (c / l).toString()
                            }
                        },
                        label = { Text("Total Cost (₹)") },
                        singleLine = true
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Full Tank?")
                        Switch(checked = fullTank, onCheckedChange = { fullTank = it })
                    }
                    OutlinedTextField(
                        value = notesVal,
                        onValueChange = { notesVal = it },
                        label = { Text("Notes (optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val odo = odoVal.toDoubleOrNull() ?: 0.0
                    val lit = litresVal.toDoubleOrNull() ?: 0.0
                    val cost = costVal.toDoubleOrNull() ?: (lit * (priceVal.toDoubleOrNull() ?: 0.0))
                    val price = priceVal.toDoubleOrNull() ?: if (lit > 0) cost / lit else 0.0

                    if (lit > 0) {
                        viewModel.insertFuelEntry(
                            FuelEntry(
                                dateTime = System.currentTimeMillis(),
                                odometerKm = odo,
                                litres = lit,
                                pricePerLitre = price,
                                totalCost = cost,
                                fullTank = fullTank,
                                notes = notesVal.ifBlank { null }
                            )
                        )
                        showAddDialog = false
                    }
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun FuelSummaryCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun FuelChart(fillUps: List<Pair<FuelEntry, Double>>) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val kmpls = fillUps.map { it.second }
    val maxKmpl = kmpls.maxOrNull() ?: 50.0
    val minKmpl = kmpls.minOrNull() ?: 0.0

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .padding(8.dp)
    ) {
        if (kmpls.size < 2) return@Canvas
        val widthStep = size.width / (kmpls.size - 1)
        val heightRange = maxOf(1.0, maxKmpl - minKmpl)

        val path = Path()
        kmpls.forEachIndexed { index, kmpl ->
            val x = index * widthStep
            val y = size.height - ((kmpl - minKmpl) / heightRange * size.height).toFloat()
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(color = primaryColor, radius = 4.dp.toPx(), center = Offset(x, y))
        }
        drawPath(path = path, color = primaryColor, style = Stroke(width = 2.dp.toPx()))
    }
}

@Composable
fun FuelEntryCard(entry: FuelEntry, onDelete: () -> Unit) {
    val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = dateFormat.format(Date(entry.dateTime)), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                    if (entry.fullTank) {
                        Badge { Text("Full") }
                    }
                }
                Text(text = "Odo: %.1f km | Litres: %.1f L | Cost: ₹%.0f".format(entry.odometerKm, entry.litres, entry.totalCost), style = MaterialTheme.typography.bodySmall)
                if (!entry.notes.isNullOrBlank()) {
                    Text(text = "Note: ${entry.notes}", style = MaterialTheme.typography.labelSmall)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}
