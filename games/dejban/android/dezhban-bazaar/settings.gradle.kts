// Bazaar In-App Billing plugin for Dezhban (دژبان).
// Builds DezhbanBazaar-release.aar, which is referenced from the Godot
// project addon at games/dejban/godot/addons/dezhban_bazaar.
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        // Poolakey (Cafe Bazaar's official IAB SDK) is published via jitpack.
        maven("https://jitpack.io")
    }
}

rootProject.name = "dezhban-bazaar"
include(":plugin")
