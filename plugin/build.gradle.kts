import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm")
    id("dev.arbjerg.lavalink.gradle-plugin") version "1.1.2"
}

base {
    archivesName = "lavalyrics-plugin"
}

lavalinkPlugin {
    name = "lavalyrics-plugin"
    // the group is SonaLyrics' own, but the classes keep the LavaLyrics package
    path = "com.github.topi314.lavalyrics"
    apiVersion = "4.0.5"
    serverVersion = "4.0.8"
    configurePublishing = false
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

tasks.named("jar") {
    dependsOn(":plugin-api:jar")
    dependsOn(":main:jar")
}

// Compile against SonaPlayer for SeekAwareTrackMarkerHandler. At runtime the plugin uses whatever the server has:
// SonaPlayer on SonaLink, Lavaplayer on Lavalink (see LineHandler).
configurations.named("compileClasspath") {
    resolutionStrategy.dependencySubstitution {
        substitute(module("dev.arbjerg:lavaplayer")).using(module("com.github.SonaraHQ.SonaPlayer:lavaplayer:1.0.0"))
        substitute(module("dev.arbjerg:lava-common")).using(module("com.github.SonaraHQ.SonaPlayer:lava-common:1.0.0"))
    }
}

// The Lavalink gradle plugin puts the whole runtime classpath into the jar. Lavalink and SonaLink already ship Kotlin,
// kotlinx.serialization and the Lavalink protocol, and the plugin classloader asks the server first, so our copies were
// never loaded. Our classes don't use kotlinx-datetime (only Lavalink's own protocol classes do, and the server brings
// those), and the annotations aren't needed at runtime.
configurations.named("runtimeClasspath") {
    exclude(group = "org.jetbrains.kotlin")
    exclude(group = "org.jetbrains.kotlinx")
    exclude(group = "org.jetbrains", module = "annotations")
    exclude(group = "dev.arbjerg.lavalink")
}

dependencies {
    implementation(projects.main)
    implementation(projects.protocol)
    implementation(projects.pluginApi)
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
            artifactId = base.archivesName.get()
        }
    }
}
