package io.github.outpacestream.desktop.core

enum class EngineStatus {
    NOT_CONFIGURED,
    STOPPED,
    STARTING,
    RUNNING,
    CRASHED,
}

data class StreamInfo(
    val network: String,
    val id: String,
    val title: String?,
    val clients: Int,
    val bitrate: Long?,
)

data class SearchItem(
    val infohash: String,
    val name: String,
    val categories: List<String>,
)

data class EngineSummary(
    val version: String?,
    val uptimeSeconds: Long?,
)
