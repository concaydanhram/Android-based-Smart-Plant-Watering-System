package com.smartplant.watering.data.model

enum class Actuator { PUMP, FAN, LIGHT }

/**
 * Control settings for one actuator.
 * - [auto] = true  -> the ESP32 switches it by [threshold] (with hysteresis).
 * - [auto] = false -> it follows [manualOn].
 */
data class ActuatorConfig(
    val auto: Boolean = true,
    val manualOn: Boolean = false,
    val threshold: Float,
)

/** Mirrors `ControlConfig` in the ESP32 firmware. */
data class DeviceConfig(
    val pump: ActuatorConfig = ActuatorConfig(threshold = 50f),   // soil moisture %
    val fan: ActuatorConfig = ActuatorConfig(threshold = 80f),    // air humidity %
    val light: ActuatorConfig = ActuatorConfig(threshold = 300f), // light intensity lux
) {
    operator fun get(actuator: Actuator): ActuatorConfig = when (actuator) {
        Actuator.PUMP -> pump
        Actuator.FAN -> fan
        Actuator.LIGHT -> light
    }

    fun with(actuator: Actuator, transform: (ActuatorConfig) -> ActuatorConfig): DeviceConfig =
        when (actuator) {
            Actuator.PUMP -> copy(pump = transform(pump))
            Actuator.FAN -> copy(fan = transform(fan))
            Actuator.LIGHT -> copy(light = transform(light))
        }
}
