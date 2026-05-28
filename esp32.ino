#include <WiFi.h>
#include <Firebase.h>

#define REFERENCE_URL "https://project-2-6876f-default-rtdb.asia-southeast1.firebasedatabase.app/"
#define ADC_MAX 4095

// ================= WIFI =================
char ssid[] = "PhamQuangTrung";
char pass[] = "h4ymwyx6";

// ================= FIREBASE =================
Firebase fb(REFERENCE_URL);

// ================= PIN =================
const int soilPin = 35;
const int pumpPin = 25;
const int ledOn = 22;
const int ledOff = 23;

// ================= STATE =================
bool autoMode = true;
bool manualMode = false;
bool pumpState = false;

int soilPercent = 0;
int threshold = 50;

// ================= TIMER =================
unsigned long lastHeartbeat = 0;
unsigned long lastSensorTime = 0;
unsigned long lastFirebaseTime = 0;
unsigned long lastWiFiCheck = 0;
unsigned long pumpStartTime = 0;

// ================= CONFIG =================
const unsigned long HEARTBEAT_INTERVAL = 2000;
const unsigned long SENSOR_INTERVAL = 500;
const unsigned long FIREBASE_INTERVAL = 2000;
const unsigned long MIN_PUMP_TIME = 3000;

// ================= UTILS =================
int convertMoisture(int raw) {
  return 100 - (raw * 100 / ADC_MAX);
}

// ================= PUMP =================
void startPump() {
  if (pumpState) return;

  pumpState = true;
  pumpStartTime = millis();

  digitalWrite(pumpPin, HIGH);
  digitalWrite(ledOn, HIGH);
  digitalWrite(ledOff, LOW);

  Serial.println("PUMP ON");
}

void stopPump() {
  if (!pumpState) return;
  // Đảm bảo chạy tối thiểu MIN_PUMP_TIME để tránh đóng/ngắt rơ-le liên tục
  if (millis() - pumpStartTime < MIN_PUMP_TIME) return;

  pumpState = false;

  digitalWrite(pumpPin, LOW);
  digitalWrite(ledOn, LOW);
  digitalWrite(ledOff, HIGH);

  Serial.println("PUMP OFF");
}

// ================= FIREBASE =================
void syncFirebase() {
  fb.getBool("control/isAuto", autoMode);
  fb.getBool("control/isManual", manualMode);
  fb.getInt("control/threshold", threshold);

  fb.setInt("sensor/soil", soilPercent);
  fb.setBool("sensor/pump", pumpState);
}

// ================= SETUP =================
void setup() {
  Serial.begin(115200);

  pinMode(soilPin, INPUT);
  pinMode(pumpPin, OUTPUT);
  pinMode(ledOn, OUTPUT);
  pinMode(ledOff, OUTPUT);

  digitalWrite(pumpPin, LOW);

  WiFi.begin(ssid, pass);
  Serial.print("Connecting WiFi");
  while (WiFi.status() != WL_CONNECTED) {
    delay(300);
    Serial.print(".");
  }
  Serial.println("\nWiFi Connected!");
}

// ================= LOOP =================
void loop() {
  unsigned long now = millis();

  // =====================================================
  // 1. ƯU TIÊN CAO NHẤT: ĐỌC CẢM BIẾN & ĐIỀU KHIỂN BƠM
  // =====================================================
  if (now - lastSensorTime >= SENSOR_INTERVAL) {
    lastSensorTime = now;
    int raw = analogRead(soilPin);
    soilPercent = constrain(convertMoisture(raw), 0, 100);
  }

  // Logic chạy bơm luôn được thực thi mượt mà
  if (autoMode) {
    if (soilPercent < threshold) startPump();
    else stopPump();
  } else {
    if (manualMode) startPump();
    else stopPump();
  }

  // =====================================================
  // 2. DUY TRÌ WIFI & TỰ ĐỘNG RECONNECT
  // =====================================================
  if (WiFi.status() != WL_CONNECTED) {
    if (now - lastWiFiCheck >= 5000) {
      Serial.println("WiFi disconnected. Reconnecting...");
      WiFi.disconnect();
      WiFi.reconnect();
      lastWiFiCheck = now;
    }
    return; 
  }

  // =====================================================
  // 3. ĐỒNG BỘ FIREBASE (Chỉ chạy khi có mạng)
  // =====================================================
  if (now - lastHeartbeat >= HEARTBEAT_INTERVAL) {
    lastHeartbeat = now;
    fb.setInt("device/lastSeen", now);
  }

  if (now - lastFirebaseTime >= FIREBASE_INTERVAL) {
    lastFirebaseTime = now;
    syncFirebase();
  }
}
