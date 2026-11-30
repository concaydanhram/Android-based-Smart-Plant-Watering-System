package com.smartplant.watering.di

import com.smartplant.watering.data.mqtt.MqttClientManager
import com.smartplant.watering.data.mqtt.MqttSettings
import com.smartplant.watering.data.repository.GreenhouseRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual dependency container, created once in SmartPlantApplication. */
class AppContainer {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val mqttSettings = MqttSettings.fromBuildConfig()

    private val mqttClient = MqttClientManager(mqttSettings, appScope)

    val greenhouseRepository = GreenhouseRepository(mqttClient, mqttSettings.topics, appScope)
}
