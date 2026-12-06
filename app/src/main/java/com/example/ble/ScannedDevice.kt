package com.example.ble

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
