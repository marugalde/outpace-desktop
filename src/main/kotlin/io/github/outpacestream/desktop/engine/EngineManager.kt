package io.github.outpacestream.desktop.engine

import io.github.outpacestream.desktop.storage.AppStorage
import java.nio.file.Files
import java.nio.file.Path

class EngineManager(private val storage: AppStorage) {
    private var process: Process? = null

    val enginesDir: Path = storage.root.resolve("engines")
    val installedVersions: List<String>
        get() {
            if (!Files.exists(enginesDir)) return emptyList()
            return Files.list(enginesDir).use { versions ->
                versions
                    .filter { Files.isDirectory(it) && !it.fileName.toString().startsWith(".") }
                    .filter { version ->
                        Files.isRegularFile(version.resolve("outpace")) ||
                            Files.isRegularFile(version.resolve("outpace.exe"))
                    }
                    .map { it.fileName.toString() }
                    .toList()
                    .sortedWith { left, right -> compareVersions(right, left) }
            }
        }

    val selectedVersion: String?
        get() = storage.selectedEngineVersion()?.takeIf(installedVersions::contains)
            ?: installedVersions.firstOrNull()

    val binary: Path?
        get() = selectedVersion?.let { version ->
            listOf("outpace", "outpace.exe")
                .map(enginesDir.resolve(version)::resolve)
                .firstOrNull(Files::isRegularFile)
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
        val environment = engineEnvironment(settings)
        val builder = ProcessBuilder(executable.toString(), "serve")
            .directory(enginesDir.toFile())
            .redirectErrorStream(true)
            .redirectOutput(storage.root.resolve("engine.log").toFile())
        builder.environment().putAll(environment)
        process = builder.start()
        return true
    }

    internal fun engineEnvironment(settings: EngineSettings): Map<String, String> {
        val dataDir = storage.root.resolve("data")
        val cacheDir = storage.root.resolve("cache")
        return linkedMapOf(
            "OUTPACE_BIND" to "${if (settings.lan) "0.0.0.0" else "127.0.0.1"}:${settings.port}",
            "OUTPACE_DATA_DIR" to dataDir.toString(),
            "OUTPACE_CACHE_DIR" to cacheDir.toString(),
            "OUTPACE_ENABLE_SEEDING" to settings.seeding.toString(),
            "OUTPACE_ENABLE_INBOUND" to settings.inbound.toString(),
            "OUTPACE_ENABLE_PORT_MAPPING" to settings.portMapping.toString(),
            "OUTPACE_ENABLE_CAST" to settings.cast.toString(),
            "OUTPACE_ACE_COMPAT" to settings.aceCompat.toString(),
            "OUTPACE_COMPAT_ACESTREAM_SERVICES" to settings.search.toString(),
        )
    }

    fun stop() {
        process?.let { current ->
            if (current.isAlive) {
                current.destroy()
                runCatching { current.waitFor(3, java.util.concurrent.TimeUnit.SECONDS) }
            }
            if (current.isAlive) {
                current.toHandle().destroyForcibly()
                runCatching { current.waitFor(2, java.util.concurrent.TimeUnit.SECONDS) }
            }
        }
        process = null
    }

    fun isRunning(): Boolean = process?.isAlive == true

    fun selectVersion(version: String) {
        require(version in installedVersions) { "Engine version $version is not installed" }
        storage.selectEngineVersion(version)
    }

    fun logLines(limit: Int = 200): List<String> =
        storage.root.resolve("engine.log").let { log ->
            if (!Files.exists(log)) emptyList()
            else Files.readAllLines(log).takeLast(limit)
        }
}

data class EngineSettings(
    val lan: Boolean = false,
    val port: Int = 6878,
    val seeding: Boolean = true,
    val inbound: Boolean = true,
    val portMapping: Boolean = false,
    val cast: Boolean = false,
    val aceCompat: Boolean = true,
    val search: Boolean = false,
) {
    companion object {
        const val DEFAULT_PORT = 6878
    }
}

private fun compareVersions(left: String, right: String): Int {
    fun parts(version: String) = version.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
    val a = parts(left)
    val b = parts(right)
    for (index in 0 until maxOf(a.size, b.size)) {
        val comparison = a.getOrElse(index) { 0 }.compareTo(b.getOrElse(index) { 0 })
        if (comparison != 0) return comparison
    }
    val aPre = left.substringAfter('-', "")
    val bPre = right.substringAfter('-', "")
    return when {
        aPre.isEmpty() && bPre.isEmpty() -> 0
        aPre.isEmpty() -> 1
        bPre.isEmpty() -> -1
        else -> aPre.compareTo(bPre)
    }
}
