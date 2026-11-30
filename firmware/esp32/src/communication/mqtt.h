#pragma once

#include "../sensors/sensors.h"
#include "../control/control.h"

void initMQTT();

void maintainMQTT();

bool isMQTTConnected();

void publishTelemetry(
    const SensorData &sensor,
    const ActuatorState &actuator
);
