package com.example

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ble.BleScanner
import com.example.ble.ScannedDevice
import kotlinx.coroutines.flow.*

class ScanViewModel(application: Application) : AndroidViewModel(application) {
    private val bleScanner = BleScanner(application)

    val isScanning: StateFlow<Boolean> = bleScanner.isScanning
    val scanError: StateFlow<String?> = bleScanner.scanError

    private val _nameHints = MutableStateFlow("CB350, Honda, RoadSync")
    val nameHints: StateFlow<String> = _nameHints.asStateFlow()

    private val _onlyLikelyMatches = MutableStateFlow(false)
    val onlyLikelyMatches: StateFlow<Boolean> = _onlyLikelyMatches.asStateFlow()

    val devices: StateFlow<List<ScannedDevice>> = combine(
        bleScanner.devices,
        _nameHints,
        _onlyLikelyMatches
    ) { deviceMap, hintsStr, onlyLikely ->
        val hints = hintsStr.split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }

        val processed = deviceMap.values.map { device ->
            val deviceName = device.name?.lowercase() ?: ""
            val isLikely = device.isDocumentedMeter || hints.any { hint ->
                deviceName.contains(hint) || device.serviceUuids.any { uuid -> uuid.lowercase().contains(hint) }
            }
            device.copy(isLikelyBike = isLikely)
        }

        val filtered = if (onlyLikely) {
            processed.filter { it.isLikelyBike }
        } else {
            processed
        }

        // Sort: likely bike first, then by RSSI descending
        filtered.sortedWith(
            compareByDescending<ScannedDevice> { it.isLikelyBike }
                .thenByDescending { it.rssi }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun updateNameHints(hints: String) {
        _nameHints.value = hints
    }

    fun setOnlyLikelyMatches(enabled: Boolean) {
        _onlyLikelyMatches.value = enabled
    }

    fun toggleScan() {
        if (isScanning.value) {
            bleScanner.stopScan()
        } else {
            bleScanner.startScan()
        }
    }

    override fun onCleared() {
        super.onCleared()
        bleScanner.stopScan()
    }
}
