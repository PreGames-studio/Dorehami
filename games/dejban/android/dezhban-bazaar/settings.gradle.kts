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
    }
}

rootProject.name = "dezhban-bazaar"
include(":plugin", ":poolakey")
project(":poolakey").projectDir = file("vendor/poolakey")
