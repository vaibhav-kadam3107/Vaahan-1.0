package com.example.ble

import android.annotation.SuppressLint
import android.bluetooth.*
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class LogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: String,
    val message: String
)

enum class ConnectionState {
    DISCONNECTED,
    BONDING,
    CONNECTING,
    DISCOVERING,
    READING,
    CONNECTED,
    ERROR
}

@SuppressLint("MissingPermission")
class GattClient(private val context: Context) {
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private val handler = Handler(Looper.getMainLooper())

    private var bluetoothGatt: BluetoothGatt? = null
    private var targetDevice: BluetoothDevice? = null

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _bondState = MutableStateFlow(BluetoothDevice.BOND_NONE)
    val bondState: StateFlow<Int> = _bondState.asStateFlow()

    private val _rssi = MutableStateFlow(0)
    val rssi: StateFlow<Int> = _rssi.asStateFlow()

    private val _bikeInfo = MutableStateFlow(BikeInfo())
    val bikeInfo: StateFlow<BikeInfo> = _bikeInfo.asStateFlow()

    private val _discoveredServices = MutableStateFlow<List<BluetoothGattService>>(emptyList())
    val discoveredServices: StateFlow<List<BluetoothGattService>> = _discoveredServices.asStateFlow()

    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    private var rssiJob: Job? = null
    private var connectionTimeoutJob: Job? = null
    private var bondingTimeoutJob: Job? = null
    private var discoveryTimeoutJob: Job? = null

    private var readQueue: Queue<BluetoothGattCharacteristic> = LinkedList()
    private var currentReadingCharacteristic: BluetoothGattCharacteristic? = null
    private var discoveryStarted = false

