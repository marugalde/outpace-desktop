package io.github.outpacestream.desktop.engine

import io.github.outpacestream.desktop.storage.AppStorage
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
