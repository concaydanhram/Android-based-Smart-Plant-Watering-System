#include "tasks.h"

#include "../config/config.h"

#include "../sensors/sensors.h"

#include "../actuators/actuators.h"

#include "../control/control.h"

#include "../communication/wifi.h"
#include "../communication/mqtt.h"

#include <Arduino.h>

SemaphoreHandle_t dataMutex;

SensorData sensorData;

ControlConfig controlConfig;

ActuatorState actuatorState;

// ==================================================
// SENSOR TASK
// ==================================================

void TaskSensor(void *pv)
{
    unsigned long lastDHTRead = 0;

    for (;;)
    {
        SensorData localSensor;

        if (xSemaphoreTake(
            dataMutex,
            portMAX_DELAY) == pdTRUE)
        {
            localSensor = sensorData;
            xSemaphoreGive(dataMutex);
        }

        readSoil(localSensor);

        if (millis() - lastDHTRead >= DHT_INTERVAL_MS)
        {
            readDHT(localSensor);
            lastDHTRead = millis();
        }

        readLight(localSensor);

        if (xSemaphoreTake(
            dataMutex,
            portMAX_DELAY) == pdTRUE)
        {
            sensorData = localSensor;

            updateControl(
                sensorData,
                controlConfig,
                actuatorState
            );

            localSensor = sensorData;

            xSemaphoreGive(dataMutex);
        }

        applyPumpHardware(actuatorState.pumpState);
        applyFanHardware(actuatorState.fanState);
        applyLightHardware(actuatorState.lightState);

        vTaskDelay(
            pdMS_TO_TICKS(SENSOR_INTERVAL_MS)
        );
    }
}

// ==================================================
// NETWORK TASK
// ==================================================

void TaskNetwork(void *pv)
{
    unsigned long lastPublish = 0;

    for (;;)
    {
        maintainWiFi();

        maintainMQTT();

        if (isMQTTConnected() &&
            millis() - lastPublish >= MQTT_INTERVAL_MS)
        {
            SensorData localSensor;
            ActuatorState localActuator;

            if (xSemaphoreTake(
                dataMutex,
                pdMS_TO_TICKS(100)) == pdTRUE)
            {
                localSensor = sensorData;
                localActuator = actuatorState;

                xSemaphoreGive(dataMutex);

                publishTelemetry(
                    localSensor,
                    localActuator
                );

                lastPublish = millis();
            }
        }

        vTaskDelay(pdMS_TO_TICKS(10));
    }
}

// ==================================================
// INITIALIZE TASKS
// ==================================================

void initGreenhouseTasks()
{
    dataMutex = xSemaphoreCreateMutex();

    if (dataMutex == NULL)
    {
        Serial.println("[ERROR] Mutex creation failed");

        while (true)
            vTaskDelay(pdMS_TO_TICKS(1000));
    }

    xTaskCreatePinnedToCore(
        TaskSensor,
        "SensorTask",
        4096,
        NULL,
        1,
        NULL,
        1
    );

    xTaskCreatePinnedToCore(
        TaskNetwork,
        "NetworkTask",
        12288,  // extra stack for the TLS (mbedTLS) handshake
        NULL,
        1,
        NULL,
        0
    );
}
