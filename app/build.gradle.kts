import java.util.Properties

plugins {
    id("com.android.application")
}

// Shown in the app, so that a report can be matched to a build. "unknown" in a source archive
// or without Git.
fun git(vararg args: String): String? = runCatching {
    providers.exec {
        commandLine("git", *args)
        isIgnoreExitValue = true
    }.standardOutput.asText.orNull?.trim()
}.getOrNull()

val gitHash: String = git("rev-parse", "--short", "HEAD").orEmpty().ifEmpty { "unknown" } +
        if (git("status", "--porcelain").isNullOrEmpty()) "" else "-dirty"

fun readProperties(file: File): Properties = Properties().apply {
    file.inputStream().use { load(it) }
}

fun Properties.require(key: String, source: File): String = getProperty(key)
    ?: throw GradleException("$source: missing \"$key\". See keystore.properties.example.")

// The key and its passwords stay outside the project. Without this setting, the release is unsigned.
val signingFile: File? = rootProject.file("local.properties").takeIf { it.exists() }
    ?.let { readProperties(it).getProperty("release.signing") }?.let { file(it) }

android {
    namespace = "dev.nightmean.aawazephonemap"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.nightmean.aawazephonemap"
        minSdk = 31
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        buildConfigField("String", "GIT_HASH", "\"$gitHash\"")
    }

    buildFeatures {
        buildConfig = true
    }

    signingConfigs {
        if (signingFile != null) {
            create("release") {
                val signing = readProperties(signingFile)
                storeFile = signingFile.resolveSibling(signing.require("storeFile", signingFile))
                storePassword = signing.require("storePassword", signingFile)
                keyAlias = signing.require("keyAlias", signingFile)
                keyPassword = signing.require("keyPassword", signingFile)
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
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
