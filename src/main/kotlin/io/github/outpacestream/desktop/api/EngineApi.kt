package io.github.outpacestream.desktop.api

import io.github.outpacestream.desktop.core.EngineSummary
import io.github.outpacestream.desktop.core.StreamInfo
import io.github.outpacestream.desktop.core.SearchItem
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import org.json.JSONObject

class EngineApi(private val baseUrl: String = "http://127.0.0.1:6878") {
    fun health(): Boolean {
        val text = getText("/healthz")
        return text.trim() == "ok"
    }

    fun summary(): EngineSummary? {
        val root = JSONObject(getText("/engine"))
        return EngineSummary(
            version = root.optString("version").ifBlank { null },
            uptimeSeconds = root.optJSONObject("traffic")?.optLong("uptime"),
        )
    }

    fun streams(): List<StreamInfo> {
        val root = JSONObject(getText("/streams"))
        val array = root.optJSONArray("streams") ?: return emptyList()
        return (0 until array.length()).map { index ->
            val entry = array.getJSONObject(index)
            val metadata = entry.optJSONObject("metadata")
            StreamInfo(
                network = entry.optString("network", "ace").ifBlank { "ace" },
                id = entry.optString("id"),
                title = metadata?.optString("title")?.takeIf { it.isNotBlank() },
                clients = entry.optInt("clients", 0),
                bitrate = metadata?.takeIf { it.has("bitrate") && !it.isNull("bitrate") }?.optLong("bitrate"),
            )
        }
    }

    fun search(query: String, page: Int = 1, pageSize: Int = 25): List<SearchItem>? {
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8).replace("+", "%20")
        val root = try {
            JSONObject(getText("/search?query=$encoded&page=$page&page_size=$pageSize"))
        } catch (e: ApiException) {
            if (e.statusCode == 404) return null
            throw e
        }
        val result = root.optJSONObject("result") ?: return emptyList()
        val groups = result.optJSONArray("results") ?: return emptyList()
        val out = mutableListOf<SearchItem>()
        for (i in 0 until groups.length()) {
            val items = groups.getJSONObject(i).optJSONArray("items") ?: continue
            for (j in 0 until items.length()) {
                val item = items.getJSONObject(j)
                val hash = item.optString("infohash").lowercase()
                if (isContentId(hash)) {
                    out += SearchItem(
                        infohash = hash,
                        name = item.optString("name").ifBlank { "Untitled" },
                        categories = buildList {
                            val categories = item.optJSONArray("categories")
                            if (categories != null) {
                                for (k in 0 until categories.length()) add(categories.optString(k))
                            }
                        },
                    )
                }
            }
        }
        return out
    }

    fun liveUrl(network: String, id: String): String =
        "$baseUrl/streams/${encodeSegment(network)}/${encodeSegment(id)}"

    fun hlsUrl(network: String, id: String): String =
        "${liveUrl(network, id)}.m3u8"

    private fun getText(path: String): String {
        val uri = URI("$baseUrl$path")
        require(uri.host == "127.0.0.1" || uri.host == "localhost" || uri.scheme == "https" || uri.scheme == "http")
        val connection = uri.toURL().openConnection() as HttpURLConnection
        connection.connectTimeout = 2_000
        connection.readTimeout = 5_000
        connection.requestMethod = "GET"
        val code = connection.responseCode
        val input = if (code in 200..299) connection.inputStream else connection.errorStream
        val body = input?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code !in 200..299) throw ApiException(code, body)
        return body
    }

    private fun encodeSegment(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20")

    companion object {
        fun isContentId(value: String): Boolean =
            value.length == 40 && value.all { it in '0'..'9' || it in 'a'..'f' }
    }

    class ApiException(val statusCode: Int, message: String) : RuntimeException(message)
}
