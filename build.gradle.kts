import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("jvm") version "2.1.0"
    id("org.jetbrains.compose") version "1.7.3"
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.0"
}

group = "io.github.outpacestream"
version = providers.gradleProperty("releaseVersion").orElse("1.0.0").get()

repositories {
    mavenCentral()
    google()
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
    implementation("org.json:json:20240303")
    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(21)
}

tasks.processResources {
    inputs.property("appVersion", project.version)
    filesMatching("app.properties") {
        expand("appVersion" to project.version)
    }
}

compose.desktop {
    application {
        mainClass = "io.github.outpacestream.desktop.MainKt"

        nativeDistributions {
            targetFormats(
                TargetFormat.Dmg,
                TargetFormat.Msi,
                TargetFormat.Deb,
                TargetFormat.AppImage,
            )
            packageName = "Outpace"
            packageVersion = project.version.toString()
            description = "Outpace Desktop"
            vendor = "Outpace Stream"
        }
    }
}
