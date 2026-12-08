package com.example.ui.map

import android.content.Context
import android.graphics.BitmapFactory
import android.location.Geocoder
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RidePointEntity
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.*

private enum class MapTileStyle(val label: String) {
    DARK("Dark"),
    STREET("Street")
}

private object MapTileLoader {
    @Volatile
    private var client: OkHttpClient? = null

    private fun getClient(context: Context): OkHttpClient {
        return client ?: synchronized(this) {
            client ?: OkHttpClient.Builder()
                .cache(Cache(File(context.applicationContext.cacheDir, "osm_map_tiles_v2"), 25L * 1024 * 1024))
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .build()
                .also { client = it }
        }
    }

    suspend fun fetchTile(
        context: Context,
        z: Int,
        x: Int,
        y: Int
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val url = "https://tile.openstreetmap.org/$z/$x/$y.png"
        try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "CB350Link-Android/1.0 (https://github.com/vaibhav-kadam3107)")
                .build()
            getClient(context).newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val bytes = resp.body?.bytes() ?: return@withContext null
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }
        } catch (_: Exception) {
            null
        }
    }
}

private val DarkMapColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -0.299f * 1.05f, -0.587f * 1.05f, -0.114f * 1.05f, 0f, 255f * 1.05f + 6f,
            -0.299f * 1.08f, -0.587f * 1.08f, -0.114f * 1.08f, 0f, 255f * 1.08f + 8f,
            -0.299f * 1.16f, -0.587f * 1.16f, -0.114f * 1.16f, 0f, 255f * 1.16f + 14f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

@Suppress("DEPRECATION")
private suspend fun reverseGeocodeShort(context: Context, lat: Double, lon: Double): String =
    withContext(Dispatchers.IO) {
        val fallback = "%.4f, %.4f".format(lat, lon)
        try {
            if (!Geocoder.isPresent()) return@withContext fallback
            val addr = Geocoder(context).getFromLocation(lat, lon, 1)?.firstOrNull()
                ?: return@withContext fallback
            val parts = listOfNotNull(
                addr.thoroughfare ?: addr.featureName,
                addr.subLocality ?: addr.locality
            ).distinct()
            if (parts.isNotEmpty()) parts.joinToString(", ") else addr.getAddressLine(0) ?: fallback
        } catch (_: Exception) {
            fallback
        }
    }

