plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.lyricsoverlay"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.lyricsoverlay"
        minSdk = 26
        targetSdk = 34
        versionCode = 46
        versionName = "5.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("com.github.QWEA0:liquidglass:v2.0.11")
}
