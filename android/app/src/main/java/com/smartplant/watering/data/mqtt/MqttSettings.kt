package com.smartplant.watering.data.mqtt

import com.smartplant.watering.BuildConfig

/** Broker connection settings. Values come from local.properties via BuildConfig. */
data class MqttSettings(
    val host: String,
    val port: Int,
    val username: String,
    val password: String,
    val deviceId: String,
) {
    /** EMQX Serverless only accepts TLS, so always use ssl://. */
    val serverUri: String get() = "ssl://$host:$port"

    val hasCredentials: Boolean get() = username.isNotBlank() && password.isNotBlank()

    val topics: MqttTopics get() = MqttTopics(deviceId)

    companion object {
        fun fromBuildConfig() = MqttSettings(
            host = BuildConfig.MQTT_HOST,
            port = BuildConfig.MQTT_PORT,
            username = BuildConfig.MQTT_USERNAME,
            password = BuildConfig.MQTT_PASSWORD,
            deviceId = BuildConfig.DEVICE_ID,
        )
    }
}

/** Topics shared with the ESP32 firmware (see firmware/esp32/src/config/config.h). */
data class MqttTopics(val deviceId: String) {
    private val base = "greenhouse/$deviceId"

    val telemetry = "$base/telemetry" // ESP32 -> app
    val status = "$base/status"       // ESP32 -> app, retained "online"/"offline"
    val config = "$base/config"       // ESP32 -> app, retained current config
    val command = "$base/command"     // app -> ESP32, retained new config

    val subscriptions: List<String> get() = listOf(telemetry, status, config)
}
