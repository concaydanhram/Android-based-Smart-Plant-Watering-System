package com.smartplant.watering.data.repository

import com.smartplant.watering.data.model.ConnectionState
import com.smartplant.watering.data.model.DeviceConfig
import com.smartplant.watering.data.model.DeviceStatus
import com.smartplant.watering.data.model.Telemetry
import com.smartplant.watering.data.mqtt.GreenhouseJson
import com.smartplant.watering.data.mqtt.IncomingMessage
import com.smartplant.watering.data.mqtt.MqttClientManager
import com.smartplant.watering.data.mqtt.MqttTopics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Single source of truth for the greenhouse device, backed by EMQX MQTT. */
class GreenhouseRepository(
    private val mqtt: MqttClientManager,
    private val topics: MqttTopics,
    scope: CoroutineScope,
) {
    val connectionState: StateFlow<ConnectionState> = mqtt.connectionState

    private val _telemetry = MutableStateFlow<Telemetry?>(null)
    val telemetry: StateFlow<Telemetry?> = _telemetry.asStateFlow()

    private val _deviceConfig = MutableStateFlow<DeviceConfig?>(null)
    val deviceConfig: StateFlow<DeviceConfig?> = _deviceConfig.asStateFlow()

    private val _deviceStatus = MutableStateFlow(DeviceStatus.UNKNOWN)
    val deviceStatus: StateFlow<DeviceStatus> = _deviceStatus.asStateFlow()

    init {
        scope.launch { mqtt.incoming.collect(::handle) }
    }

    fun start() = mqtt.connect(topics.subscriptions)

    fun stop() = mqtt.disconnect()

    /** Sends the full config, retained so the ESP32 also gets it after a reboot. */
    suspend fun sendConfig(config: DeviceConfig) {
        mqtt.publish(
            topic = topics.command,
            payload = GreenhouseJson.encodeCommand(config),
            qos = 1,
            retained = true,
        )
    }

    private fun handle(message: IncomingMessage) {
        when (message.topic) {
            topics.telemetry ->
                GreenhouseJson.parseTelemetry(message.payload, System.currentTimeMillis())
                    ?.let { _telemetry.value = it.copy(fromRetained = message.retained) }

            topics.config ->
                GreenhouseJson.parseConfig(message.payload)?.let { _deviceConfig.value = it }

            topics.status -> _deviceStatus.value = when (message.payload.trim().lowercase()) {
                "online" -> DeviceStatus.ONLINE
                "offline" -> DeviceStatus.OFFLINE
                else -> DeviceStatus.UNKNOWN
            }
        }
    }
}
