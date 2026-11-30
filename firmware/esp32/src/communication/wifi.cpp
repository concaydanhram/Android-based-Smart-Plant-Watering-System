
#include "wifi.h"
#include "../config/config.h"

#include <Arduino.h>
#include <WiFi.h>

void initWiFi()
{
    WiFi.mode(WIFI_STA);

    WiFi.begin(
        WIFI_SSID,
        WIFI_PASSWORD
    );

    Serial.println("[WIFI] Connecting...");
}

void maintainWiFi()
{
    static unsigned long lastReconnect = 0;

    if (WiFi.status() == WL_CONNECTED)
        return;

    if (millis() - lastReconnect >= WIFI_RECONNECT_MS)
    {
        WiFi.reconnect();

        lastReconnect = millis();

        Serial.println("[WIFI] Reconnecting...");
    }
}

bool isWiFiConnected()
{
    return WiFi.status() == WL_CONNECTED;
}
