package io.github.outpacestream.desktop.engine

import io.github.outpacestream.desktop.storage.AppStorage
import java.nio.file.Files
import java.nio.file.Path

class EngineManager(private val storage: AppStorage) {
    private var process: Process? = null

    val enginesDir: Path = storage.root.resolve("engines")
    val binary: Path?
        get() {
            if (!Files.exists(enginesDir)) return null
            val candidates = mutableListOf<Path>()
            Files.list(enginesDir).use { versions ->
                versions.filter { Files.isDirectory(it) }.forEach { version ->
                    for (name in listOf("outpace", "outpace.exe")) {
                        val candidate = version.resolve(name)
                        if (Files.isRegularFile(candidate)) candidates.add(candidate)
                    }
                }
            }
            return candidates.sortedWith(
                compareByDescending<Path> { it.parent.fileName.toString() }
            ).firstOrNull()
        }

    init {
        Files.createDirectories(enginesDir)
    }

    fun start(settings: EngineSettings): Boolean {
        if (process?.isAlive == true) return true
        val executable = binary ?: return false
        val dataDir = storage.root.resolve("data")
        val cacheDir = storage.root.resolve("cache")
        Files.createDirectories(dataDir)
        Files.createDirectories(cacheDir)
        val environment = linkedMapOf(
            "OUTPACE_BIND" to "127.0.0.1:${settings.port}",
            "OUTPACE_DATA_DIR" to dataDir.toString(),
            "OUTPACE_CACHE_DIR" to cacheDir.toString(),
            "OUTPACE_ENABLE_SEEDING" to settings.seeding.toString(),
            "OUTPACE_ENABLE_INBOUND" to settings.inbound.toString(),
            "OUTPACE_ENABLE_PORT_MAPPING" to settings.portMapping.toString(),
            "OUTPACE_ACE_COMPAT" to settings.aceCompat.toString(),
            "OUTPACE_COMPAT_ACESTREAM_SERVICES" to settings.search.toString(),
        )
        val builder = ProcessBuilder(executable.toString(), "serve")
            .directory(enginesDir.toFile())
            .redirectErrorStream(true)
            .redirectOutput(storage.root.resolve("engine.log").toFile())
        builder.environment().putAll(environment)
        process = builder.start()
        return true
    }

    fun stop() {
        process?.let { current ->
            if (current.isAlive) current.destroy()
            if (current.isAlive) {
                current.toHandle().destroyForcibly()
            }
        }
        process = null
    }

    fun isRunning(): Boolean = process?.isAlive == true

    fun logLines(limit: Int = 200): List<String> =
        storage.root.resolve("engine.log").let { log ->
            if (!Files.exists(log)) emptyList()
            else Files.readAllLines(log).takeLast(limit)
        }
}

data class EngineSettings(
    val port: Int = 6878,
    val seeding: Boolean = true,
    val inbound: Boolean = true,
    val portMapping: Boolean = false,
    val aceCompat: Boolean = true,
    val search: Boolean = false,
)
