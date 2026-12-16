plugins {
    id("com.android.application")
}

android {
    namespace = "io.github.local.aawazephonemap"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.local.aawazephonemap"
        minSdk = 31
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    compileOnly("de.robv.android.xposed:api:82")
}
