package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.garage.calculator.OdometerCalculator
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileWriter

class GarageViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = RideRepository(application)
    private val prefs = application.getSharedPreferences("garage_prefs", Context.MODE_PRIVATE)

    val parkingSpots: StateFlow<List<ParkingSpot>> = repository.allParkingSpots.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val serviceItems: StateFlow<List<ServiceItem>> = repository.allServiceItems.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val fuelEntries: StateFlow<List<FuelEntry>> = repository.allFuelEntries.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val rides: StateFlow<List<RideEntity>> = repository.allRides.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _startingOdometer = MutableStateFlow(prefs.getFloat("starting_odometer", 0f).toDouble())
    val startingOdometer: StateFlow<Double> = _startingOdometer.asStateFlow()

    private val _calibrationFactor = MutableStateFlow(prefs.getFloat("calibration_factor", 1.0f).toDouble())
    val calibrationFactor: StateFlow<Double> = _calibrationFactor.asStateFlow()

    private val _manualAdjustmentKm = MutableStateFlow(prefs.getFloat("manual_adjustment_km", 0f).toDouble())
    val manualAdjustmentKm: StateFlow<Double> = _manualAdjustmentKm.asStateFlow()

    val virtualOdometer: StateFlow<Double> = combine(
        _startingOdometer,
        _calibrationFactor,
        _manualAdjustmentKm,
        rides
    ) { startOdo, factor, manualAdj, allRides ->
        val totalTrackedKm = allRides.sumOf { it.distanceMeters } / 1000.0
        OdometerCalculator.computeOdometer(startOdo, totalTrackedKm, factor) + manualAdj
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0.0
    )

    init {
        viewModelScope.launch {
            repository.allServiceItems.first().let { items ->
                if (items.isEmpty() && !prefs.getBoolean("defaults_seeded", false)) {
                    prefs.edit().putBoolean("defaults_seeded", true).apply()
                    val defaultNames = listOf(
                        "Engine oil", "Oil filter", "Air filter", "Spark plug",
                        "Chain clean/lube", "Brake pads", "Tyres", "Coolant/Brake fluid",
                        "General service", "Insurance expiry", "PUC expiry", "RC / registration renewal"
                    )
                    for (name in defaultNames) {
                        repository.insertServiceItem(
                            ServiceItem(
                                name = name,
                                intervalKm = null,
                                intervalMonths = null,
                                lastDoneKm = 0.0,
                                lastDoneDate = System.currentTimeMillis(),
                                notes = null
                            )
                        )
                    }
                }
            }
        }
    }

    fun setStartingOdometer(value: Double) {
        _startingOdometer.value = value
        prefs.edit().putFloat("starting_odometer", value.toFloat()).apply()
    }

    fun calibrateOdometer(realOdometerKm: Double) {
        val currentTracked = rides.value.sumOf { it.distanceMeters } / 1000.0
        val currentStart = _startingOdometer.value
        val trackedSinceStart = currentTracked
        if (trackedSinceStart > 0.0) {
            val newFactor = OdometerCalculator.computeNewCalibrationFactor(_calibrationFactor.value, realOdometerKm - currentStart - _manualAdjustmentKm.value, trackedSinceStart)
            _calibrationFactor.value = newFactor
            prefs.edit().putFloat("calibration_factor", newFactor.toFloat()).apply()
        }
    }

    fun adjustManualOdometer(deltaKm: Double) {
        val newAdj = _manualAdjustmentKm.value + deltaKm
        _manualAdjustmentKm.value = newAdj
        prefs.edit().putFloat("manual_adjustment_km", newAdj.toFloat()).apply()
    }

    fun insertServiceItem(item: ServiceItem) {
        viewModelScope.launch {
            repository.insertServiceItem(item)
        }
    }

    fun updateServiceItem(item: ServiceItem) {
        viewModelScope.launch {
            repository.updateServiceItem(item)
        }
    }

    fun deleteServiceItem(id: Long) {
        viewModelScope.launch {
            repository.deleteServiceItem(id)
        }
    }

    fun markServiceDone(item: ServiceItem, currentOdo: Double) {
        viewModelScope.launch {
            val updated = item.copy(
                lastDoneKm = currentOdo,
                lastDoneDate = System.currentTimeMillis()
            )
            repository.updateServiceItem(updated)
        }
    }

    fun insertFuelEntry(entry: FuelEntry) {
        viewModelScope.launch {
            repository.insertFuelEntry(entry)
        }
    }

    fun deleteFuelEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteFuelEntry(id)
        }
    }

    fun deleteParkingSpot(id: Long) {
        viewModelScope.launch {
            repository.deleteParkingSpot(id)
        }
    }

    fun exportCsv(context: Context): android.net.Uri? {
        try {
            val file = File(context.cacheDir, "garage_export.csv")
            val writer = FileWriter(file)

            writer.append("--- FUEL ENTRIES ---\n")
            writer.append("ID,DateTime,OdometerKm,Litres,PricePerLitre,TotalCost,FullTank,Notes\n")
            for (f in fuelEntries.value) {
                writer.append("${f.id},${f.dateTime},${f.odometerKm},${f.litres},${f.pricePerLitre},${f.totalCost},${f.fullTank},\"${f.notes.orEmpty()}\"\n")
            }

            writer.append("\n--- SERVICE ITEMS ---\n")
            writer.append("ID,Name,IntervalKm,IntervalMonths,LastDoneKm,LastDoneDate,Notes\n")
            for (s in serviceItems.value) {
                writer.append("${s.id},\"${s.name}\",${s.intervalKm},${s.intervalMonths},${s.lastDoneKm},${s.lastDoneDate},\"${s.notes.orEmpty()}\"\n")
            }

            writer.append("\n--- PARKING SPOTS ---\n")
            writer.append("ID,Lat,Lon,Timestamp,Accuracy,Address,Note\n")
            for (p in parkingSpots.value) {
                writer.append("${p.id},${p.lat},${p.lon},${p.timestamp},${p.accuracy},\"${p.address.orEmpty()}\",\"${p.note.orEmpty()}\"\n")
            }

            writer.flush()
            writer.close()

            return FileProvider.getUriForFile(context, "com.example.fileprovider", file)
        } catch (e: Exception) {
            return null
        }
    }
}
