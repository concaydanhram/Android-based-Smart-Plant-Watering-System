#include "control.h"
#include "../config/config.h"

void updateControl(
    const SensorData &sensor,
    const ControlConfig &config,
    ActuatorState &state)
{
    // ================= PUMP =================

    if (config.autoMode)
    {
        if (sensor.soilValid)
        {
            if (sensor.soilPercent <
                config.threshold - SOIL_HYSTERESIS)
            {
                state.pumpState = true;
            }
            else if (sensor.soilPercent >
                     config.threshold + SOIL_HYSTERESIS)
            {
                state.pumpState = false;
            }
        }
        else
        {
            state.pumpState = false;
        }
    }
    else
    {
        state.pumpState = config.manualMode;
    }

    // ================= FAN (air humidity) =================
    // On when humidity >= threshold, off when it drops
    // below threshold - hysteresis.

    if (config.fanAutoMode)
    {
        if (sensor.dhtValid)
        {
            if (sensor.humidity >=
                config.humidityThreshold)
            {
                state.fanState = true;
            }
            else if (sensor.humidity <=
                     config.humidityThreshold -
                     HUMIDITY_HYSTERESIS)
            {
                state.fanState = false;
            }
        }
        else
        {
            state.fanState = false;
        }
    }
    else
    {
        state.fanState = config.fanManualMode;
    }

    // ================= LIGHT (light intensity) =================
    // On when lux < threshold, off when it rises
    // above threshold + hysteresis.

    if (config.lightAutoMode)
    {
        if (sensor.lightValid)
        {
            if (sensor.lightLux < config.lightThreshold)
            {
                state.lightState = true;
            }
            else if (sensor.lightLux >
                     config.lightThreshold +
                     LIGHT_HYSTERESIS)
            {
                state.lightState = false;
            }
        }
        else
        {
            state.lightState = false;
        }
    }
    else
    {
        state.lightState = config.lightManualMode;
    }
}
