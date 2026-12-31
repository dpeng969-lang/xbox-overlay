plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "org.qianqiu.xboxoverlay"
    compileSdk = 35

    defaultConfig {
        applicationId = "org.qianqiu.xboxoverlay"
        minSdk = 26
        targetSdk = 32
        versionCode = 2
        versionName = "1.2"
    }

    buildFeatures {
        aidl = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    implementation("com.github.QWEA0:liquidglass:v2.0.11")
}
