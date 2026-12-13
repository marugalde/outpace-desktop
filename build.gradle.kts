import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("jvm") version "2.1.0"
    id("org.jetbrains.compose") version "1.7.3"
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.0"
}
group = "io.github.outpacestream"
version = providers.gradleProperty("releaseVersion").orElse("1.3.0").get()
val semanticVersionParts = version.toString().substringBefore('-').split('.').map(String::toInt)
require(semanticVersionParts.size == 3) { "releaseVersion must use MAJOR.MINOR.PATCH" }
// jpackage requires a positive major component for native package metadata.
val nativePackageVersion = if (semanticVersionParts[0] == 0) {
    "${semanticVersionParts[0] + 1}.${semanticVersionParts[1]}.${semanticVersionParts[2]}"
} else {
    version.toString()
}
val isWindows = System.getProperty("os.name").lowercase().contains("windows")
// Keep this value stable forever: WiX uses it to recognize and replace older installations.
val windowsUpgradeUuid = "2F6A2E34-7D3A-4A5F-9B1E-4C8D5E6F7A80"
val nativeTargetFormats = when {
    isWindows ->
        listOf(TargetFormat.Msi)
    System.getProperty("os.name").lowercase().contains("mac") ->
        listOf(TargetFormat.Dmg)
    else ->
        listOf(TargetFormat.Deb, TargetFormat.AppImage)
}

repositories {
    maven("https://maven-central.storage-download.googleapis.com/maven2")
    mavenCentral()
    google()
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.materialIconsExtended)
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
            targetFormats(*nativeTargetFormats.toTypedArray())
            packageName = "Outpace"
            packageVersion = nativePackageVersion
            description = "Outpace Desktop"
            vendor = "Outpace Stream"
            linux {
                iconFile.set(project.file("src/main/resources/icons/outpace.png"))
            }
            macOS {
                iconFile.set(project.file("src/main/resources/icons/outpace.icns"))
            }
            windows {
                iconFile.set(project.file("src/main/resources/icons/outpace.ico"))
                menu = true
                shortcut = true
                menuGroup = "Outpace"
                // Per-user installation avoids the UAC prompt and keeps updates inside the
                // user's own LocalAppData folder.
                perUserInstall = true
                upgradeUuid = windowsUpgradeUuid
            }
        }
    }
}
