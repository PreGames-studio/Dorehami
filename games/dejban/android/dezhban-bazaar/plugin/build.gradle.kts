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
    // Godot 4.3 Android library, consumed at runtime by the exported APK.
    // There is no stable remote maven coordinate for it, so CI copies
    // godot-lib.template_release.aar (from the Godot export templates) into
    // godot-lib/ before building; see .github/workflows/dejban-godot-verify.yml.
    val godotAar = rootProject.file("godot-lib/godot-lib.aar")
    if (!godotAar.isFile) {
        throw GradleException(
            "Missing ${'$'}godotAar — copy godot-lib.template_release.aar from the " +
            "Godot 4.3 export templates into godot-lib/ (CI does this automatically)."
        )
    }
    compileOnly(files(godotAar))
    // Cafe Bazaar's official In-App Billing SDK (Poolakey), vendored under
    // vendor/poolakey (see NOTICE.md). Its release AAR is also shipped as
    // part of the DezhbanBazaar plugin (see addons/dezhban_bazaar).
    implementation(project(":poolakey"))
}
