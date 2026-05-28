# Android-based Smart Plant Watering System 🌱💧

A smart agricultural and home IoT solution designed to monitor plant environments in real-time and automate the watering process. This project integrates an ESP32 microcontroller with a native Android application, using Firebase to ensure seamless data synchronization.

## 🚀 Features
* **Real-time Monitoring:** View live sensor data (e.g., soil moisture, temperature, humidity) directly on the Android app.
* **Remote Control:** Manually trigger the water pump from anywhere using the mobile application.
* **Cloud Synchronization:** Utilizes Firebase Realtime Database for instant, low-latency communication between the ESP32 hardware and the Android client.
* **Automated Watering:** Executes predefined logic on the ESP32 to water plants automatically when soil moisture drops below a specific threshold.

## 🛠️ Tech Stack
**Hardware:**
* ESP32 Microcontroller
* Soil Moisture Sensor (and other environmental sensors)
* Water Pump & Relay Module

**Firmware / Software:**
* **Firmware:** Arduino C++
* **Mobile App:** Android Studio (Kotlin/Java)
* **Cloud / Backend:** Firebase (Realtime Database / Firestore)

## 🏗️ System Architecture
1. **Data Collection:** The ESP32 collects environmental data from the attached sensors.
2. **Cloud Sync:** The microcontroller pushes this data to Firebase via Wi-Fi.
3. **Client Display:** The Android app listens to Firebase database changes and updates the UI in real-time.
4. **Command Execution:** When a user taps the "Water" button on the app, the command is sent to Firebase, which the ESP32 immediately detects and triggers the relay to activate the pump.

## ⚙️ Setup & Installation
### Hardware (ESP32)
1. Open the `firmware/` folder in Arduino IDE.
2. Update the Wi-Fi credentials (`SSID` and `PASSWORD`).
3. Update the Firebase Configuration (URL and Auth Token).
4. Flash the code to your ESP32 board.

### Android Application
1. Open the `android_app/` folder in Android Studio.
2. Add your `google-services.json` file from your Firebase console to the `app/` directory.
3. Build and run the application on an emulator or a physical Android device.
