plugins {
    id("com.android.application")
}

// Shown in the app, so that a report can be matched to a build. "unknown" in a source archive.
fun git(vararg args: String): String? = providers.exec {
    commandLine("git", *args)
    isIgnoreExitValue = true
}.standardOutput.asText.orNull?.trim()

val gitHash: String = git("rev-parse", "--short", "HEAD").orEmpty().ifEmpty { "unknown" } +
        if (git("status", "--porcelain").isNullOrEmpty()) "" else "-dirty"

android {
    namespace = "io.github.local.aawazephonemap"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.local.aawazephonemap"
        minSdk = 31
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        buildConfigField("String", "GIT_HASH", "\"$gitHash\"")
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
