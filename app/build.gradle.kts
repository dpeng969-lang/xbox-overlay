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
        versionCode = 1
        versionName = "1.0"
    }
}
