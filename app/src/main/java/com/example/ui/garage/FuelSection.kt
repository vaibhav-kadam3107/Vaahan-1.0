package com.example.ui.garage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.GarageViewModel
import com.example.data.FuelEntry
import com.example.garage.calculator.MileageCalculator
import com.example.ui.theme.*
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
                Text(
                    text = "FUEL & MILEAGE",
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.titleMedium,
                    color = WarmIvory
                )
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HondaCrimson,
                        contentColor = WarmIvory
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Fill-up", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FuelSummaryCard(
                    title = "AVG MILEAGE",
                    value = summary.averageKmpl?.let { "%.1f km/l".format(it) } ?: "Need 2 full",
                    accentColor = IndicatorAmber,
                    modifier = Modifier.weight(1f)
                )
                FuelSummaryCard(
                    title = "COST / KM",
                    value = summary.costPerKm?.let { "₹%.2f".format(it) } ?: "—",
                    accentColor = WarmIvory,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FuelSummaryCard(
                    title = "SPENT (MONTH)",
                    value = "₹%.0f".format(summary.totalSpentThisMonth),
                    accentColor = ChromeSilver,
                    modifier = Modifier.weight(1f)
                )
                FuelSummaryCard(
                    title = "LITRES (MONTH)",
                    value = "%.1f L".format(summary.totalLitresThisMonth),
                    accentColor = ChromeSilver,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (summary.fillUpsWithKmpl.isNotEmpty()) {
            item {
                BikeInstrumentCard(containerColor = GunmetalSurface) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "MILEAGE TREND (KM/L)",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSteel
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        FuelChart(fillUps = summary.fillUpsWithKmpl)
                    }
                }
            }
        }

        item {
            Text(
                text = "FILL-UP HISTORY",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium,
                color = MutedSteel
            )
        }

        if (entries.isEmpty()) {
            item {
                BikeInstrumentCard(containerColor = AsphaltSurface) {
                    Text(
                        text = "No fuel entries yet. Tap 'Add Fill-up' to start tracking mileage.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSteel,
                        modifier = Modifier.padding(16.dp)
                    )
                }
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
            containerColor = GunmetalSurface,
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Fuel Fill-up", color = WarmIvory) },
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
                        Text("Full Tank?", color = WarmIvory)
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
                Button(
                    onClick = {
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
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HondaCrimson)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddDialog = false }) { Text("Cancel", color = ChromeSilver) }
            }
        )
    }
}

@Composable
fun FuelSummaryCard(
    title: String,
    value: String,
    accentColor: Color = WarmIvory,
    modifier: Modifier = Modifier
) {
    BikeInstrumentCard(
        modifier = modifier,
        containerColor = GunmetalSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(text = title, style = MaterialTheme.typography.labelSmall, color = MutedSteel)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor
            )
        }
    }
}

@Composable
fun FuelChart(fillUps: List<Pair<FuelEntry, Double>>) {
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

        // Subtle horizontal gauge gridlines
        for (i in 0..2) {
            val gy = size.height * (i / 2f)
            drawLine(
                color = ChromeBorder,
                start = Offset(0f, gy),
                end = Offset(size.width, gy),
                strokeWidth = 1.dp.toPx()
            )
        }

        val path = Path()
        kmpls.forEachIndexed { index, kmpl ->
            val x = index * widthStep
            val y = size.height - ((kmpl - minKmpl) / heightRange * size.height).toFloat()
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(color = IndicatorAmber, radius = 4.5.dp.toPx(), center = Offset(x, y))
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(listOf(IndicatorAmber, HondaCrimson)),
            style = Stroke(width = 2.5.dp.toPx())
        )
    }
}

@Composable
fun FuelEntryCard(entry: FuelEntry, onDelete: () -> Unit) {
    val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    BikeInstrumentCard(containerColor = AsphaltSurface) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dateFormat.format(Date(entry.dateTime)),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmIvory
                    )
                    if (entry.fullTank) {
                        BikeTelltalePill(
                            label = "FULL",
                            dotColor = GaugeGreen,
                            containerColor = GunmetalSurface
                        )
                    }
                }
                Text(
                    text = "Odo: %.1f km  •  %.1f L  •  ₹%.0f".format(entry.odometerKm, entry.litres, entry.totalCost),
                    style = MaterialTheme.typography.bodySmall,
                    color = ChromeSilver
                )
                if (!entry.notes.isNullOrBlank()) {
                    Text(
                        text = "Note: ${entry.notes}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSteel
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CrimsonBright)
            }
        }
    }
}
