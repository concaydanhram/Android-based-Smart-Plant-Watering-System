package com.smartplant.watering.data.model

/** State of the app's connection to the MQTT broker. */
sealed interface ConnectionState {
    data object Disconnected : ConnectionState
    data object Connecting : ConnectionState
    data object Connected : ConnectionState
    data class Error(val message: String) : ConnectionState
}

/** Online state of the ESP32, from its retained `status` topic (LWT). */
enum class DeviceStatus { UNKNOWN, ONLINE, OFFLINE }
