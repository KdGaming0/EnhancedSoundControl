pluginManagement {
    repositories {
        mavenLocal()
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/")
        maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
        maven("https://maven.kikugie.dev/snapshots") { name = "KikuGie Snapshots" }
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10.1"
    id("dev.kikugie.loom-back-compat") version "0.4.3"
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
    create(rootProject) {
        // See https://stonecutter.kikugie.dev/wiki/start/#choosing-minecraft-versions
        // One project per Minecraft version and loader, e.g. `26.3-fabric`; each loader has its own buildscript.
        fun mc(name: String, version: String = name) = listOf("fabric", "neoforge").forEach { loader ->
            version("$name-$loader", version).buildscript("build.$loader.gradle.kts")
        }
        mc("26.1", "26.1.2")
        mc("26.2")
        mc("26.3")
        mc("26.4", "26.4.1")
        vcsVersion = "26.3-fabric"
    }
}

rootProject.name = "EnhancedSoundControl"
