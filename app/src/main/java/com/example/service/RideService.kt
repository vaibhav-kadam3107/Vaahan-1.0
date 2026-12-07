package com.example.service

import android.annotation.SuppressLint
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Geocoder
import android.location.Location
import android.net.Uri
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.example.data.ParkingSpot
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.data.RideEntity
import com.example.data.RidePointEntity
import com.example.data.RideRepository
import com.google.android.gms.location.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@SuppressLint("MissingPermission")
class RideService : Service() {
    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private lateinit var repository: RideRepository
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback

    private val rideTracker = RideTracker()
    private val parkingTracker = DisconnectParkingTracker()

    private val _isRideActive = MutableStateFlow(false)
    val isRideActive: StateFlow<Boolean> = _isRideActive.asStateFlow()

    private val _currentSpeed = MutableStateFlow(0f)
    val currentSpeed: StateFlow<Float> = _currentSpeed.asStateFlow()

    private val _distanceMeters = MutableStateFlow(0.0)
    val distanceMeters: StateFlow<Double> = _distanceMeters.asStateFlow()

    private val _movingSeconds = MutableStateFlow(0L)
    val movingSeconds: StateFlow<Long> = _movingSeconds.asStateFlow()

    private val _stoppedSeconds = MutableStateFlow(0L)
    val stoppedSeconds: StateFlow<Long> = _stoppedSeconds.asStateFlow()

    private val _maxSpeedKmh = MutableStateFlow(0f)
    val maxSpeedKmh: StateFlow<Float> = _maxSpeedKmh.asStateFlow()

    private val _gpsAccuracy = MutableStateFlow(999f)
    val gpsAccuracy: StateFlow<Float> = _gpsAccuracy.asStateFlow()

    private val _isBikeConnected = MutableStateFlow(false)
    val isBikeConnected: StateFlow<Boolean> = _isBikeConnected.asStateFlow()

    private val _graceCountdown = MutableStateFlow<Int?>(null)
    val graceCountdown: StateFlow<Int?> = _graceCountdown.asStateFlow()

    private var currentRideId: Long? = null
    private var rideStartTime: Long = 0L
    private var startedByManualOrAuto = "MANUAL"

    private var graceJob: Job? = null
    private var saveJob: Job? = null
    private var pointSampleJob: Job? = null

    private var lastLocation: Location? = null
    private var lastAcceptedLocation: Location? = null
    private var locationUpdatesOn = false

    private fun Location.toLocationPoint(): LocationPoint = LocationPoint(
        lat = latitude,
        lon = longitude,
        speedKmh = if (hasSpeed()) speed * 3.6f else 0f,
        accuracy = accuracy,
        time = time
    )

    inner class LocalBinder : Binder() {
        fun getService(): RideService = this@RideService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        repository = RideRepository(applicationContext)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        setupLocationCallback()
        startForegroundNotification("Ride Service Initialized")
    }

    private fun setupLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                lastLocation = loc
                val accuracy = loc.accuracy
                _gpsAccuracy.value = accuracy

                if (accuracy > 25f) return

                val speedKmh = if (loc.hasSpeed()) loc.speed * 3.6f else 0f

                // Auto-start: bike connected + good GPS fix.
                if (!_isRideActive.value && _isBikeConnected.value) startRide("AUTO")

                if (!_isRideActive.value) {
                    _currentSpeed.value = speedKmh // live speed display only, nothing is accumulated
                    return
                }

                val point = loc.toLocationPoint()

                // While waiting 1 min after Bluetooth disconnect, freeze ride telemetry and parking snapshot
                // so walking away from the bike doesn't shift the parking spot or add walking distance.
                if (parkingTracker.isPendingDisconnect) {
                    parkingTracker.onFallbackLocationDuringGrace(point)
                    return
                }

