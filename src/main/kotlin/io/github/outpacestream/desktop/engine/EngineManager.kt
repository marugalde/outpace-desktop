package io.github.outpacestream.desktop.engine

import io.github.outpacestream.desktop.api.EngineApi
import io.github.outpacestream.desktop.storage.AppStorage
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

class EngineManager(private val storage: AppStorage) {
    private var process: Process? = null
    private var startedVersion: String? = null
    private var startedAtMillis: Long = 0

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

    @Synchronized
    fun start(settings: EngineSettings): Boolean {
        val executable = binary ?: return false
        if (isRunning()) {
            // Always drive the engine with the settings the app currently shows.
            // An engine left over from a previous app run may be bound to another port.
            if (localEngineResponds(settings.port)) return true
            val tracked = process
            val stillStarting = tracked != null && tracked.isAlive &&
                System.currentTimeMillis() - startedAtMillis < 30_000
            if (stillStarting) return true
            stop()
        } else if (localEngineResponds(settings.port)) {
            return true
        }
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
        startedVersion = selectedVersion
        startedAtMillis = System.currentTimeMillis()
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

    /**
     * Stops both the process owned by this manager and any engine process previously started from
     * [enginesDir]. The latter covers orphaned engines left behind by an older app instance, which
     * is why a plain start/stop pair used to leave a second engine responding on the API port.
     */
    @Synchronized
    fun stop() {
        val tracked = process
        process = null
        startedVersion = null
        startedAtMillis = 0
        val handles = buildList {
            tracked?.let { runCatching { it.toHandle() }.getOrNull() }?.let(::add)
            addAll(engineProcessHandles())
        }.distinct()
        terminate(handles)
    }

    @Synchronized
    fun isRunning(): Boolean {
        val tracked = process
        if (tracked != null && tracked.isAlive) return true
        if (tracked != null) {
            process = null
            startedVersion = null
            startedAtMillis = 0
        }
        return engineProcessHandles().isNotEmpty()
    }

    @Synchronized
    fun runningVersion(): String? {
        startedVersion?.let { version ->
            val tracked = process
            if (tracked != null && tracked.isAlive) return version
        }
        return engineProcessHandles().firstNotNullOfOrNull(::versionOf)
    }

    fun selectVersion(version: String) {
        require(version in installedVersions) { "Engine version $version is not installed" }
        storage.selectEngineVersion(version)
    }

    /**
     * Removes an installed engine. A running engine is stopped first so the binary can be deleted
     * on Windows, where a locked executable cannot be removed.
     */
    @Synchronized
    fun uninstallVersion(version: String): Boolean {
        require(version in installedVersions) { "Engine version $version is not installed" }
        val affected = buildList {
            val tracked = process
            if (startedVersion == version && tracked != null && tracked.isAlive) {
                runCatching { tracked.toHandle() }.getOrNull()?.let(::add)
            }
            addAll(engineProcessHandles().filter { versionOf(it) == version })
        }.distinct()
        if (affected.isNotEmpty()) {
            terminate(affected)
            if (startedVersion == version) {
                process = null
                startedVersion = null
                startedAtMillis = 0
            }
        }
        val directory = enginesDir.resolve(version)
        var attempts = 0
        while (Files.exists(directory) && attempts < 20) {
            directory.toFile().deleteRecursively()
            if (Files.exists(directory)) Thread.sleep(100)
            attempts++
        }
        if (Files.exists(directory)) {
            throw IOException("Could not remove engine version $version")
        }
        if (storage.selectedEngineVersion() == version) {
            storage.clearSelectedEngineVersion()
        }
        return true
    }

    fun logLines(limit: Int = 200): List<String> =
        storage.root.resolve("engine.log").let { log ->
            if (!Files.exists(log)) emptyList()
            else Files.readAllLines(log).takeLast(limit)
        }

    private fun localEngineResponds(port: Int): Boolean =
        runCatching { EngineApi("http://127.0.0.1:$port").health() }.getOrDefault(false)

    private fun engineProcessHandles(): List<ProcessHandle> =
        ProcessHandle.allProcesses()
            .filter { handle -> versionOf(handle) != null }
            .toList()

    private fun versionOf(handle: ProcessHandle): String? {
        val command = runCatching { handle.info().command().orElse(null) }.getOrNull()
            ?: return null
        val executable = runCatching { Path.of(command).toAbsolutePath().normalize() }.getOrNull()
            ?: return null
        val root = enginesDir.toAbsolutePath().normalize()
        if (!executable.startsWith(root)) return null
        return runCatching { root.relativize(executable).getName(0).toString() }.getOrNull()
    }

    private fun awaitExit(handles: List<ProcessHandle>, timeoutMillis: Long) {
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis)
        while (System.nanoTime() < deadline && handles.any { it.isAlive }) {
            Thread.sleep(25)
        }
    }

    private fun terminate(handles: List<ProcessHandle>) {
        handles.forEach { handle -> runCatching { handle.destroy() } }
        awaitExit(handles, 2_000)
        handles.filter { it.isAlive }.forEach { handle -> runCatching { handle.destroyForcibly() } }
        awaitExit(handles, 2_000)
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
