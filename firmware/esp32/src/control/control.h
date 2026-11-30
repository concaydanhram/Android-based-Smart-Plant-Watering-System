#pragma once

#include "../sensors/sensors.h"

struct ControlConfig
{
    bool autoMode = true;
    bool manualMode = false;

    int threshold = 50;

    bool fanAutoMode = true;
    bool fanManualMode = false;

    float humidityThreshold = 80.0;   // fan: air humidity %

    bool lightAutoMode = true;
    bool lightManualMode = false;

    float lightThreshold = 300.0;     // light: lux
};

struct ActuatorState
{
    bool pumpState = false;
    bool fanState = false;
    bool lightState = false;
};

void updateControl(
    const SensorData &sensor,
    const ControlConfig &config,
    ActuatorState &state
);
