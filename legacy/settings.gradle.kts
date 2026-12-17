pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.architectury.dev/")
        maven("https://maven.fabricmc.net")
        maven("https://maven.minecraftforge.net/")
        maven("https://repo.spongepowered.org/maven/")
        maven("https://repo.essential.gg/repository/maven-releases/")
    }
    resolutionStrategy {
        eachPlugin {
            when (requested.id.id) {
                "gg.essential.loom" -> useModule("gg.essential:architectury-loom:${requested.version}")
            }
        }
    }
}

plugins {
    // Pinned to 0.8.0 for Gradle 8.8 (modern/ runs Gradle 9 with 1.0.0).
    id("org.gradle.toolchains.foojay-resolver-convention") version ("0.8.0")
}

rootProject.name = "settingsui-legacy"

// Keep this as the first listOf in the file and on one line (tools/lint.py reads it).
for (mc in listOf("1.8.9", "1.12.2")) {
    include(mc)
    project(":$mc").apply {
        projectDir = file("versions/$mc")
        buildFileName = "../../version.gradle.kts"
    }
}

