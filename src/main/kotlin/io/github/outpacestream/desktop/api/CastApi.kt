package io.github.outpacestream.desktop.api

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class CastTarget(
    val id: String,
    val name: String,
)

data class CastStatus(
    val casting: Boolean,
)

class CastApi(private val baseUrl: String) {
    fun targets(refresh: Boolean = false): List<CastTarget> {
        val suffix = if (refresh) "?refresh=1" else ""
        val root = JSONObject(request("GET", "/cast/targets$suffix"))
        val array = root.optJSONArray("targets") ?: return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            val entry = array.getJSONObject(index)
            val id = entry.optString("id").ifBlank { null } ?: return@mapNotNull null
            val name = entry.optString("name").ifBlank { id }
            CastTarget(id, name)
        }
    }

    fun play(target: String, network: String, id: String) {
        val body = JSONObject()
            .put("network", network)
            .put("id", id)
            .toString()
        request("POST", "/cast/targets/${encode(target)}/play", body)
    }

    fun stop(target: String) {
        request("POST", "/cast/targets/${encode(target)}/stop")
    }

    fun status(target: String): CastStatus {
        val root = JSONObject(request("GET", "/cast/targets/${encode(target)}/status"))
        return CastStatus(root.optBoolean("casting", false))
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20")

    private fun request(method: String, path: String, body: String? = null): String {
        val uri = URI("$baseUrl$path")
        val connection = uri.toURL().openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        if (body != null) {
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.outputStream.use { it.write(body.toByteArray(StandardCharsets.UTF_8)) }
        }
        val code = connection.responseCode
        val input = if (code in 200..299) connection.inputStream else connection.errorStream
        val text = input?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code !in 200..299) throw EngineApi.ApiException(code, text)
        return text
    }
}