    private val bondReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == BluetoothDevice.ACTION_BOND_STATE_CHANGED) {
                val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                }
                if (device?.address == targetDevice?.address) {
                    val state = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE)
                    val prevState = intent.getIntExtra(BluetoothDevice.EXTRA_PREVIOUS_BOND_STATE, BluetoothDevice.BOND_NONE)
                    _bondState.value = state
                    log("Bond state changed: $prevState -> $state")

                    when (state) {
                        BluetoothDevice.BOND_BONDED -> {
                            bondingTimeoutJob?.cancel()
                            proceedToConnect()
                        }
                        BluetoothDevice.BOND_NONE -> {
                            if (prevState == BluetoothDevice.BOND_BONDING) {
                                bondingTimeoutJob?.cancel()
                                log("Bonding failed/rejected")
                                setError("Bonding failed or rejected.")
                            }
                        }
                    }
                }
            }
        }
    }

    init {
        val filter = IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(bondReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(bondReceiver, filter)
        }
    }

    fun connect(device: BluetoothDevice) {
        // Never leave an old GATT object open (leaks a connection slot, causes status 133 later).
        try { bluetoothGatt?.close() } catch (e: Exception) {}
        bluetoothGatt = null
        discoveryStarted = false
        targetDevice = device
        _bondState.value = device.bondState
        log("Connecting to device: ${device.address} (Bond state: ${device.bondState})")

        if (device.bondState == BluetoothDevice.BOND_NONE) {
            _connectionState.value = ConnectionState.BONDING
            log("Starting pairing/bonding...")
            val initiated = device.createBond()
            if (!initiated) {
                setError("Failed to initiate bonding.")
                return
            }
            bondingTimeoutJob = scope.launch {
                delay(30000)
                if (_connectionState.value == ConnectionState.BONDING) {
                    log("Bonding timed out after 30s")
                    setError("Bonding timed out.")
                }
            }
        } else {
            proceedToConnect()
        }
    }

    private fun proceedToConnect() {
        val device = targetDevice ?: return
        _connectionState.value = ConnectionState.CONNECTING
        log("Initiating GATT connection (transport LE)...")

        connectionTimeoutJob = scope.launch {
            delay(5000)
            if (_connectionState.value == ConnectionState.CONNECTING) {
                log("Connection timed out after 5s")
                setError("Connection timeout (status 133 / timeout).")
            }
        }

        bluetoothGatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } else {
            device.connectGatt(context, false, gattCallback)
        }
    }

    fun disconnect() {
        log("Disconnecting requested by user.")
        stopRssiPolling()
        try {
            bluetoothGatt?.disconnect()
            bluetoothGatt?.close()
        } catch (e: Exception) {
            log("Error during disconnect: ${e.localizedMessage}")
        }
        bluetoothGatt = null
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    fun reread() {
        if (_connectionState.value == ConnectionState.CONNECTED) { // never while a read is in flight
            startReadingCharacteristics()
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            connectionTimeoutJob?.cancel()
            val statusHex = "0x%02X".format(status)
            log("onConnectionStateChange: status $status ($statusHex), newState $newState")

            if (status == BluetoothGatt.GATT_SUCCESS) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    log("Connected to GATT server.")
                    _connectionState.value = ConnectionState.CONNECTING // preparing discovery/mtu
                    handler.post {
                        try {
                            log("Requesting MTU 247...")
                            if (!gatt.requestMtu(247)) {
                                log("requestMtu returned false, continuing to discovery")
                                startDiscovery(gatt)
                            }
                        } catch (e: Exception) {
                            log("Request MTU exception: ${e.localizedMessage}")
                            startDiscovery(gatt)
                        }
                    }
                    // Fallback: if onMtuChanged never arrives, discover anyway after 1.5 s.
                    scope.launch {
                        delay(1500)
                        startDiscovery(gatt)
                    }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    log("Disconnected from GATT server.")
                    stopRssiPolling()
                    try { gatt.close() } catch (e: Exception) {}
                    bluetoothGatt = null
                    _connectionState.value = ConnectionState.DISCONNECTED
                }
            } else {
                log("GATT connection error status: $status ($statusHex)")
                stopRssiPolling()
                try { gatt.close() } catch (e: Exception) {}
                bluetoothGatt = null
                _connectionState.value = ConnectionState.ERROR
            }
        }

        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                log("MTU changed successfully to $mtu")
            } else {
                log("MTU change failed with status $status, continuing...")
            }
            scope.launch {
                delay(50)
                startDiscovery(gatt)
            }
        }

        override fun onReadRemoteRssi(gatt: BluetoothGatt, rssi: Int, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) _rssi.value = rssi
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            handler.post {
                discoveryTimeoutJob?.cancel()
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    val services = gatt.services ?: emptyList()
                    log("Services discovered successfully: ${services.size} services found.")
                    _discoveredServices.value = services
                    startReadingCharacteristics()
                } else {
                    log("Service discovery failed with status $status")
                    setError("Service discovery failed with status $status.")
                }
            }
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            val v = characteristic.value // capture now; deprecated callback shares the buffer
            handler.post { handleCharacteristicReadResult(characteristic, status, v) }
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int
        ) {
            handler.post { handleCharacteristicReadResult(characteristic, status, value) }
        }
    }

    /** Runs once per connection: after the MTU exchange (or its fallback timer). */
    private fun startDiscovery(gatt: BluetoothGatt) {
        if (discoveryStarted || bluetoothGatt == null) return
        discoveryStarted = true
        _connectionState.value = ConnectionState.DISCOVERING
        log("Discovering services...")
        discoveryTimeoutJob = scope.launch {
            delay(20000)
            if (_connectionState.value == ConnectionState.DISCOVERING) {
                log("Service discovery timed out")
                setError("Service discovery timeout.")
            }
        }
        if (!gatt.discoverServices()) {
            discoveryTimeoutJob?.cancel()
            log("discoverServices() returned false")
            setError("Could not start service discovery.")
        }
    }

    private fun handleCharacteristicReadResult(
        characteristic: BluetoothGattCharacteristic,
        status: Int,
        value: ByteArray?
    ) {
        val uuid = characteristic.uuid
        val humanName = Uuids.getHumanName(uuid) ?: uuid.toString()
        val bytesHex = value?.let { "0x" + it.toHex() } ?: "null"
        val statusHex = "0x%02X".format(status)

        if (status == BluetoothGatt.GATT_SUCCESS) {
            log("Read [$humanName] success: bytes $bytesHex")
            parseAndStoreCharacteristic(uuid, value)
        } else {
            log("Read [$humanName] failed with status $status ($statusHex), continuing queue...")
        }

        processNextRead()
    }

    private fun startReadingCharacteristics() {
        _connectionState.value = ConnectionState.READING
        log("Building read queue for safe characteristics...")
        readQueue.clear()

        val services = _discoveredServices.value
        for (service in services) {
            val sUuid = service.uuid
            // Skip HID service (0x1812)
            if (sUuid == Uuids.SERVICE_HID) {
                log("Skipping reads for HID Service (0x1812) per rules.")
                continue
            }
            // Skip unknown vendor services and Security service for reads (list only per rules)
            if (sUuid == Uuids.SERVICE_UNKNOWN_1 || sUuid == Uuids.SERVICE_UNKNOWN_2 ||
                sUuid == Uuids.SERVICE_UNKNOWN_3 || sUuid == Uuids.SERVICE_SECURITY) {
                log("Skipping reads for vendor/security service $sUuid per rules.")
                continue
            }

            for (char in service.characteristics) {
                val cUuid = char.uuid
                // Check read property
                val isReadable = (char.properties and BluetoothGattCharacteristic.PROPERTY_READ) != 0
                if (!isReadable) continue

                // Specific DFU rule: ONLY allowed operation is READ of Firmware Version (32c7720d-440a-47a8-a866-a8b6bea9eeb6)
                if (sUuid == Uuids.SERVICE_DFU) {
                    if (cUuid == Uuids.CHAR_DFU_FIRMWARE_VERSION) {
                        readQueue.add(char)
                    } else {
                        log("Skipping DFU characteristic $cUuid per strict DFU read rules.")
                    }
                    continue
                }

                // Add safe known vehicle info, device info, battery, generic access chars
                if (cUuid == Uuids.CHAR_VEHICLE_TYPE || cUuid == Uuids.CHAR_DISPLAY_CAPABILITY ||
                    cUuid == Uuids.CHAR_SWITCH_TYPE || cUuid == Uuids.CHAR_CATEGORY_ID ||
                    cUuid == Uuids.CHAR_SERIES_CODE || cUuid == Uuids.CHAR_DESTINATION_ID ||
                    cUuid == Uuids.CHAR_MANUFACTURER_NAME || cUuid == Uuids.CHAR_MODEL_NUMBER ||
                    cUuid == Uuids.CHAR_SERIAL_NUMBER || cUuid == Uuids.CHAR_HARDWARE_REVISION ||
                    cUuid == Uuids.CHAR_FIRMWARE_REVISION || cUuid == Uuids.CHAR_SOFTWARE_REVISION ||
                    cUuid == Uuids.CHAR_BATTERY_LEVEL || cUuid == Uuids.CHAR_DEVICE_NAME) {
                    readQueue.add(char)
                }
            }
        }

        log("Read queue built with ${readQueue.size} characteristics. Starting serial reads...")
        processNextRead()
    }

    private fun processNextRead() {
        val nextChar = readQueue.poll()
        if (nextChar == null) {
            log("All safe characteristics read completed!")
            _connectionState.value = ConnectionState.CONNECTED
            startRssiPolling()
            return
        }

        currentReadingCharacteristic = nextChar
        val gatt = bluetoothGatt
        if (gatt == null) {
            log("GATT client is null during read queue processing.")
            return
        }

        handler.post {
            try {
                val success = gatt.readCharacteristic(nextChar)
                if (!success) {
                    log("Failed to initiate read for ${Uuids.getHumanName(nextChar.uuid) ?: nextChar.uuid}")
                    processNextRead()
                }
            } catch (e: Exception) {
                log("Exception reading characteristic: ${e.localizedMessage}")
                processNextRead()
            }
        }
    }

    private fun parseAndStoreCharacteristic(uuid: UUID, value: ByteArray?) {
        if (value == null) return
        val current = _bikeInfo.value

        when (uuid) {
            Uuids.CHAR_DEVICE_NAME -> {
                val name = String(value, Charsets.UTF_8).trim('\u0000').trim()
                _bikeInfo.value = current.copy(deviceName = name)
            }
            Uuids.CHAR_MANUFACTURER_NAME -> {
                val mfr = String(value, Charsets.UTF_8).trim('\u0000').trim()
                _bikeInfo.value = current.copy(manufacturer = mfr)
            }
            Uuids.CHAR_MODEL_NUMBER -> {
                val model = String(value, Charsets.UTF_8).trim('\u0000').trim()
                _bikeInfo.value = current.copy(modelNumber = model)
            }
            Uuids.CHAR_SERIAL_NUMBER -> {
                val serial = String(value, Charsets.UTF_8).trim('\u0000').trim()
                _bikeInfo.value = current.copy(serialNumber = serial)
            }
            Uuids.CHAR_HARDWARE_REVISION -> {
                val hw = String(value, Charsets.UTF_8).trim('\u0000').trim()
                _bikeInfo.value = current.copy(hardwareRevision = hw)
            }
            Uuids.CHAR_FIRMWARE_REVISION -> {
                val fw = String(value, Charsets.UTF_8).trim('\u0000').trim()
                _bikeInfo.value = current.copy(firmwareRevision = fw)
            }
            Uuids.CHAR_SOFTWARE_REVISION -> {
                val sw = String(value, Charsets.UTF_8).trim('\u0000').trim()
                _bikeInfo.value = current.copy(softwareRevision = sw)
            }
            Uuids.CHAR_BATTERY_LEVEL -> {
                if (value.isNotEmpty()) {
                    val level = value[0].toInt() and 0xFF
                    _bikeInfo.value = current.copy(batteryLevel = level)
                }
            }
            Uuids.CHAR_VEHICLE_TYPE -> {
                if (value.isNotEmpty()) {
                    _bikeInfo.value = current.copy(vehicleTypeRaw = value[0].toInt() and 0xFF)
                }
            }
            Uuids.CHAR_DISPLAY_CAPABILITY -> {
                if (value.isNotEmpty()) {
                    _bikeInfo.value = current.copy(displayCapabilityRaw = value[0].toInt() and 0xFF)
                }
            }
            Uuids.CHAR_SWITCH_TYPE -> {
                if (value.isNotEmpty()) {
                    _bikeInfo.value = current.copy(switchTypeRaw = value[0].toInt() and 0xFF)
                }
            }
            Uuids.CHAR_CATEGORY_ID -> {
                if (value.isNotEmpty()) {
                    _bikeInfo.value = current.copy(categoryIdRaw = value[0].toInt() and 0xFF)
                }
            }
            Uuids.CHAR_SERIES_CODE -> {
                // uint16 little-endian: show as hex string "%02X%02X" of (hi, lo). Bytes F5 03 -> "03F5"
                if (value.size >= 2) {
                    val lo = value[0].toInt() and 0xFF
                    val hi = value[1].toInt() and 0xFF
                    val hex = "%02X%02X".format(hi, lo)
                    _bikeInfo.value = current.copy(seriesCodeHex = hex)
                } else if (value.size == 1) {
                    val hex = "%02X".format(value[0].toInt() and 0xFF)
                    _bikeInfo.value = current.copy(seriesCodeHex = hex)
                }
            }
            Uuids.CHAR_DESTINATION_ID -> {
                if (value.isNotEmpty()) {
                    _bikeInfo.value = current.copy(destinationIdRaw = value[0].toInt() and 0xFF)
                }
            }
            Uuids.CHAR_DFU_FIRMWARE_VERSION -> {
                // 2 bytes [major, minor] -> "%02d.%02d"
                if (value.size >= 2) {
                    val major = value[0].toInt() and 0xFF
                    val minor = value[1].toInt() and 0xFF
                    val ver = "%02d.%02d".format(major, minor)
                    _bikeInfo.value = current.copy(dfuFirmwareVersion = ver)
                }
            }
        }
    }

    private fun startRssiPolling() {
        stopRssiPolling()
        rssiJob = scope.launch {
            while (true) {
                delay(2000)
                val gatt = bluetoothGatt
                if (gatt != null && (_connectionState.value == ConnectionState.CONNECTED || _connectionState.value == ConnectionState.READING)) {
                    try {
                        gatt.readRemoteRssi()
                    } catch (e: Exception) {
                        // ignore
                    }
                }
            }
        }
    }

    private fun stopRssiPolling() {
        rssiJob?.cancel()
        rssiJob = null
    }

    private fun setError(msg: String) {
        log("ERROR: $msg")
        stopRssiPolling()
        try {
            bluetoothGatt?.close()
        } catch (e: Exception) {}
        bluetoothGatt = null
        _connectionState.value = ConnectionState.ERROR
    }

    private fun log(message: String) {
        val time = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date())
        val entry = LogEntry(timestamp = time, message = message)
        val current = _logs.value.toMutableList()
        current.add(entry)
        if (current.size > 1000) current.subList(0, current.size - 1000).clear()
        _logs.value = current
        Log.d("GattClient", message)
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }

    fun release() {
        stopRssiPolling()
        try {
            context.unregisterReceiver(bondReceiver)
        } catch (e: Exception) {}
        try {
            bluetoothGatt?.close()
        } catch (e: Exception) {}
        bluetoothGatt = null
    }
}