                if (rideTracker.processLocation(point)) {
                    lastAcceptedLocation = loc
                    _currentSpeed.value = rideTracker.currentSpeedKmh
                    _distanceMeters.value = rideTracker.distanceMeters
                    _movingSeconds.value = rideTracker.movingSeconds
                    _stoppedSeconds.value = rideTracker.stoppedSeconds
                    _maxSpeedKmh.value = rideTracker.maxSpeedKmh
                }
            }
        }
    }

    private val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L).apply {
        setMinUpdateIntervalMillis(1000L)
        setMaxUpdateDelayMillis(2000L)
    }.build()

    @SuppressLint("MissingPermission")
    fun startLocationUpdates() {
        if (locationUpdatesOn) return
        try {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
            locationUpdatesOn = true
        } catch (e: Exception) {}
    }

    fun stopLocationUpdates() {
        if (!locationUpdatesOn) return
        try {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        } catch (e: Exception) {}
        locationUpdatesOn = false
    }

    fun updateBikeConnectionState(connected: Boolean) {
        val wasConnected = _isBikeConnected.value
        _isBikeConnected.value = connected

        if (connected) {
            startLocationUpdates() // GPS only runs while the bike is connected or a ride is active
            parkingTracker.onReconnected()
            graceJob?.cancel()
            _graceCountdown.value = null

            if (_isRideActive.value) {
                updateOngoingNotification("Ride active — bike linked")
            } else if (_gpsAccuracy.value <= 25f && lastLocation != null) {
                startRide("AUTO")
            }
        } else {
            if (wasConnected && _isRideActive.value) {
                val now = System.currentTimeMillis()
                parkingTracker.onDisconnected(
                    lastAccepted = lastAcceptedLocation?.toLocationPoint(),
                    lastRaw = lastLocation?.toLocationPoint(),
                    nowMs = now
                )
                if (parkingTracker.capturedLocation == null) {
                    try {
                        fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                            if (loc != null) {
                                parkingTracker.onFallbackLocationDuringGrace(loc.toLocationPoint())
                            }
                        }
                    } catch (e: Exception) {}
                }
                updateOngoingNotification("Bike disconnected — confirming parking in 60s...")
                startGracePeriodTimer()
            } else if (!_isRideActive.value) {
                stopLocationUpdates()
            }
        }
    }

    private fun startGracePeriodTimer() {
        graceJob?.cancel()
        graceJob = serviceScope.launch {
            val graceDurationMs = parkingTracker.graceDurationMs
            while (isActive) {
                val discTime = parkingTracker.disconnectedAtMs ?: break
                val elapsed = System.currentTimeMillis() - discTime
                val remaining = maxOf(0L, (graceDurationMs - elapsed) / 1000L).toInt()
                _graceCountdown.value = remaining

                if (remaining <= 0) {
                    stopRide()
                    break
                }
                delay(1000L)
            }
        }
    }

    fun startRide(startedBy: String) {
        if (!_isRideActive.compareAndSet(false, true)) return // atomic: two triggers can't both start
        startLocationUpdates()
        rideTracker.reset()
        parkingTracker.reset()
        lastAcceptedLocation = null
        rideStartTime = System.currentTimeMillis()
        startedByManualOrAuto = startedBy

        serviceScope.launch {
            val ride = RideEntity(
                startTime = rideStartTime,
                endTime = null,
                distanceMeters = 0.0,
                movingSeconds = 0L,
                stoppedSeconds = 0L,
                maxSpeedKmh = 0f,
                avgMovingSpeedKmh = 0f,
                startedBy = startedBy
            )
            currentRideId = repository.insertRide(ride)

            startPeriodicSaving()
            startPointSampling()
        }
    }

    fun stopRide() {
        if (!_isRideActive.value) return
        _isRideActive.value = false
        graceJob?.cancel()
        saveJob?.cancel()
        pointSampleJob?.cancel()
        _graceCountdown.value = null

        val endTime = System.currentTimeMillis()
        val (parkPoint, parkedAtMs) = parkingTracker.consumeParkingSnapshot(
            fallbackAccepted = lastAcceptedLocation?.toLocationPoint(),
            fallbackRaw = lastLocation?.toLocationPoint(),
            nowMs = endTime
        )
        if (!_isBikeConnected.value) stopLocationUpdates()
        val dist = rideTracker.distanceMeters
        val moving = rideTracker.movingSeconds

        serviceScope.launch {
            val rId = currentRideId
            if (rId != null) {
                if (dist < 100.0 && moving < 60L) {
                    repository.deleteRide(rId)
                } else {
                    if (parkPoint != null) {
                        repository.insertPoint(
                            RidePointEntity(
                                rideId = rId,
                                time = parkedAtMs,
                                lat = parkPoint.lat,
                                lon = parkPoint.lon,
                                speedKmh = parkPoint.speedKmh,
                                accuracy = parkPoint.accuracy
                            )
                        )
                        saveParkingSpot(parkPoint, parkedAtMs)
                    }
                    val ride = repository.getRideById(rId)
                    if (ride != null) {
                        val updated = ride.copy(
                            endTime = parkedAtMs,
                            distanceMeters = dist,
                            movingSeconds = moving,
                            stoppedSeconds = rideTracker.stoppedSeconds,
                            maxSpeedKmh = rideTracker.maxSpeedKmh,
                            avgMovingSpeedKmh = rideTracker.avgMovingSpeedKmh
                        )
                        repository.updateRide(updated)
                    }
                }
            }
            currentRideId = null
            updateOngoingNotification("Ride finished. Distance: ${String.format("%.1f", dist / 1000.0)} km")
        }
    }

    /** Saves where the ride ended and posts a "tap to navigate" notification. */
    private suspend fun saveParkingSpot(loc: LocationPoint, parkedAtMs: Long) {
        var address: String? = null
        try {
            if (Geocoder.isPresent()) {
                @Suppress("DEPRECATION")
                address = Geocoder(this).getFromLocation(loc.lat, loc.lon, 1)
                    ?.firstOrNull()?.getAddressLine(0)
            }
        } catch (e: Exception) { /* offline: fall back to coordinates */ }

        repository.insertParkingSpot(
            ParkingSpot(
                lat = loc.lat, lon = loc.lon, timestamp = parkedAtMs,
                accuracy = loc.accuracy, address = address, note = null
            )
        )
        repository.trimParkingSpots()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel("parking_channel", "Parked bike", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val where = address ?: "%.5f, %.5f".format(loc.lat, loc.lon)
        val nav = Intent(Intent.ACTION_VIEW, Uri.parse("geo:${loc.lat},${loc.lon}?q=${loc.lat},${loc.lon}(Bike Parking)"))
        val pi = PendingIntent.getActivity(this, 2, nav, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        manager.notify(
            3001,
            NotificationCompat.Builder(this, "parking_channel")
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentTitle("Bike parked")
                .setContentText("$where. Tap to navigate.")
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
        )
    }

    private fun startPeriodicSaving() {
        saveJob?.cancel()
        saveJob = serviceScope.launch {
            while (isActive && _isRideActive.value) {
                delay(10000L)
                val rId = currentRideId
                if (rId != null) {
                    val ride = repository.getRideById(rId)
                    if (ride != null) {
                        val updated = ride.copy(
                            distanceMeters = rideTracker.distanceMeters,
                            movingSeconds = rideTracker.movingSeconds,
                            stoppedSeconds = rideTracker.stoppedSeconds,
                            maxSpeedKmh = rideTracker.maxSpeedKmh,
                            avgMovingSpeedKmh = rideTracker.avgMovingSpeedKmh
                        )
                        repository.updateRide(updated)
                    }
                }
            }
        }
    }

    private fun startPointSampling() {
        pointSampleJob?.cancel()
        pointSampleJob = serviceScope.launch {
            while (isActive && _isRideActive.value) {
                if (!parkingTracker.isPendingDisconnect) {
                    val loc = lastAcceptedLocation ?: lastLocation
                    val rId = currentRideId
                    if (loc != null && rId != null && loc.accuracy <= 25f) {
                        val point = RidePointEntity(
                            rideId = rId,
                            time = System.currentTimeMillis(),
                            lat = loc.latitude,
                            lon = loc.longitude,
                            speedKmh = if (loc.hasSpeed()) loc.speed * 3.6f else 0f,
                            accuracy = loc.accuracy
                        )
                        repository.insertPoint(point)
                    }
                }
                delay(5000L)
            }
        }
    }

    private fun startForegroundNotification(text: String) {
        val channelId = "ride_service_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Ride Tracking Service",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, RideService::class.java).apply { action = "ACTION_STOP_RIDE" }
        val stopPendingIntent = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("CB350 Link Ride")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentIntent(pendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop Ride", stopPendingIntent)
            .setOngoing(true)
            .build()

        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION or ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        } else {
            0
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(1001, notification, serviceType)
        } else {
            startForeground(1001, notification)
        }
    }

    private fun updateOngoingNotification(text: String) {
        startForegroundNotification(text)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "ACTION_STOP_RIDE") {
            stopRide()
            stopSelf()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        stopLocationUpdates()
        serviceScope.cancel()
    }
}
