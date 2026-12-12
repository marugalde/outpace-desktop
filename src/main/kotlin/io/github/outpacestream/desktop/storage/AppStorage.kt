package io.github.outpacestream.desktop.storage

import org.json.JSONArray
import org.json.JSONObject
import java.nio.file.Files
import java.nio.file.Path

class AppStorage {
    val root: Path = when {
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
        Files.writeString(prefsFile, update.toString(2))
    }

    fun engineBaseUrl(): String =
        load().optString("engineBaseUrl", "http://127.0.0.1:6878").ifBlank { "http://127.0.0.1:6878" }

    fun setEngineBaseUrl(url: String) {
        val prefs = load()
        prefs.put("engineBaseUrl", url)
        save(prefs)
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
}
