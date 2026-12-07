package com.example.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.RideViewModel
import com.example.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RideDashboardScreen(viewModel: RideViewModel) {
    val context = LocalContext.current
    val isRideActive by viewModel.isRideActive.collectAsState()
    val currentSpeed by viewModel.currentSpeed.collectAsState()
    val distanceMeters by viewModel.distanceMeters.collectAsState()
    val movingSeconds by viewModel.movingSeconds.collectAsState()
    val maxSpeedKmh by viewModel.maxSpeedKmh.collectAsState()
    val gpsAccuracy by viewModel.gpsAccuracy.collectAsState()
    val isBikeConnected by viewModel.isBikeConnected.collectAsState()
    val graceCountdown by viewModel.graceCountdown.collectAsState()

    val distanceKm = distanceMeters / 1000.0
    val movingMin = movingSeconds / 60

    val avgSpeed = if (movingSeconds > 0) {
        val hours = movingSeconds / 3600.0
        if (hours > 0) (distanceKm / hours).toFloat() else 0f
    } else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            RacingStripeHeader(
                title = "CB350RS COCKPIT",
                subtitle = if (isRideActive) "Telemetry recording active" else "Ignition standby"
            )
        }

        item {
            // Telltale Status Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val bikeLabel = when {
                    isBikeConnected -> "BIKE LINKED"
                    graceCountdown != null -> "PARK CHECK ${graceCountdown}s"
                    else -> "BIKE OFFLINE"
                }
                val bikeColor = when {
                    isBikeConnected -> GaugeGreen
                    graceCountdown != null -> IndicatorAmber
                    else -> HondaCrimson
                }
                BikeTelltalePill(
                    label = bikeLabel,
                    dotColor = bikeColor,
                    modifier = Modifier.weight(1f)
                )

                val gpsGood = gpsAccuracy <= 25f
                val gpsLabel = if (gpsAccuracy > 500f) "GPS NO FIX" else "GPS %.1fm".format(gpsAccuracy)
                BikeTelltalePill(
                    label = gpsLabel,
                    dotColor = if (gpsGood) IndicatorAmber else HondaCrimson
                )
            }
        }

        if (gpsAccuracy > 500f) {
            item {
                BikeInstrumentCard(
                    containerColor = CrimsonContainer,
                    borderColor = HondaCrimson.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Location / GPS is off",
                            color = WarmIvory,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = IndicatorAmber,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Enable GPS", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            // Classic Round Retro-Modern Speedometer Cluster
            ClassicSpeedometerDial(
                speedKmh = currentSpeed,
                isRideActive = isRideActive,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            // 2x2 Classic Instrument Telemetry Pods
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = "DISTANCE",
                    value = "%.2f".format(distanceKm),
                    unit = "KM",
                    accentColor = IndicatorAmber,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "MOVING TIME",
                    value = "%02d:%02d".format(movingMin / 60, movingMin % 60),
                    unit = "HH:MM",
                    accentColor = WarmIvory,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = "AVG SPEED",
                    value = "%.1f".format(avgSpeed),
                    unit = "KM/H",
                    accentColor = ChromeSilver,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "MAX SPEED",
                    value = "%.1f".format(maxSpeedKmh),
                    unit = "KM/H",
                    accentColor = HondaCrimson,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            // Ignition Start / Stop Ride Button
            Button(
                onClick = {
                    if (isRideActive) viewModel.stopRide() else viewModel.startManualRide()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (isRideActive) CrimsonBright else IndicatorAmber.copy(alpha = 0.65f)
                ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRideActive) HondaCrimson else ElevatedChrome,
                    contentColor = WarmIvory
                )
            ) {
                Icon(
                    imageVector = if (isRideActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = if (isRideActive) WarmIvory else IndicatorAmber
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isRideActive) "STOP RIDE" else "START MANUAL RIDE",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
            }
        }

        item {
            // Battery Optimization Hint Card
            BikeInstrumentCard(containerColor = AsphaltSurface) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BatteryChargingFull,
                            contentDescription = null,
                            tint = IndicatorAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Background GPS Reliability",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmIvory
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Disable battery optimization for CB350 Link to keep GPS tracking smooth with the screen locked.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSteel
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            try {
                                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                            } catch (e: Exception) {}
                        },
                        border = BorderStroke(1.dp, ChromeBorder),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Open Battery Settings", color = ChromeSilver)
                    }
                }
            }
        }
    }
}

