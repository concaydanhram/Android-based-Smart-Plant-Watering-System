package com.smartplant.watering.data.model

/** One telemetry frame published by the ESP32 on `greenhouse/<id>/telemetry`. */
data class Telemetry(
    val soilMoisture: Int,
    val soilValid: Boolean,
    val airHumidity: Float,
    val temperature: Float,
    val dhtValid: Boolean,
    val lightLux: Float,
    val lightValid: Boolean,
    val pumpOn: Boolean,
    val fanOn: Boolean,
    val lightOn: Boolean,
    val receivedAt: Long,
    /** Replayed from the broker's retained copy: the last known value, time unknown. */
    val fromRetained: Boolean = false,
)
