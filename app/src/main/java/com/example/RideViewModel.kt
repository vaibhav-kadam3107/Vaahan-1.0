package com.example

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.RideEntity
import com.example.data.RidePointEntity
import com.example.data.RideRepository
import com.example.service.RideService
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class RideViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = RideRepository(application)
    val rides: StateFlow<List<RideEntity>> = repository.allRides.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private var rideService: RideService? = null
    private val _isServiceBound = MutableStateFlow(false)
    val isServiceBound: StateFlow<Boolean> = _isServiceBound.asStateFlow()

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

    private val _avgMovingSpeedKmh = MutableStateFlow(0f)
    val avgMovingSpeedKmh: StateFlow<Float> = _avgMovingSpeedKmh.asStateFlow()

    private val _gpsAccuracy = MutableStateFlow(999f)
    val gpsAccuracy: StateFlow<Float> = _gpsAccuracy.asStateFlow()

    private val _isBikeConnected = MutableStateFlow(false)
    val isBikeConnected: StateFlow<Boolean> = _isBikeConnected.asStateFlow()

    private val _graceCountdown = MutableStateFlow<Int?>(null)
    val graceCountdown: StateFlow<Int?> = _graceCountdown.asStateFlow()

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val localBinder = binder as RideService.LocalBinder
            rideService = localBinder.getService()
            _isServiceBound.value = true
            observeServiceState()
            rideService?.updateBikeConnectionState(bikeConnected)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            rideService = null
            _isServiceBound.value = false
        }
    }

    fun initService(context: Context) {
        if (_isServiceBound.value) return
        try {
            val intent = Intent(context, RideService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        } catch (e: Exception) {
            // ignore if permissions not ready
        }
    }

    private fun observeServiceState() {
        val service = rideService ?: return
        viewModelScope.launch {
            launch { service.isRideActive.collect { _isRideActive.value = it } }
            launch { service.currentSpeed.collect { _currentSpeed.value = it } }
            launch { service.distanceMeters.collect { _distanceMeters.value = it } }
            launch { service.movingSeconds.collect { _movingSeconds.value = it } }
            launch { service.stoppedSeconds.collect { _stoppedSeconds.value = it } }
            launch { service.maxSpeedKmh.collect { _maxSpeedKmh.value = it } }
            launch { service.gpsAccuracy.collect { _gpsAccuracy.value = it } }
            launch { service.isBikeConnected.collect { _isBikeConnected.value = it } }
            launch { service.graceCountdown.collect { _graceCountdown.value = it } }
        }
    }

    fun startManualRide() {
        initService(getApplication())
        rideService?.startRide("MANUAL")
    }

    fun stopRide() {
        rideService?.stopRide()
    }

    private var bikeConnected = false

    fun updateBikeConnection(connected: Boolean) {
        bikeConnected = connected
        rideService?.updateBikeConnectionState(connected)
    }

    fun startLocationUpdates() {
        rideService?.startLocationUpdates()
    }

    suspend fun deleteRide(id: Long) {
        repository.deleteRide(id)
    }

    suspend fun getRideById(id: Long): RideEntity? {
        return repository.getRideById(id)
    }

    suspend fun getPointsForRide(rideId: Long): List<RidePointEntity> {
        return repository.getPointsForRide(rideId)
    }

    override fun onCleared() {
        super.onCleared()
        try {
            getApplication<Application>().unbindService(serviceConnection)
        } catch (e: Exception) {}
    }
}