@Composable
fun ClassicSpeedometerDial(
    speedKmh: Float,
    isRideActive: Boolean,
    modifier: Modifier = Modifier
) {
    val maxGaugeSpeed = 160f
    val clampedSpeed = speedKmh.coerceIn(0f, maxGaugeSpeed)
    val animatedSpeed by animateFloatAsState(
        targetValue = clampedSpeed,
        animationSpec = tween(durationMillis = 350),
        label = "speedNeedle"
    )

    BikeInstrumentCard(
        modifier = modifier,
        containerColor = AsphaltSurface,
        borderColor = ChromeBorder
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(230.dp)) {
                val diameter = size.minDimension
                val radius = diameter / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                // Outer brushed-chrome bezel ring
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFF4B5263),
                            Color(0xFF9CA3AF),
                            Color(0xFF2D313B),
                            Color(0xFF7B8292),
                            Color(0xFF4B5263)
                        )
                    ),
                    radius = radius - 3.dp.toPx(),
                    center = center,
                    style = Stroke(width = 5.dp.toPx())
                )

                // Inner matte dial face
                drawCircle(
                    color = Color(0xFF0E1014),
                    radius = radius - 8.dp.toPx(),
                    center = center
                )

                val startAngle = 145f
                val totalSweep = 250f
                val arcInset = 18.dp.toPx()
                val arcSize = Size(diameter - arcInset * 2, diameter - arcInset * 2)
                val arcTopLeft = Offset(arcInset, arcInset)

                // Base dark track arc
                drawArc(
                    color = Color(0xFF232732),
                    startAngle = startAngle,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                )

                // Redline accent arc (110 - 160 km/h)
                val redStartFraction = 110f / maxGaugeSpeed
                drawArc(
                    color = HondaCrimson.copy(alpha = 0.35f),
                    startAngle = startAngle + totalSweep * redStartFraction,
                    sweepAngle = totalSweep * (1f - redStartFraction),
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                )

                // Active speed progress arc
                val sweepFraction = (animatedSpeed / maxGaugeSpeed).coerceIn(0f, 1f)
                if (sweepFraction > 0.005f) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(IndicatorAmber, AmberGlow, HondaCrimson)
                        ),
                        startAngle = startAngle,
                        sweepAngle = totalSweep * sweepFraction,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Radial gauge ticks (0..160 step 10)
                val tickOuter = radius - 30.dp.toPx()
                for (spd in 0..160 step 10) {
                    val frac = spd / maxGaugeSpeed
                    val angleDeg = startAngle + totalSweep * frac
                    val rad = Math.toRadians(angleDeg.toDouble())
                    val isMajor = spd % 20 == 0
                    val tickLen = if (isMajor) 10.dp.toPx() else 5.dp.toPx()
                    val innerR = tickOuter - tickLen
                    val startPt = Offset(
                        x = center.x + (innerR * cos(rad)).toFloat(),
                        y = center.y + (innerR * sin(rad)).toFloat()
                    )
                    val endPt = Offset(
                        x = center.x + (tickOuter * cos(rad)).toFloat(),
                        y = center.y + (tickOuter * sin(rad)).toFloat()
                    )
                    drawLine(
                        color = when {
                            spd >= 120 -> HondaCrimson
                            isMajor -> ChromeSilver
                            else -> MutedSteel.copy(alpha = 0.55f)
                        },
                        start = startPt,
                        end = endPt,
                        strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Classic crimson pointer tip along the outer ring
                val needleDeg = startAngle + totalSweep * sweepFraction
                val needleRad = Math.toRadians(needleDeg.toDouble())
                val tipOuter = radius - 14.dp.toPx()
                val tipInner = radius - 34.dp.toPx()
                drawLine(
                    color = HondaCrimson,
                    start = Offset(
                        x = center.x + (tipInner * cos(needleRad)).toFloat(),
                        y = center.y + (tipInner * sin(needleRad)).toFloat()
                    ),
                    end = Offset(
                        x = center.x + (tipOuter * cos(needleRad)).toFloat(),
                        y = center.y + (tipOuter * sin(needleRad)).toFloat()
                    ),
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Center Digital Readout
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isRideActive) "● REC" else "STANDBY",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isRideActive) CrimsonBright else MutedSteel,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "%.1f".format(speedKmh),
                    fontSize = 46.sp,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.ExtraBold,
                    color = WarmIvory
                )
                Text(
                    text = "KM/H",
                    style = MaterialTheme.typography.labelMedium,
                    color = IndicatorAmber
                )
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    unit: String,
    accentColor: Color = WarmIvory,
    modifier: Modifier = Modifier
) {
    BikeInstrumentCard(
        modifier = modifier,
        containerColor = GunmetalSurface,
        borderColor = ChromeBorder
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSteel
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor
                )
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSteel,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
    }
}
