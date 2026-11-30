#pragma once

#include <freertos/FreeRTOS.h>
#include <freertos/semphr.h>

void initGreenhouseTasks();

extern SemaphoreHandle_t dataMutex;
