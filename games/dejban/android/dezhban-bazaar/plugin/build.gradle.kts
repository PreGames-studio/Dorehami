import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.gf2227.dezhban.bazaar"
    compileSdk = 34

    defaultConfig {
        minSdk = 21
        targetSdk = 34

        manifestPlaceholders["godotPluginName"] = "DezhbanBazaar"
        buildConfigField("String", "GODOT_PLUGIN_NAME", "\"DezhbanBazaar\"")
        setProperty("archivesBaseName", "DezhbanBazaar")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    // Godot 4.3 Android library (provided by the exported APK at runtime).
    implementation("org.godotengine:godot:4.3.stable")
    // Cafe Bazaar's official In-App Billing SDK. The matching maven repo and
    // dependency are also advertised to the Godot export via
    // addons/dezhban_bazaar/export_plugin.gd (_get_android_dependencies*).
    implementation("com.github.cafebazaar.Poolakey:poolakey:f48fff5")
}
