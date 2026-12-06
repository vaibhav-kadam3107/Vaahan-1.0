package com.example.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@SuppressLint("MissingPermission")
class BleScanner(context: Context) {
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    // Fetched on every use: it is null while Bluetooth is off and valid once it is turned on.
    private val scanner: BluetoothLeScanner?
        get() = bluetoothAdapter?.takeIf { it.isEnabled }?.bluetoothLeScanner

    private val _devices = MutableStateFlow<Map<String, ScannedDevice>>(emptyMap())
    val devices: StateFlow<Map<String, ScannedDevice>> = _devices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanError = MutableStateFlow<String?>(null)
    val scanError: StateFlow<String?> = _scanError.asStateFlow()

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            val mac = device.address ?: "UNKNOWN"
            val name = cleanAdvertisedName(
                result.scanRecord?.deviceName ?: try { device.name } catch (e: SecurityException) { null }
            )
            val rssi = result.rssi
            val isConnectable = result.isConnectable

            val serviceUuids = result.scanRecord?.serviceUuids?.map { it.uuid.toString() } ?: emptyList()

            val mfgDataMap = mutableMapOf<Int, ByteArray>()
            result.scanRecord?.manufacturerSpecificData?.let { sparseArray ->
                for (i in 0 until sparseArray.size()) {
                    val key = sparseArray.keyAt(i)
                    val value = sparseArray.valueAt(i)
                    if (value != null) {
                        mfgDataMap[key] = value
                    }
                }
            }

            val rawBytes = result.scanRecord?.bytes ?: emptyArray<Byte>().toByteArray()

            val scannedDevice = ScannedDevice(
                name = name,
                mac = mac,
                rssi = rssi,
                isConnectable = isConnectable,
                serviceUuids = serviceUuids,
                manufacturerData = mfgDataMap,
                rawBytes = rawBytes
            )

            _devices.update { it + (mac to scannedDevice) }
        }

        override fun onBatchScanResults(results: MutableList<ScanResult>) {
            for (result in results) {
                onScanResult(ScanSettings.CALLBACK_TYPE_ALL_MATCHES, result)
            }
        }

        override fun onScanFailed(errorCode: Int) {
            val errorMsg = when (errorCode) {
                SCAN_FAILED_ALREADY_STARTED -> "Scan already started."
                SCAN_FAILED_APPLICATION_REGISTRATION_FAILED -> "App registration failed."
                SCAN_FAILED_FEATURE_UNSUPPORTED -> "BLE power unsupported."
                SCAN_FAILED_INTERNAL_ERROR -> "Internal BLE scanner error (Android limit: ~5 scan starts per 30s)."
                else -> "Scan failed with error code: $errorCode"
            }
            Log.e("BleScanner", errorMsg)
            _scanError.value = errorMsg
            _isScanning.value = false
        }
    }

    fun startScan(): Boolean {
        val s = scanner
        if (s == null) {
            _scanError.value = "Bluetooth is off or BLE is not supported. Turn Bluetooth on and try again."
            return false
        }
        if (_isScanning.value) return true

        _scanError.value = null
        _devices.value = emptyMap()

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        try {
            s.startScan(null, settings, scanCallback)
            _isScanning.value = true
            return true
        } catch (e: SecurityException) {
            _scanError.value = "Bluetooth scan permission denied: ${e.localizedMessage}"
            return false
        } catch (e: Exception) {
            _scanError.value = "Failed to start scan: ${e.localizedMessage}"
            return false
        }
    }

    fun stopScan() {
        if (!_isScanning.value) return
        try {
            scanner?.stopScan(scanCallback)
        } catch (e: Exception) {
            Log.e("BleScanner", "Error stopping scan", e)
        } finally {
            _isScanning.value = false
        }
    }
}
