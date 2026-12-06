package com.example.ble

/** From docs/protocol/SAB_PROTOCOL.md §1.1 (Handlebar Link project). */
const val VEHICLE_INFO_SERVICE_UUID = "4d87b1ea-528b-4798-b002-e2e1442a2e86"
const val METER_NAME_PREFIX = "HONDA BTU"

/** The meter advertises "HONDA BTU 2040" followed by NUL bytes; cut at first non-printable char. */
fun cleanAdvertisedName(raw: String?): String? =
    raw?.takeWhile { it.code >= 32 }?.trim()

data class ScannedDevice(
    val name: String?,
    val mac: String,
    val rssi: Int,
    val isConnectable: Boolean,
    val serviceUuids: List<String>,
    val manufacturerData: Map<Int, ByteArray>,
    val rawBytes: ByteArray,
    val isLikelyBike: Boolean = false
) {
    /** Strong match: documented meter name prefix or documented Vehicle Information Service UUID. */
    val isDocumentedMeter: Boolean
        get() = name?.startsWith(METER_NAME_PREFIX, ignoreCase = true) == true ||
            serviceUuids.any { it.equals(VEHICLE_INFO_SERVICE_UUID, ignoreCase = true) }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as ScannedDevice

        if (mac != other.mac) return false
        if (rssi != other.rssi) return false
        if (isConnectable != other.isConnectable) return false
        if (name != other.name) return false
        if (serviceUuids != other.serviceUuids) return false
        if (isLikelyBike != other.isLikelyBike) return false
        if (!rawBytes.contentEquals(other.rawBytes)) return false
        if (manufacturerData.size != other.manufacturerData.size) return false
        for ((k, v) in manufacturerData) {
            val otherV = other.manufacturerData[k] ?: return false
            if (!v.contentEquals(otherV)) return false
        }

        return true
    }

    override fun hashCode(): Int {
        var result = name?.hashCode() ?: 0
        result = 31 * result + mac.hashCode()
        result = 31 * result + rssi
        result = 31 * result + isConnectable.hashCode()
        result = 31 * result + serviceUuids.hashCode()
        result = 31 * result + rawBytes.contentHashCode()
        result = 31 * result + isLikelyBike.hashCode()
        return result
    }
}

fun ByteArray.toHex(): String = joinToString("") { "%02X".format(it) }
