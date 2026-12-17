// Compiles the adapter for one Minecraft version. Nothing is packed: each mod builds its copy into its own jar.
plugins {
    java
    id("gg.essential.loom")
    id("dev.architectury.architectury-pack200")
}

val mcVersion: String by project
val mappingsVersion: String by project
val forgeVersion: String by project

java { toolchain.languageVersion.set(JavaLanguageVersion.of(8)) }

sourceSets.main {
    java.srcDir(rootProject.file("src/main/java"))
    java.srcDir(rootProject.file("../core/src/main/java"))
    java.srcDir(rootProject.file("../core/src/harness/java"))
}

loom.forge { pack200Provider.set(dev.architectury.pack200.java.Pack200Adapter()) }

dependencies {
    minecraft("com.mojang:minecraft:$mcVersion")
    mappings(mappingsVersion)
    forge(forgeVersion)
}

tasks.withType(JavaCompile::class) { options.encoding = "UTF-8" }
