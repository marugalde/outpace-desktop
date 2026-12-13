package io.github.outpacestream.desktop.storage

import org.json.JSONArray
import org.json.JSONObject
import io.github.outpacestream.desktop.core.RecentStream
import io.github.outpacestream.desktop.core.RemoteEngine
import io.github.outpacestream.desktop.core.ThemePreference
import io.github.outpacestream.desktop.engine.EngineSettings
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.StandardCopyOption

class AppStorage(rootOverride: Path? = null) {
    val root: Path = rootOverride ?: when {
        System.getenv("APPDATA")?.isNotBlank() == true ->
            Path.of(System.getenv("APPDATA"), "Outpace")
        System.getProperty("os.name").lowercase().contains("mac") ->
            Path.of(System.getProperty("user.home"), "Library", "Application Support", "Outpace")
        System.getenv("XDG_CONFIG_HOME")?.isNotBlank() == true ->
            Path.of(System.getenv("XDG_CONFIG_HOME"), "outpace")
        else ->
            Path.of(System.getProperty("user.home"), ".config", "outpace")
    }

    private val prefsFile = root.resolve("preferences.json")

    init {
        Files.createDirectories(root)
    }

    fun load(): JSONObject = try {
        if (Files.exists(prefsFile)) JSONObject(Files.readString(prefsFile)) else JSONObject()
    } catch (_: Exception) {
        JSONObject()
    }

    fun save(update: JSONObject) {
        val tempFile = Files.createTempFile(root, "preferences-", ".tmp")
        try {
            Files.writeString(tempFile, update.toString(2))
            try {
                Files.move(tempFile, prefsFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(tempFile, prefsFile, StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(tempFile)
        }
    }

    fun engineBaseUrl(): String =
        load().optString("engineBaseUrl", "http://127.0.0.1:6878").ifBlank { "http://127.0.0.1:6878" }

    fun setEngineBaseUrl(url: String) {
        val prefs = load()
        prefs.put("engineBaseUrl", url)
        save(prefs)
    }

    fun remoteEngines(): List<RemoteEngine> = try {
        val entries = load().optJSONArray("remoteEngines") ?: JSONArray()
        (0 until entries.length()).mapNotNull { index ->
            val item = entries.optJSONObject(index) ?: return@mapNotNull null
            val name = item.optString("name").trim().takeIf(String::isNotEmpty) ?: return@mapNotNull null
            val url = item.optString("url").trim().trimEnd('/').takeIf(String::isNotEmpty)
                ?: return@mapNotNull null
            RemoteEngine(name, url)
        }.take(16)
    } catch (_: Exception) {
        emptyList()
    }

    fun saveRemoteEngines(engines: List<RemoteEngine>) {
        require(engines.size <= 16) { "At most 16 remote engines can be saved" }
        val entries = JSONArray()
        engines.forEach { engine ->
            entries.put(JSONObject().put("name", engine.name).put("url", engine.url))
        }
        load().put("remoteEngines", entries).also(::save)
    }

    fun preferredPlayer(): String = load().optString("preferredPlayer")

    fun setPreferredPlayer(command: String) {
        load().put("preferredPlayer", command).also(::save)
    }

    fun themePreference(): ThemePreference =
        runCatching { ThemePreference.valueOf(load().optString("theme", "SYSTEM")) }
            .getOrDefault(ThemePreference.SYSTEM)

    fun setThemePreference(theme: ThemePreference) {
        load().put("theme", theme.name).also(::save)
    }

    fun engineSettings(): EngineSettings {
        val prefs = load()
        return EngineSettings(
            lan = prefs.optBoolean("engineLan", false),
            port = prefs.optInt("enginePort", EngineSettings.DEFAULT_PORT),
            seeding = prefs.optBoolean("engineSeeding", true),
            inbound = prefs.optBoolean("engineInbound", true),
            portMapping = prefs.optBoolean("enginePortMapping", false),
            cast = prefs.optBoolean("engineCast", false),
            aceCompat = prefs.optBoolean("engineAceCompat", true),
            search = prefs.optBoolean("engineSearch", false),
        )
    }

    fun setEngineSettings(settings: EngineSettings) {
        val prefs = load()
        prefs.put("engineLan", settings.lan)
            .put("enginePort", settings.port)
            .put("engineSeeding", settings.seeding)
            .put("engineInbound", settings.inbound)
            .put("enginePortMapping", settings.portMapping)
            .put("engineCast", settings.cast)
            .put("engineAceCompat", settings.aceCompat)
            .put("engineSearch", settings.search)
        save(prefs)
    }

    fun selectedEngineVersion(): String? =
        load().optString("selectedEngineVersion").takeIf { it.isNotBlank() }

    fun selectEngineVersion(version: String) {
        load().put("selectedEngineVersion", version).also(::save)
    }

    fun clearSelectedEngineVersion() {
        val prefs = load()
        prefs.remove("selectedEngineVersion")
        save(prefs)
    }

    fun recentStreams(): List<RecentStream> = try {
        val entries = load().optJSONArray("recentStreams") ?: JSONArray()
        (0 until entries.length()).mapNotNull { index ->
            val item = entries.optJSONObject(index) ?: return@mapNotNull null
            val network = item.optString("network").takeIf(String::isNotBlank) ?: return@mapNotNull null
            val id = item.optString("id").takeIf(String::isNotBlank) ?: return@mapNotNull null
            RecentStream(
                network = network,
                id = id,
                title = item.optString("title").takeIf(String::isNotBlank),
                playedAt = item.optLong("playedAt", 0),
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    fun addRecentStream(stream: RecentStream) {
        val updated = (listOf(stream) + recentStreams().filterNot {
            it.network == stream.network && it.id == stream.id
        }).take(12)
        val entries = JSONArray()
        updated.forEach { item ->
            entries.put(
                JSONObject()
                    .put("network", item.network)
                    .put("id", item.id)
                    .put("title", item.title)
                    .put("playedAt", item.playedAt),
            )
        }
        load().put("recentStreams", entries).also(::save)
    }

    fun clearRecentStreams() {
        load().put("recentStreams", JSONArray()).also(::save)
    }

    fun recentQueries(): List<String> = try {
        val array = load().optJSONArray("recentQueries") ?: JSONArray()
        (0 until array.length()).map { array.optString(it) }.filter { it.isNotBlank() }
    } catch (_: Exception) {
        emptyList()
    }

    fun addRecentQuery(query: String) {
        val list = (recentQueries().filterNot { it.equals(query, ignoreCase = true) }.take(9) +
            query).let { it.takeLast(10).reversed() }
        val prefs = load()
        prefs.put("recentQueries", JSONArray(list))
        save(prefs)
    }

    fun clearRecentQueries() {
        load().put("recentQueries", JSONArray()).also(::save)
    }
}
