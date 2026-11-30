#pragma once

// ================= WIFI =================

#define WIFI_SSID       "An_Home T3"
#define WIFI_PASSWORD   "*12345678#"

// ================= MQTT =================

// EMQX Serverless (MQTT over TLS)
#define MQTT_BROKER     "g04c2014.ala.asia-southeast1.emqxsl.com"
#define MQTT_PORT       8883

// TODO: replace with the username/password created in
// EMQX Console -> Access Control -> Authentication.
// (Not the Deployment API Key - that one is for the REST API only.)
#define MQTT_USERNAME   "esp32"
#define MQTT_PASSWORD   "123456"

#define MQTT_RECONNECT_MS 5000

#define DEVICE_ID       "GH-000001"

#define TOPIC_TELEMETRY "greenhouse/" DEVICE_ID "/telemetry"
#define TOPIC_COMMAND   "greenhouse/" DEVICE_ID "/command"
#define TOPIC_STATUS    "greenhouse/" DEVICE_ID "/status"
#define TOPIC_CONFIG    "greenhouse/" DEVICE_ID "/config"   // retained, current control config

// ================= GPIO =================

#define SOIL_PIN        35
#define PUMP_PIN        25

#define LED_ON_PIN      22
#define LED_OFF_PIN     23

#define DHT_PIN         26
#define DHT_TYPE        11

#define FAN_PIN         18
#define LIGHT_PIN       27

#define I2C_SDA         21
#define I2C_SCL         19

// ================= SOIL =================

#define DRY_ADC         3000
#define WET_ADC         1500
#define ADC_MAX         4095

// ================= DEFAULT THRESHOLDS =================

#define DEFAULT_SOIL_THRESHOLD  50
#define DEFAULT_HUMIDITY_THRESHOLD 80.0   // % RH, fan on at or above
#define DEFAULT_LIGHT_THRESHOLD 300.0

// ================= HYSTERESIS =================

#define SOIL_HYSTERESIS  5
#define HUMIDITY_HYSTERESIS 5.0
#define LIGHT_HYSTERESIS 50.0

// ================= TIMING =================

#define SENSOR_INTERVAL_MS       1000
#define DHT_INTERVAL_MS          2000
#define MQTT_INTERVAL_MS         2000
#define WIFI_RECONNECT_MS        5000
