import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// MQTT credentials are read from local.properties (not committed):
//   mqtt.host=g04c2014.ala.asia-southeast1.emqxsl.com
//   mqtt.port=8883
//   mqtt.username=...
//   mqtt.password=...
//   mqtt.deviceId=GH-000001
val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun localProp(key: String, default: String): String =
    (localProps.getProperty(key) ?: default).replace("\"", "\\\"")

android {
    namespace = "com.smartplant.watering"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.smartplant.watering"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        buildConfigField("String", "MQTT_HOST", "\"${localProp("mqtt.host", "g04c2014.ala.asia-southeast1.emqxsl.com")}\"")
        buildConfigField("int", "MQTT_PORT", localProp("mqtt.port", "8883"))
        buildConfigField("String", "MQTT_USERNAME", "\"${localProp("mqtt.username", "")}\"")
        buildConfigField("String", "MQTT_PASSWORD", "\"${localProp("mqtt.password", "")}\"")
        buildConfigField("String", "DEVICE_ID", "\"${localProp("mqtt.deviceId", "GH-000001")}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.paho.mqtt)
}
