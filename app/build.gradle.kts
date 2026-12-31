plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }
    namespace = "com.example.lyricsoverlay"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.lyricsoverlay"
        minSdk = 26
        targetSdk = 34
        versionCode = 67
        versionName = "5.8.5"
    }

    // Release signing is enabled only when valid credentials are supplied as
    // environment variables by CI. No credentials are stored in the project.
    signingConfigs {
        val ksPath = System.getenv("KEYSTORE_FILE")
        val ksPass = System.getenv("KEYSTORE_PASSWORD")
        val keyAliasEnv = System.getenv("KEY_ALIAS")
        val keyPass = System.getenv("KEY_PASSWORD")
        if (!ksPath.isNullOrBlank() && !ksPass.isNullOrBlank() &&
            !keyAliasEnv.isNullOrBlank() && !keyPass.isNullOrBlank() && file(ksPath).exists()
        ) {
            create("release") {
                storeFile = file(ksPath)
                storePassword = ksPass
                keyAlias = keyAliasEnv
                keyPassword = keyPass
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            val releaseSigning = signingConfigs.findByName("release")
            if (releaseSigning != null) signingConfig = releaseSigning
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("com.github.QWEA0:liquidglass:v2.0.11")
    implementation("dev.chrisbanes.haze:haze:2.3.0")
    implementation("dev.chrisbanes.haze:haze-materials:1.7.3")
    // Jetpack Compose (needed by Haze) — kept scoped to the new LiquidGlass UI.
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    // Glass and background rendering are implemented in-project (AGSL RuntimeShader
    // on capable GPUs, layered fallback on Android 12 and weaker GPUs). The previous
    // LiquidGlass library dependency was removed because its lens refraction path
    // requires API 33+ and failed on devices such as the Galaxy F22.
}
