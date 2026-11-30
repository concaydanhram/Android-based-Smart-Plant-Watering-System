#include "mqtt.h"
#include "wifi.h"
#include "../config/config.h"
#include "../config/ca_cert.h"

#include <Arduino.h>
#include <WiFi.h>
#include <WiFiClientSecure.h>
#include <PubSubClient.h>
#include <ArduinoJson.h>

WiFiClientSecure wifiClient;

PubSubClient mqttClient(wifiClient);

extern ControlConfig controlConfig;
extern SemaphoreHandle_t dataMutex;

// Set when the config changed; published from maintainMQTT()
// (not inside the callback, because PubSubClient shares one buffer).
static volatile bool configDirty = true;

static void publishConfig()
{
    StaticJsonDocument<512> doc;

    if (xSemaphoreTake(
        dataMutex,
        pdMS_TO_TICKS(100)) != pdTRUE)
        return;

    doc["isAuto"] = controlConfig.autoMode;
    doc["isManual"] = controlConfig.manualMode;
    doc["threshold"] = controlConfig.threshold;

    doc["isFanAuto"] = controlConfig.fanAutoMode;
    doc["isFanManual"] = controlConfig.fanManualMode;
    doc["humidityThreshold"] = controlConfig.humidityThreshold;

    doc["isLightAuto"] = controlConfig.lightAutoMode;
    doc["isLightManual"] = controlConfig.lightManualMode;
    doc["lightThreshold"] = controlConfig.lightThreshold;

    xSemaphoreGive(dataMutex);

    char buffer[512];

    size_t length = serializeJson(
        doc,
        buffer,
        sizeof(buffer)
    );

    if (mqttClient.publish(
        TOPIC_CONFIG,
        (const uint8_t*)buffer,
        length,
        true))
    {
        configDirty = false;
    }
}

void mqttCallback(
    char* topic,
    byte* payload,
    unsigned int length)
{
    if (strcmp(topic, TOPIC_COMMAND) != 0)
        return;

    StaticJsonDocument<512> doc;

    if (deserializeJson(doc, payload, length))
    {
        Serial.println("[MQTT] Invalid JSON");
        return;
    }

    if (xSemaphoreTake(
        dataMutex,
        pdMS_TO_TICKS(100)) != pdTRUE)
        return;

    controlConfig.autoMode =
        doc["isAuto"] | true;

    controlConfig.manualMode =
        doc["isManual"] | false;

    controlConfig.threshold =
        doc["threshold"] | DEFAULT_SOIL_THRESHOLD;

    controlConfig.fanAutoMode =
        doc["isFanAuto"] | true;

    controlConfig.fanManualMode =
        doc["isFanManual"] | false;

    controlConfig.humidityThreshold =
        doc["humidityThreshold"] |
        DEFAULT_HUMIDITY_THRESHOLD;

    controlConfig.lightAutoMode =
        doc["isLightAuto"] | true;

    controlConfig.lightManualMode =
        doc["isLightManual"] | false;

    controlConfig.lightThreshold =
        doc["lightThreshold"] |
        DEFAULT_LIGHT_THRESHOLD;

    xSemaphoreGive(dataMutex);

    configDirty = true;

    Serial.println("[MQTT] Command updated");
}

void initMQTT()
{
    // Verify the EMQX broker certificate (TLS, port 8883)
    wifiClient.setCACert(EMQX_CA_CERT);

    mqttClient.setServer(
        MQTT_BROKER,
        MQTT_PORT
    );

    mqttClient.setCallback(mqttCallback);

    mqttClient.setBufferSize(512);

    mqttClient.setKeepAlive(30);

    mqttClient.setSocketTimeout(5);
}

void maintainMQTT()
{
    if (!isWiFiConnected())
        return;

    static unsigned long lastAttempt = 0;

    // A TLS handshake blocks for a few seconds, so do not retry every loop
    if (!mqttClient.connected() &&
        (lastAttempt == 0 ||
         millis() - lastAttempt >= MQTT_RECONNECT_MS))
    {
        lastAttempt = millis();

        Serial.println("[MQTT] Connecting (TLS)...");

        String clientId = String(DEVICE_ID) +
            "-" +
            String((uint32_t)ESP.getEfuseMac(), HEX);

        bool connected = mqttClient.connect(
            clientId.c_str(),
            MQTT_USERNAME,
            MQTT_PASSWORD,
            TOPIC_STATUS,
            1,
            true,
            "offline"
        );

        if (connected)
        {
            mqttClient.subscribe(TOPIC_COMMAND, 1);

            mqttClient.publish(
                TOPIC_STATUS,
                "online",
                true
            );

            configDirty = true;

            Serial.println("[MQTT] Connected");
        }
        else
        {
            Serial.printf(
                "[MQTT] Failed: %d\n",
                mqttClient.state()
            );
        }
    }

    if (mqttClient.connected())
    {
        mqttClient.loop();

        if (configDirty)
            publishConfig();
    }
}

bool isMQTTConnected()
{
    return mqttClient.connected();
}

void publishTelemetry(
    const SensorData &sensor,
    const ActuatorState &actuator)
{
    if (!mqttClient.connected())
        return;

    StaticJsonDocument<512> doc;

    doc["deviceId"] = DEVICE_ID;

    doc["soil"] = sensor.soilPercent;
    doc["temperature"] = sensor.temperature;
    doc["humidity"] = sensor.humidity;
    doc["lightLux"] = sensor.lightLux;

    doc["soilValid"] = sensor.soilValid;
    doc["dhtValid"] = sensor.dhtValid;
    doc["lightValid"] = sensor.lightValid;

    doc["pump"] = actuator.pumpState;
    doc["fan"] = actuator.fanState;
    doc["light"] = actuator.lightState;

    char buffer[512];

    size_t length = serializeJson(
        doc,
        buffer,
        sizeof(buffer)
    );

    // Retained: the broker keeps only the latest telemetry frame,
    // so the app shows a value right after it connects.
    mqttClient.publish(
        TOPIC_TELEMETRY,
        (const uint8_t*)buffer,
        length,
        true
    );
}
