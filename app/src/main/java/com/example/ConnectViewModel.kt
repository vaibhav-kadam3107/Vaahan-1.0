package com.example

import android.app.Application
import android.bluetooth.BluetoothDevice
import androidx.lifecycle.AndroidViewModel
import com.example.ble.BikeInfo
import com.example.ble.ConnectionState
import com.example.ble.GattClient
import com.example.ble.LogEntry
import kotlinx.coroutines.flow.StateFlow

class ConnectViewModel(application: Application) : AndroidViewModel(application) {
    private val gattClient = GattClient(application)

    val connectionState: StateFlow<ConnectionState> = gattClient.connectionState
    val bondState: StateFlow<Int> = gattClient.bondState
    val rssi: StateFlow<Int> = gattClient.rssi
    val bikeInfo: StateFlow<BikeInfo> = gattClient.bikeInfo
    val discoveredServices: StateFlow<List<android.bluetooth.BluetoothGattService>> = gattClient.discoveredServices
    val logs: StateFlow<List<LogEntry>> = gattClient.logs

    private var currentDevice: BluetoothDevice? = null

    fun connect(device: BluetoothDevice) {
        currentDevice = device
        gattClient.connect(device)
    }

    fun disconnect() {
        gattClient.disconnect()
    }

    fun reconnect() {
        currentDevice?.let {
            gattClient.connect(it)
        }
    }

    fun reread() {
        gattClient.reread()
    }

    fun clearLogs() {
        gattClient.clearLogs()
    }

    override fun onCleared() {
        super.onCleared()
        gattClient.release()
    }
}
