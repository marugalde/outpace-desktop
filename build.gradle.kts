import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.io.File

plugins {
    kotlin("jvm") version "2.1.0"
    id("org.jetbrains.compose") version "1.7.3"
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.0"
}

group = "io.github.outpacestream"
version = providers.gradleProperty("releaseVersion").orElse("1.3.0").get()
val semanticVersionParts = version.toString().substringBefore('-').split('.').map(String::toInt)
require(semanticVersionParts.size == 3) { "releaseVersion must use MAJOR.MINOR.PATCH" }
// Native package version matches the app version exactly so GitHub releases and installers agree.
val nativePackageVersion = version.toString()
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

if (isWindows) {
    /*
     * Compose's stock packageMsi task cannot add WiX customizations. Build the MSI from the
     * app image with our resource directory so packaging/windows/main.wxs can close Outpace and
     * any running engine process before the upgrade replaces files.
     */
    val wixPathFromEnvironment = System.getenv("WIX_PATH")
    tasks.register<Exec>("packageMsiWithUpdateSupport") {
        group = "compose desktop"
        description = "Builds the per-user MSI and stops a running app/engine before an update."
        val appImage = layout.buildDirectory.dir("compose/binaries/main/app/Outpace")
        val destination = layout.buildDirectory.dir("compose/binaries/main/msi")
        val resources = layout.projectDirectory.dir("packaging/windows")
        dependsOn("createDistributable")
        // Ensure the Compose plugin's WiX download/extract task runs first so candle/light are available.
        dependsOn("unzipWix")
        inputs.dir(resources)
        inputs.dir(appImage)
        outputs.dir(destination)
        doFirst {
            val output = destination.get().asFile
            output.deleteRecursively()
            output.mkdirs()
            val wixDir = if (wixPathFromEnvironment.isNullOrBlank()) {
                layout.buildDirectory.dir("wix311")
            } else {
                layout.dir(providers.provider { File(wixPathFromEnvironment) })
            }
            environment("PATH", "${wixDir.get().asFile.absolutePath}${File.pathSeparator}${System.getenv("PATH").orEmpty()}")
            val jpackage = File(System.getProperty("java.home"), "bin/jpackage.exe")
            check(jpackage.isFile) {
                "jpackage.exe was not found in ${System.getProperty("java.home")}. Build with JDK 21."
            }
            check(appImage.get().asFile.isDirectory) {
                "App image not found at ${appImage.get().asFile.absolutePath}. Run createDistributable first."
            }
            commandLine(
                jpackage.absolutePath,
                "--type", "msi",
                "--name", "Outpace",
                "--app-image", appImage.get().asFile.absolutePath,
                "--app-version", nativePackageVersion,
                "--description", "Outpace Desktop",
                "--vendor", "Outpace Stream",
                "--icon", project.file("src/main/resources/icons/outpace.ico").absolutePath,
                "--dest", output.absolutePath,
                "--resource-dir", resources.asFile.absolutePath,
                "--win-per-user-install",
                "--win-shortcut",
                "--win-menu",
                "--win-menu-group", "Outpace",
                "--win-shortcut-prompt",
                "--win-upgrade-uuid", windowsUpgradeUuid,
                "--verbose",
            )
        }
    }
}
