package com.example.ble

import java.util.UUID

object Uuids {
    // Services
    val SERVICE_VEHICLE_INFO = UUID.fromString("4d87b1ea-528b-4798-b002-e2e1442a2e86")
    val SERVICE_DFU = UUID.fromString("0ea1bd92-5c48-41ad-9b8f-70da1bd08f35")
    val SERVICE_UNKNOWN_1 = UUID.fromString("cc036c66-e0c9-42ce-b11f-257c546c5ac2")
    val SERVICE_UNKNOWN_2 = UUID.fromString("146a0176-b46f-48e7-ab74-70a7ce1a5341")
    val SERVICE_UNKNOWN_3 = UUID.fromString("e95a363a-5a67-437a-88a4-153dbe498bf1")
    val SERVICE_SECURITY = UUID.fromString("592c1017-9c7b-4a35-aba6-f268592fb8fc")

    val SERVICE_HID = UUID.fromString("00001812-0000-1000-8000-00805F9B34FB")
    val SERVICE_DEVICE_INFO = UUID.fromString("0000180A-0000-1000-8000-00805F9B34FB")
    val SERVICE_BATTERY = UUID.fromString("0000180F-0000-1000-8000-00805F9B34FB")
    val SERVICE_GENERIC_ACCESS = UUID.fromString("00001800-0000-1000-8000-00805F9B34FB")

    // Vehicle Info Characteristics
    val CHAR_VEHICLE_TYPE = UUID.fromString("5738696d-45b3-475f-81d8-cc685d56ec18")
    val CHAR_DISPLAY_CAPABILITY = UUID.fromString("0ad39e0b-b78d-4252-9917-1aa31a915da7")
    val CHAR_SWITCH_TYPE = UUID.fromString("ddd14e97-636d-4338-a798-94cf7ce13667")
    val CHAR_CATEGORY_ID = UUID.fromString("3f033888-0211-472e-9405-6525d4e4ddc7")
    val CHAR_SERIES_CODE = UUID.fromString("5074e0e8-006f-41ac-aa0f-de6e4649a830")
    val CHAR_DESTINATION_ID = UUID.fromString("55f7910b-8cda-458b-9b54-8a7da8cd79d4")

    // DFU Characteristic
    val CHAR_DFU_FIRMWARE_VERSION = UUID.fromString("32c7720d-440a-47a8-a866-a8b6bea9eeb6")

    // Device Info Characteristics (16-bit base)
    val CHAR_MANUFACTURER_NAME = UUID.fromString("00002A29-0000-1000-8000-00805F9B34FB")
    val CHAR_MODEL_NUMBER = UUID.fromString("00002A24-0000-1000-8000-00805F9B34FB")
    val CHAR_SERIAL_NUMBER = UUID.fromString("00002A25-0000-1000-8000-00805F9B34FB")
    val CHAR_HARDWARE_REVISION = UUID.fromString("00002A27-0000-1000-8000-00805F9B34FB")
    val CHAR_FIRMWARE_REVISION = UUID.fromString("00002A26-0000-1000-8000-00805F9B34FB")
    val CHAR_SOFTWARE_REVISION = UUID.fromString("00002A28-0000-1000-8000-00805F9B34FB")

    // Battery & Generic Access
    val CHAR_BATTERY_LEVEL = UUID.fromString("00002A19-0000-1000-8000-00805F9B34FB")
    val CHAR_DEVICE_NAME = UUID.fromString("00002A00-0000-1000-8000-00805F9B34FB")

    fun getHumanName(uuid: UUID): String? {
        return when (uuid) {
            CHAR_VEHICLE_TYPE -> "Vehicle Type"
            CHAR_DISPLAY_CAPABILITY -> "Display Capability"
            CHAR_SWITCH_TYPE -> "Switch Type"
            CHAR_CATEGORY_ID -> "Category Id"
            CHAR_SERIES_CODE -> "Series Code"
            CHAR_DESTINATION_ID -> "Destination Id"
            CHAR_DFU_FIRMWARE_VERSION -> "DFU Firmware Version"
            CHAR_MANUFACTURER_NAME -> "Manufacturer Name"
            CHAR_MODEL_NUMBER -> "Model Number"
            CHAR_SERIAL_NUMBER -> "Serial Number"
            CHAR_HARDWARE_REVISION -> "Hardware Revision"
            CHAR_FIRMWARE_REVISION -> "Firmware Revision"
            CHAR_SOFTWARE_REVISION -> "Software Revision"
            CHAR_BATTERY_LEVEL -> "Battery Level"
            CHAR_DEVICE_NAME -> "Device Name"
            else -> null
        }
    }

    fun getServiceName(uuid: UUID): String? {
        return when (uuid) {
            SERVICE_VEHICLE_INFO -> "Vehicle Information Service"
            SERVICE_DFU -> "DFU Service"
            SERVICE_UNKNOWN_1 -> "Unknown Vendor Service 1"
            SERVICE_UNKNOWN_2 -> "Unknown Vendor Service 2"
            SERVICE_UNKNOWN_3 -> "Unknown Vendor Service 3"
            SERVICE_SECURITY -> "Security Service"
            SERVICE_HID -> "HID Service (Do Not Read)"
            SERVICE_DEVICE_INFO -> "Device Information Service"
            SERVICE_BATTERY -> "Battery Service"
            SERVICE_GENERIC_ACCESS -> "Generic Access Service"
            else -> null
        }
    }
}
