#pragma once

struct SensorData
{
    int soilPercent = 0;

    float temperature = 0;
    float humidity = 0;
    float lightLux = 0;

    bool soilValid = false;
    bool dhtValid = false;
    bool lightValid = false;
};

void initSensors();

void readSoil(SensorData &data);

void readDHT(SensorData &data);

void readLight(SensorData &data);

int convertMoisture(int raw);
