package com.smartplant.watering.data.mqtt

import com.smartplant.watering.data.model.ActuatorConfig
import com.smartplant.watering.data.model.DeviceConfig
import com.smartplant.watering.data.model.Telemetry
import org.json.JSONObject

/** JSON (de)serialization for the payloads exchanged with the ESP32. */
object GreenhouseJson {

    fun parseTelemetry(payload: String, receivedAt: Long): Telemetry? = runCatching {
        val o = JSONObject(payload)
        Telemetry(
            soilMoisture = o.optInt("soil", 0),
            soilValid = o.optBoolean("soilValid", true),
            airHumidity = o.optDouble("humidity", Double.NaN).toFloat(),
            temperature = o.optDouble("temperature", Double.NaN).toFloat(),
            dhtValid = o.optBoolean("dhtValid", true),
            lightLux = o.optDouble("lightLux", Double.NaN).toFloat(),
            lightValid = o.optBoolean("lightValid", true),
            pumpOn = o.optBoolean("pump", false),
            fanOn = o.optBoolean("fan", false),
            lightOn = o.optBoolean("light", false),
            receivedAt = receivedAt,
        )
    }.getOrNull()

    fun parseConfig(payload: String): DeviceConfig? = runCatching {
        val o = JSONObject(payload)
        val d = DeviceConfig()
        DeviceConfig(
            pump = ActuatorConfig(
                auto = o.optBoolean("isAuto", d.pump.auto),
                manualOn = o.optBoolean("isManual", d.pump.manualOn),
                threshold = o.optDouble("threshold", d.pump.threshold.toDouble()).toFloat(),
            ),
            fan = ActuatorConfig(
                auto = o.optBoolean("isFanAuto", d.fan.auto),
                manualOn = o.optBoolean("isFanManual", d.fan.manualOn),
                threshold = o.optDouble("humidityThreshold", d.fan.threshold.toDouble()).toFloat(),
            ),
            light = ActuatorConfig(
                auto = o.optBoolean("isLightAuto", d.light.auto),
                manualOn = o.optBoolean("isLightManual", d.light.manualOn),
                threshold = o.optDouble("lightThreshold", d.light.threshold.toDouble()).toFloat(),
            ),
        )
    }.getOrNull()

    /** Full command payload; the ESP32 resets any missing key to its default. */
    fun encodeCommand(config: DeviceConfig): String = JSONObject()
        .put("isAuto", config.pump.auto)
        .put("isManual", config.pump.manualOn)
        .put("threshold", config.pump.threshold.toInt())
        .put("isFanAuto", config.fan.auto)
        .put("isFanManual", config.fan.manualOn)
        .put("humidityThreshold", config.fan.threshold.toDouble())
        .put("isLightAuto", config.light.auto)
        .put("isLightManual", config.light.manualOn)
        .put("lightThreshold", config.light.threshold.toDouble())
        .toString()
}
