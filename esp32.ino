#include <WiFi.h>
#include <HTTPClient.h>
#include <ArduinoJson.h>

#define WIFI_SSID "PhamQuangTrung"
#define WIFI_PASSWORD "h4ymwyx6"

#define FIREBASE_URL "https://project-2-6876f-default-rtdb.asia-southeast1.firebasedatabase.app"

#define ADC_MAX 4095

// ================= PIN =================

const int soilPin = 35;
const int pumpPin = 25;
const int ledOn = 22;
const int ledOff = 23;

// ================= SHARED DATA =================

volatile int soilPercent = 0;
volatile bool pumpState = false;

volatile bool autoMode = true;
volatile bool manualMode = false;
volatile int threshold = 50;

SemaphoreHandle_t dataMutex;

// =======================================

int convertMoisture(int raw)
{
    return 100 - ((raw * 100) / ADC_MAX);
}

// =======================================

void applyPumpHardware(bool state)
{
    digitalWrite(pumpPin, state ? HIGH : LOW);

    digitalWrite(ledOn, state ? HIGH : LOW);
    digitalWrite(ledOff, state ? LOW : HIGH);

    Serial.printf(
        "[PUMP] %s\n",
        state ? "ON" : "OFF"
    );
}

// =======================================

void uploadSensorData()
{
    HTTPClient http;

    String url = String(FIREBASE_URL) + "/sensor.json";

    http.begin(url);
    http.addHeader("Content-Type", "application/json");

    String json =
        "{\"soil\":" +
        String(soilPercent) +
        ",\"pump\":" +
        String(pumpState ? "true" : "false") +
        "}";

    int code = http.PUT(json);

    Serial.printf(
        "[UPLOAD] HTTP=%d Soil=%d Pump=%d\n",
        code,
        soilPercent,
        pumpState
    );

    http.end();
}

// =======================================

void uploadHeartbeat()
{
    HTTPClient http;

    String url =
        String(FIREBASE_URL) +
        "/device/lastSeen.json";

    http.begin(url);
    http.addHeader("Content-Type", "application/json");

    int code = http.PUT(String(millis()));

    Serial.printf(
        "[HEARTBEAT] HTTP=%d\n",
        code
    );

    http.end();
}

// =======================================

void readControl()
{
    HTTPClient http;

    String url =
        String(FIREBASE_URL) +
        "/control.json";

    http.begin(url);

    int code = http.GET();

    if(code == HTTP_CODE_OK)
    {
        String payload = http.getString();

        StaticJsonDocument<256> doc;

        DeserializationError err =
            deserializeJson(doc, payload);

        if(!err)
        {
            bool newAuto =
                doc["isAuto"] | true;

            bool newManual =
                doc["isManual"] | false;

            int newThreshold =
                doc["threshold"] | 50;

            if(xSemaphoreTake(
                    dataMutex,
                    pdMS_TO_TICKS(100)))
            {
                autoMode = newAuto;
                manualMode = newManual;
                threshold = newThreshold;

                xSemaphoreGive(dataMutex);
            }

            Serial.printf(
                "[CONTROL] Auto=%d Manual=%d Threshold=%d\n",
                autoMode,
                manualMode,
                threshold
            );
        }
    }
    else
    {
        Serial.printf(
            "[CONTROL] GET FAIL HTTP=%d\n",
            code
        );
    }

    http.end();
}

// =======================================

void TaskSensor(void *pv)
{
    for(;;)
    {
        int raw = analogRead(soilPin);

        int moisture =
            constrain(
                convertMoisture(raw),
                0,
                100);

        bool newPump = false;

        if(xSemaphoreTake(
                dataMutex,
                pdMS_TO_TICKS(100)))
        {
            soilPercent = moisture;

            if(autoMode)
            {
                if(soilPercent <
                   (threshold - 5))
                {
                    newPump = true;
                }
                else if(
                    soilPercent >
                    (threshold + 5))
                {
                    newPump = false;
                }
                else
                {
                    newPump = pumpState;
                }
            }
            else
            {
                newPump = manualMode;
            }

            pumpState = newPump;

            xSemaphoreGive(dataMutex);
        }

        applyPumpHardware(newPump);

        Serial.printf(
            "[SENSOR] Raw=%d Soil=%d%%\n",
            raw,
            moisture
        );

        vTaskDelay(
            pdMS_TO_TICKS(500));
    }
}

// =======================================

void TaskNetwork(void *pv)
{
    unsigned long lastUpload = 0;
    unsigned long lastControl = 0;
    unsigned long lastHeartbeat = 0;

    for(;;)
    {
        if(WiFi.status() == WL_CONNECTED)
        {
            unsigned long now = millis();

            if(now - lastControl > 2000)
            {
                readControl();
                lastControl = now;
            }

            if(now - lastUpload > 2000)
            {
                uploadSensorData();
                lastUpload = now;
            }

            if(now - lastHeartbeat > 30000)
            {
                uploadHeartbeat();
                lastHeartbeat = now;
            }
        }
        else
        {
            Serial.println(
                "[WIFI] Disconnected");
        }

        vTaskDelay(
            pdMS_TO_TICKS(200));
    }
}

// =======================================

void setup()
{
    Serial.begin(115200);

    pinMode(soilPin, INPUT);

    pinMode(pumpPin, OUTPUT);
    pinMode(ledOn, OUTPUT);
    pinMode(ledOff, OUTPUT);

    dataMutex = xSemaphoreCreateMutex();

    Serial.println();
    Serial.println("Connecting WiFi...");

    WiFi.begin(
        WIFI_SSID,
        WIFI_PASSWORD);

    while(WiFi.status()
          != WL_CONNECTED)
    {
        delay(500);
        Serial.print(".");
    }

    Serial.println();
    Serial.println("WiFi Connected");

    Serial.print("IP: ");
    Serial.println(
        WiFi.localIP());

    xTaskCreatePinnedToCore(
        TaskSensor,
        "SensorTask",
        4096,
        NULL,
        1
        NULL,
        1);

    xTaskCreatePinnedToCore(
        TaskNetwork,
        "NetworkTask",
        8192,
        NULL,
        1,
        NULL,
        0);
}

void loop()
{
    vTaskDelay(
        pdMS_TO_TICKS(1000));
}
