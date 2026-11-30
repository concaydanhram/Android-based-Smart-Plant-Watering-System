#include "actuators.h"
#include "../config/config.h"

#include <Arduino.h>

void initActuators()
{
    pinMode(PUMP_PIN, OUTPUT);

    pinMode(LED_ON_PIN, OUTPUT);
    pinMode(LED_OFF_PIN, OUTPUT);

    pinMode(FAN_PIN, OUTPUT);
    pinMode(LIGHT_PIN, OUTPUT);

    // Safe initial state
    applyPumpHardware(false);
    applyFanHardware(false);
    applyLightHardware(false);
}

void applyPumpHardware(bool state)
{
    digitalWrite(PUMP_PIN, state ? HIGH : LOW);

    digitalWrite(LED_ON_PIN, state ? HIGH : LOW);
    digitalWrite(LED_OFF_PIN, state ? LOW : HIGH);

    Serial.printf("[PUMP] %s\n", state ? "ON" : "OFF");
}

void applyFanHardware(bool state)
{
    digitalWrite(FAN_PIN, state ? HIGH : LOW);

    Serial.printf("[FAN] %s\n", state ? "ON" : "OFF");
}

void applyLightHardware(bool state)
{
    digitalWrite(LIGHT_PIN, state ? HIGH : LOW);

    Serial.printf("[LIGHT] %s\n", state ? "ON" : "OFF");
}
