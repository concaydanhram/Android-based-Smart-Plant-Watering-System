#include "src/config/config.h"

#include "src/sensors/sensors.h"
#include "src/actuators/actuators.h"

#include "src/communication/wifi.h"
#include "src/communication/mqtt.h"

#include "src/tasks/tasks.h"

void setup()
{
    Serial.begin(115200);

    // Initialize GPIO
    pinMode(SOIL_PIN, INPUT);

    analogReadResolution(12);

    analogSetPinAttenuation(
        SOIL_PIN,
        ADC_11db
    );

    // Initialize hardware
    initActuators();

    // Initialize sensors
    initSensors();

    // Initialize communication
    initWiFi();
    initMQTT();

    // Initialize FreeRTOS
    initGreenhouseTasks();

    Serial.println("[SYSTEM] Smart Greenhouse Started");
}

void loop()
{
    vTaskDelay(pdMS_TO_TICKS(1000));
}
