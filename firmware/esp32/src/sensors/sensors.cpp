#include "sensors.h"
#include "../config/config.h"

#include <Arduino.h>
#include <DHT.h>
#include <Wire.h>
#include <BH1750.h>
#include <math.h>

DHT dht(DHT_PIN, DHT_TYPE);

BH1750 lightMeter;

bool bh1750Ready = false;

void initSensors()
{
    dht.begin();

    Wire.begin(I2C_SDA, I2C_SCL);

    bh1750Ready = lightMeter.begin(
        BH1750::CONTINUOUS_HIGH_RES_MODE
    );

    Serial.printf(
        "[BH1750] %s\n",
        bh1750Ready ? "READY" : "FAILED"
    );
}

int convertMoisture(int raw)
{
    if (DRY_ADC == WET_ADC)
        return 0;

    int moisture =
        ((DRY_ADC - raw) * 100) /
        (DRY_ADC - WET_ADC);

    return constrain(moisture, 0, 100);
}

void readSoil(SensorData &data)
{
    int raw = 0;

    for (int i = 0; i < 5; i++)
    {
        raw += analogRead(SOIL_PIN);
        delay(5);
    }

    raw /= 5;

    data.soilValid = raw >= 0 && raw <= ADC_MAX;

    if (data.soilValid)
        data.soilPercent = convertMoisture(raw);
}

void readDHT(SensorData &data)
{
    float temp = dht.readTemperature();
    float hum = dht.readHumidity();

    data.dhtValid =
        !isnan(temp) &&
        !isnan(hum) &&
        temp >= -20 && temp <= 60 &&
        hum >= 0 && hum <= 100;

    if (data.dhtValid)
    {
        data.temperature = temp;
        data.humidity = hum;
    }
}

void readLight(SensorData &data)
{
    if (!bh1750Ready)
    {
        data.lightValid = false;
        return;
    }

    float lux = lightMeter.readLightLevel();

    data.lightValid =
        !isnan(lux) && lux >= 0;

    if (data.lightValid)
        data.lightLux = lux;
}
