package io.github.outpacestream.desktop.engine

import io.github.outpacestream.desktop.storage.AppStorage
import java.net.ServerSocket
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EngineManagerTest {
    @Test
    fun castingIsExplicitlyEnabledInEngineEnvironment() {
        val directory = Files.createTempDirectory("outpace-engine-settings")
        try {
            val manager = EngineManager(AppStorage(directory))

            assertEquals(
                "true",
                manager.engineEnvironment(EngineSettings(cast = true))["OUTPACE_ENABLE_CAST"],
            )
            assertEquals(
                "false",
                manager.engineEnvironment(EngineSettings())["OUTPACE_ENABLE_CAST"],
            )
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    @Test
    fun uninstallRemovesVersionAndClearsSelection() {
        val directory = Files.createTempDirectory("outpace-engine-uninstall")
        try {
            val storage = AppStorage(directory)
            val manager = EngineManager(storage)
            listOf("1.0.0", "2.0.0").forEach { version ->
                val versionDir = manager.enginesDir.resolve(version)
                Files.createDirectories(versionDir)
                Files.writeString(versionDir.resolve("outpace"), "engine $version")
            }
            manager.selectVersion("1.0.0")

            manager.uninstallVersion("1.0.0")

            assertFalse("1.0.0" in manager.installedVersions)
            assertNull(storage.selectedEngineVersion())
            assertEquals("2.0.0", manager.selectedVersion)
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    @Test
    fun stopTerminatesTheEngineStartedByThisManager() {
        if (System.getProperty("os.name").lowercase().contains("windows")) return
        val directory = Files.createTempDirectory("outpace-engine-stop")
        try {
            val manager = EngineManager(AppStorage(directory))
            val versionDir = manager.enginesDir.resolve("1.0.0")
            Files.createDirectories(versionDir)
            val executable = versionDir.resolve("outpace")
            Files.writeString(executable, "#!/bin/sh\nexec sleep 60\n")
            assertTrue(executable.toFile().setExecutable(true))

            val port = ServerSocket(0).use { it.localPort }
            assertTrue(manager.start(EngineSettings(port = port)))
            assertTrue(manager.isRunning())
            assertEquals("1.0.0", manager.runningVersion())

            manager.stop()

            assertFalse(manager.isRunning())
        } finally {
            directory.toFile().deleteRecursively()
        }
    }
}