@Composable
fun RideRouteMapCard(
    points: List<RidePointEntity>,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    BikeInstrumentCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = GunmetalSurface,
        borderColor = ChromeBorder
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Route,
                        contentDescription = null,
                        tint = IndicatorAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "ROUTE MAP",
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleMedium,
                        color = WarmIvory
                    )
                }
                if (points.isNotEmpty()) {
                    BikeTelltalePill(
                        label = "${points.size} PTS",
                        dotColor = GaugeGreen,
                        containerColor = AsphaltSurface
                    )
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianBlack),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = IndicatorAmber)
                }
            } else if (points.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AsphaltSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No GPS route points recorded for this ride.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSteel
                    )
                }
            } else {
                var fromLabel by remember(points) { mutableStateOf("Locating start...") }
                var toLabel by remember(points) { mutableStateOf("Locating destination...") }

                LaunchedEffect(points) {
                    val start = points.first()
                    val end = points.last()
                    fromLabel = reverseGeocodeShort(context, start.lat, start.lon)
                    toLabel = reverseGeocodeShort(context, end.lat, end.lon)
                }

                // From -> To Strip
                Surface(
                    color = AsphaltSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ChromeBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EndpointRow(dotColor = GaugeGreen, tag = "FROM", address = fromLabel)
                        EndpointRow(dotColor = HondaCrimson, tag = "TO", address = toLabel)
                    }
                }

                // Interactive Map Viewport
                var tileStyle by remember { mutableStateOf(MapTileStyle.DARK) }
                var viewportSize by remember { mutableStateOf(IntSize.Zero) }
                var viewport by remember(points) {
                    mutableStateOf(RouteMapMath.computeFitViewport(points, 800f, 600f))
                }
                var initializedFit by remember(points) { mutableStateOf(false) }

                LaunchedEffect(points, viewportSize) {
                    if (!initializedFit && viewportSize.width > 0 && viewportSize.height > 0) {
                        viewport = RouteMapMath.computeFitViewport(
                            points = points,
                            widthPx = viewportSize.width.toFloat(),
                            heightPx = viewportSize.height.toFloat()
                        )
                        initializedFit = true
                    }
                }

                // Tile memory cache keyed by "z/x/y"
                val tileCache = remember { mutableStateMapOf<String, ImageBitmap>() }
                val requestedKeys = remember { mutableSetOf<String>() }

                val intZoom = viewport.zoom.roundToInt().coerceIn(3, 18)
                val (centerWx, centerWy) = RouteMapMath.latLonToWorldPx(
                    viewport.centerLat,
                    viewport.centerLon,
                    intZoom.toDouble()
                )
                val zoomScale = 2.0.pow(viewport.zoom - intZoom).toFloat()

                // Request visible tiles whenever viewport changes
                LaunchedEffect(viewport, viewportSize) {
                    if (viewportSize.width <= 0 || viewportSize.height <= 0) return@LaunchedEffect
                    val halfW = viewportSize.width / (2f * zoomScale)
                    val halfH = viewportSize.height / (2f * zoomScale)
                    val tileSpan = RouteMapMath.TILE_SIZE
                    val maxTileIdx = (1 shl intZoom) - 1

                    val minTx = floor((centerWx - halfW) / tileSpan).toInt().coerceIn(0, maxTileIdx)
                    val maxTx = floor((centerWx + halfW) / tileSpan).toInt().coerceIn(0, maxTileIdx)
                    val minTy = floor((centerWy - halfH) / tileSpan).toInt().coerceIn(0, maxTileIdx)
                    val maxTy = floor((centerWy + halfH) / tileSpan).toInt().coerceIn(0, maxTileIdx)

                    for (tx in minTx..maxTx) {
                        for (ty in minTy..maxTy) {
                            val key = "$intZoom/$tx/$ty"
                            if (!tileCache.containsKey(key) && requestedKeys.add(key)) {
                                scope.launch {
                                    val bmp = MapTileLoader.fetchTile(context, intZoom, tx, ty)
                                    if (bmp != null) {
                                        tileCache[key] = bmp
                                    }
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(290.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianBlack)
                        .onSizeChanged { viewportSize = it }
                        .pointerInput(points) {
                            detectTransformGestures { _, pan, zoomChange, _ ->
                                val current = viewport
                                val newZoom = (current.zoom + ln(zoomChange.toDouble()) / ln(2.0))
                                    .coerceIn(RouteMapMath.MIN_ZOOM, RouteMapMath.MAX_ZOOM)
                                val (cwx, cwy) = RouteMapMath.latLonToWorldPx(
                                    current.centerLat,
                                    current.centerLon,
                                    newZoom
                                )
                                val (newLat, newLon) = RouteMapMath.worldPxToLatLon(
                                    cwx - pan.x,
                                    cwy - pan.y,
                                    newZoom
                                )
                                viewport = MapViewport(newLat, newLon, newZoom)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val canvasW = size.width
                        val canvasH = size.height
                        val screenCx = canvasW / 2f
                        val screenCy = canvasH / 2f

                        // 1. Subtle coordinate grid fallback (always visible even offline)
                        val gridStep = 44.dp.toPx()
                        var gx = 0f
                        while (gx < canvasW) {
                            drawLine(
                                color = ChromeBorder.copy(alpha = 0.22f),
                                start = Offset(gx, 0f),
                                end = Offset(gx, canvasH),
                                strokeWidth = 1f
                            )
                            gx += gridStep
                        }
                        var gy = 0f
                        while (gy < canvasH) {
                            drawLine(
                                color = ChromeBorder.copy(alpha = 0.22f),
                                start = Offset(0f, gy),
                                end = Offset(canvasW, gy),
                                strokeWidth = 1f
                            )
                            gy += gridStep
                        }

                        // 2. Render cached map tiles
                        val tileSpan = RouteMapMath.TILE_SIZE
                        val halfW = canvasW / (2f * zoomScale)
                        val halfH = canvasH / (2f * zoomScale)
                        val maxTileIdx = (1 shl intZoom) - 1
                        val minTx = floor((centerWx - halfW) / tileSpan).toInt().coerceIn(0, maxTileIdx)
                        val maxTx = floor((centerWx + halfW) / tileSpan).toInt().coerceIn(0, maxTileIdx)
                        val minTy = floor((centerWy - halfH) / tileSpan).toInt().coerceIn(0, maxTileIdx)
                        val maxTy = floor((centerWy + halfH) / tileSpan).toInt().coerceIn(0, maxTileIdx)

                        val tileFilter = if (tileStyle == MapTileStyle.DARK) DarkMapColorFilter else null
                        for (tx in minTx..maxTx) {
                            for (ty in minTy..maxTy) {
                                val bmp = tileCache["$intZoom/$tx/$ty"] ?: continue
                                val leftPx = screenCx + ((tx * tileSpan - centerWx) * zoomScale).toFloat()
                                val topPx = screenCy + ((ty * tileSpan - centerWy) * zoomScale).toFloat()
                                val rightPx = screenCx + (((tx + 1) * tileSpan - centerWx) * zoomScale).toFloat()
                                val bottomPx = screenCy + (((ty + 1) * tileSpan - centerWy) * zoomScale).toFloat()
                                drawImage(
                                    image = bmp,
                                    dstOffset = IntOffset(leftPx.roundToInt(), topPx.roundToInt()),
                                    dstSize = IntSize(
                                        max(1, (rightPx - leftPx).roundToInt() + 1),
                                        max(1, (bottomPx - topPx).roundToInt() + 1)
                                    ),
                                    colorFilter = tileFilter
                                )
                            }
                        }

                        // 3. Project ride points to screen space
                        val (vpCx, vpCy) = RouteMapMath.latLonToWorldPx(
                            viewport.centerLat,
                            viewport.centerLon,
                            viewport.zoom
                        )
                        val screenPts = points.map { pt ->
                            val (wx, wy) = RouteMapMath.latLonToWorldPx(pt.lat, pt.lon, viewport.zoom)
                            Offset(
                                x = screenCx + (wx - vpCx).toFloat(),
                                y = screenCy + (wy - vpCy).toFloat()
                            )
                        }

                        // 4. Draw route halo + speed-colored segments
                        if (screenPts.size >= 2) {
                            val maxSpd = max(20f, points.maxOf { it.speedKmh })
                            for (i in 0 until screenPts.lastIndex) {
                                drawLine(
                                    color = ObsidianBlack.copy(alpha = 0.75f),
                                    start = screenPts[i],
                                    end = screenPts[i + 1],
                                    strokeWidth = 7.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                            for (i in 0 until screenPts.lastIndex) {
                                val spdFrac = (points[i].speedKmh / maxSpd).coerceIn(0f, 1f)
                                val segColor = lerp(IndicatorAmber, HondaCrimson, spdFrac)
                                drawLine(
                                    color = segColor,
                                    start = screenPts[i],
                                    end = screenPts[i + 1],
                                    strokeWidth = 4.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        // 5. Start Marker (Green) & End Marker (Honda Crimson)
                        val startOffset = screenPts.first()
                        val endOffset = screenPts.last()
                        drawCircle(color = ObsidianBlack, radius = 9.dp.toPx(), center = startOffset)
                        drawCircle(color = GaugeGreen, radius = 7.dp.toPx(), center = startOffset)
                        drawCircle(color = WarmIvory, radius = 2.8.dp.toPx(), center = startOffset)

                        if (screenPts.size >= 2) {
                            drawCircle(color = ObsidianBlack, radius = 9.dp.toPx(), center = endOffset)
                            drawCircle(color = HondaCrimson, radius = 7.dp.toPx(), center = endOffset)
                            drawCircle(color = WarmIvory, radius = 2.8.dp.toPx(), center = endOffset)
                        }
                    }

                    // Top-left style toggle (Dark / Street)
                    Surface(
                        onClick = {
                            tileStyle = if (tileStyle == MapTileStyle.DARK) MapTileStyle.STREET else MapTileStyle.DARK
                        },
                        color = AsphaltSurface.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ChromeBorder),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Map: ${tileStyle.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmIvory,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }

                    // Top-right Zoom & Recenter Controls
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MapControlIconButton(
                            icon = Icons.Default.Add,
                            contentDescription = "Zoom in",
                            onClick = {
                                viewport = viewport.copy(
                                    zoom = (viewport.zoom + 1.0).coerceIn(RouteMapMath.MIN_ZOOM, RouteMapMath.MAX_ZOOM)
                                )
                            }
                        )
                        MapControlIconButton(
                            icon = Icons.Default.Remove,
                            contentDescription = "Zoom out",
                            onClick = {
                                viewport = viewport.copy(
                                    zoom = (viewport.zoom - 1.0).coerceIn(RouteMapMath.MIN_ZOOM, RouteMapMath.MAX_ZOOM)
                                )
                            }
                        )
                        MapControlIconButton(
                            icon = Icons.Default.MyLocation,
                            contentDescription = "Fit route",
                            onClick = {
                                if (viewportSize.width > 0 && viewportSize.height > 0) {
                                    viewport = RouteMapMath.computeFitViewport(
                                        points = points,
                                        widthPx = viewportSize.width.toFloat(),
                                        heightPx = viewportSize.height.toFloat()
                                    )
                                }
                            }
                        )
                    }

                    // Bottom Legend & Attribution
                    Surface(
                        color = AsphaltSurface.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ChromeBorder),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Slow", fontSize = 10.sp, color = IndicatorAmber, fontWeight = FontWeight.Bold)
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Brush.horizontalGradient(listOf(IndicatorAmber, HondaCrimson)))
                            )
                            Text("Fast", fontSize = 10.sp, color = CrimsonBright, fontWeight = FontWeight.Bold)
                            Text("• © OSM", fontSize = 9.sp, color = MutedSteel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EndpointRow(dotColor: Color, tag: String, address: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = tag,
            style = MaterialTheme.typography.labelSmall,
            color = MutedSteel,
            modifier = Modifier.width(38.dp)
        )
        Text(
            text = address,
            style = MaterialTheme.typography.bodySmall,
            color = WarmIvory,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MapControlIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = AsphaltSurface.copy(alpha = 0.9f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, ChromeBorder),
        modifier = Modifier.size(34.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = WarmIvory,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
