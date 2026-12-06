package com.example.ble

data class BikeInfo(
    val deviceName: String? = null,
    val manufacturer: String? = null,
    val modelNumber: String? = null,
    val serialNumber: String? = null,
    val hardwareRevision: String? = null,
    val firmwareRevision: String? = null,
    val softwareRevision: String? = null,
    val batteryLevel: Int? = null,
    val vehicleTypeRaw: Int? = null,
    val displayCapabilityRaw: Int? = null,
    val switchTypeRaw: Int? = null,
    val categoryIdRaw: Int? = null,
    val seriesCodeHex: String? = null,
    val destinationIdRaw: Int? = null,
    val dfuFirmwareVersion: String? = null
) {
    val modelDescription: String
        get() = when (seriesCodeHex) {
            "03F5" -> "Honda CB350 family"
            else -> seriesCodeHex?.let { "Unknown model (code $it)" } ?: "—"
        }

    val vehicleTypeDescription: String
        get() = when (vehicleTypeRaw) {
            0 -> "Automotive"
            1 -> "Motorcycle"
            else -> vehicleTypeRaw?.let { "Code $it" } ?: "—"
        }

    val displayCapabilityDescription: String
        get() {
            val raw = displayCapabilityRaw ?: return "—"
            val caps = mutableListOf<String>()
            if ((raw and 0x01) != 0) caps.add("INDICATOR")
            if ((raw and 0x02) != 0) caps.add("POP_UP_DISPLAY")
            if ((raw and 0x04) != 0) caps.add("MYSTERY_BOX")
            return if (caps.isEmpty()) "None (0x%02X)".format(raw) else caps.joinToString(", ")
        }

    val switchTypeDescription: String
        get() = when (switchTypeRaw) {
            0 -> "Reserved"
            1 -> "Type A"
            2 -> "Type B"
            else -> switchTypeRaw?.let { "Code $it" } ?: "—"
        }

    val categoryDescription: String
        get() = when (categoryIdRaw) {
            0 -> "Empty"
            1 -> "FI (fuel injection)"
            9 -> "HEV"
            else -> categoryIdRaw?.let { "Code $it" } ?: "—"
        }

    val destinationDescription: String
        get() = when (destinationIdRaw) {
            0 -> "Default"
            1 -> "EU"
            16 -> "India"
            else -> destinationIdRaw?.let { "code $it" } ?: "—"
        }
}
