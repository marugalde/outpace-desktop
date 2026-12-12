package io.github.outpacestream.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.Card
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.MaterialTheme
import androidx.compose.material.NavigationRail
import androidx.compose.material.NavigationRailItem
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.lightColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import io.github.outpacestream.desktop.api.EngineApi
import io.github.outpacestream.desktop.api.CastApi
import io.github.outpacestream.desktop.api.CastTarget
import io.github.outpacestream.desktop.core.EngineStatus
import io.github.outpacestream.desktop.core.SearchItem
import io.github.outpacestream.desktop.core.StreamInfo
import io.github.outpacestream.desktop.engine.EngineManager
import io.github.outpacestream.desktop.engine.EngineReleaseManager
import io.github.outpacestream.desktop.engine.EngineSettings
import io.github.outpacestream.desktop.playback.PlayerManager
import io.github.outpacestream.desktop.storage.AppStorage
import kotlinx.coroutines.delay
import java.util.Properties

private val Bg = Color(0xFFF4F6F9)
private val Surface = Color(0xFFFFFFFF)
private val SurfaceAlt = Color(0xFFE9EDF2)
private val Stroke = Color(0xFFDCE1E8)
private val Text = Color(0xFF14171C)
private val TextMuted = Color(0xFF5B6472)
private val Accent = Color(0xFF1F6FEB)
private val Ok = Color(0xFF1A7F37)
private val Warn = Color(0xFF9A6700)
private val Error = Color(0xFFCF222E)
private val appVersion = runCatching {
    Properties().apply {
        AppVersionMarker::class.java.getResourceAsStream("/app.properties")?.use { load(it) }
    }.getProperty("app.version", "1.0.0")
}.getOrDefault("1.0.0")

private object AppVersionMarker

private val OutpaceColors = lightColors(
    primary = Accent,
    primaryVariant = Accent,
    secondary = Accent,
    background = Bg,
    surface = Surface,
    onPrimary = Color.White,
    onBackground = Text,
    onSurface = Text,
)

enum class Destination(val label: String) {
    Home("Home"),
    Search("Search"),
    Settings("Settings"),
}

private class AppState(
    val storage: AppStorage,
    val engineManager: EngineManager,
) {
    var destination by mutableStateOf(Destination.Home)
    var engineStatus by mutableStateOf(EngineStatus.NOT_CONFIGURED)
    var engineVersion by mutableStateOf<String?>(null)
    var engineError by mutableStateOf<String?>(null)
    var streams by mutableStateOf<List<StreamInfo>>(emptyList())
    var searchItems by mutableStateOf<List<SearchItem>>(emptyList())
    var searchLoading by mutableStateOf(false)
    var searchOff by mutableStateOf(false)
    var query by mutableStateOf("")
    var recentQueries by mutableStateOf(storage.recentQueries())
    var engineUrl by mutableStateOf(storage.engineBaseUrl())
    var logLines by mutableStateOf(engineManager.logLines())
    var releaseStatus by mutableStateOf("")
    val castTargets = mutableStateListOf<CastTarget>()
    var castStatus by mutableStateOf("")
    val engineSettings = EngineSettings()
}

fun main() = application {
    val storage = remember { AppStorage() }
    val engineManager = remember { EngineManager(storage) }
    val state = remember { AppState(storage, engineManager) }

    Window(
        onCloseRequest = ::exitApplication,
        title = "Outpace",
    ) {
        MaterialTheme(colors = OutpaceColors) {
            LaunchedEffect(state.engineManager) {
                while (true) {
                    state.logLines = state.engineManager.logLines()
                    val api = EngineApi(state.engineUrl)
                    val processRunning = state.engineManager.isRunning()
                    state.engineStatus = when {
                        state.engineManager.binary == null -> EngineStatus.NOT_CONFIGURED
                        processRunning -> try {
                            if (api.health()) EngineStatus.RUNNING else EngineStatus.STARTING
                        } catch (_: Exception) {
                            EngineStatus.STARTING
                        }
                        state.engineStatus == EngineStatus.CRASHED -> EngineStatus.CRASHED
                        else -> EngineStatus.STOPPED
                    }
                    if (state.engineStatus == EngineStatus.RUNNING) {
                        try {
                            state.streams = api.streams()
                            state.engineVersion = api.summary()?.version
                            state.engineError = null
                        } catch (exception: Exception) {
                            state.engineError = exception.message
                        }
                    } else {
                        state.streams = emptyList()
                    }
                    delay(2_000)
                }
            }

            Row(Modifier.fillMaxSize().background(Bg)) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight().width(112.dp),
                    backgroundColor = Surface,
                    elevation = 0.dp,
                ) {
                    Text(
                        "OUTPACE",
                        modifier = Modifier.padding(top = 20.dp, bottom = 16.dp),
                        color = Accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    )
                    Destination.entries.forEach { item ->
                        NavigationRailItem(
                            selected = state.destination == item,
                            onClick = { state.destination = item },
                            label = { Text(item.label) },
                            icon = { Text(item.label.first().toString(), fontWeight = FontWeight.Bold) },
                            alwaysShowLabel = true,
                        )
                    }
                }
                Divider(
                    modifier = Modifier.fillMaxHeight().width(1.dp),
                    color = Stroke,
                )
                Box(Modifier.fillMaxSize()) {
                    when (state.destination) {
                        Destination.Home -> HomeScreen(state)
                        Destination.Search -> SearchScreen(state)
                        Destination.Settings -> SettingsScreen(state)
                    }
                }
            }
        }
    }
}

@Composable
private fun PageTitle(title: String) {
    Text(
        title,
        color = Text,
        fontSize = 28.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 16.dp),
    )
}

@Composable
private fun HomeScreen(state: AppState) {
    var pasteText by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "O",
                modifier = Modifier.background(Accent).width(40.dp).height(40.dp).wrapContentSize(Alignment.Center),
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
            Text("Outpace", modifier = Modifier.padding(start = 12.dp), fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        }

        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            backgroundColor = Surface,
            elevation = 0.dp,
            shape = MaterialTheme.shapes.medium,
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .padding(end = 12.dp)
                        .background(
                            when (state.engineStatus) {
                                EngineStatus.RUNNING -> Ok
                                EngineStatus.CRASHED -> Error
                                EngineStatus.STARTING -> Warn
                                else -> TextMuted
                            },
                            shape = androidx.compose.foundation.shape.CircleShape,
                        )
                        .width(12.dp)
                        .height(12.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        when (state.engineStatus) {
                            EngineStatus.NOT_CONFIGURED -> "Local engine not set up"
                            EngineStatus.STOPPED -> "Engine stopped"
                            EngineStatus.STARTING -> "Engine starting"
                            EngineStatus.RUNNING -> "Engine running"
                            EngineStatus.CRASHED -> "Engine crashed"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                    )
                    Text(
                        state.engineVersion?.let { "Outpace $it" } ?: state.engineUrl,
                        color = TextMuted,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    state.engineError?.let {
                        Text(it, color = Error, modifier = Modifier.padding(top = 4.dp))
                    }
                }
                Button(
                    onClick = {
                        if (state.engineManager.isRunning()) {
                            state.engineManager.stop()
                            state.engineStatus = EngineStatus.STOPPED
                        } else if (state.engineManager.binary != null) {
                            state.engineStatus = if (state.engineManager.start(state.engineSettings)) EngineStatus.STARTING else EngineStatus.CRASHED
                        } else {
                            state.destination = Destination.Settings
                        }
                    },
                    enabled = state.engineStatus != EngineStatus.STARTING,
                ) {
                    Text(
                        when (state.engineStatus) {
                            EngineStatus.NOT_CONFIGURED -> "Configure"
                            EngineStatus.STOPPED -> "Start engine"
                            EngineStatus.CRASHED -> "Restart engine"
                            EngineStatus.RUNNING -> "Stop engine"
                            EngineStatus.STARTING -> "Starting"
                        }
                    )
                }
            }
        }

        SectionTitle("PLAY")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = pasteText,
                onValueChange = { pasteText = it },
                modifier = Modifier.weight(1f),
                label = { Text("Content id or acestream:// link") },
                singleLine = true,
            )
            Button(
                onClick = {
                    val id = extractContentId(pasteText)
                    if (id != null) {
                        val url = EngineApi(state.engineUrl).liveUrl("ace", "cid:$id")
                        val player = PlayerManager.installedPlayers().firstOrNull()
                        if (player != null) PlayerManager.open(player, url)
                        else state.engineError = "No VLC or mpv executable found"
                    } else {
                        state.engineError = "Enter a valid 40-character content id"
                    }
                },
                modifier = Modifier.height(56.dp),
            ) {
                Text("Play")
            }
        }

        SectionTitle("NOW PLAYING")
        if (state.streams.isEmpty()) {
            EmptyCard("No active streams.")
        } else {
            state.streams.forEach { stream ->
                StreamCard(stream) {
                    val url = EngineApi(state.engineUrl).liveUrl(stream.network, stream.id)
                    PlayerManager.installedPlayers().firstOrNull()?.let { PlayerManager.open(it, url) }
                        ?: run { state.engineError = "No VLC or mpv executable found" }
                }
            }
        }
    }
}

@Composable
private fun StreamCard(stream: StreamInfo, onPlay: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        backgroundColor = Surface,
        elevation = 0.dp,
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stream.title ?: stream.id, fontWeight = FontWeight.Medium)
                Text(
                    "${stream.clients} clients" +
                        (stream.bitrate?.let { " - ${it / 1000} kbps" } ?: ""),
                    color = TextMuted,
                    fontSize = 13.sp,
                )
            }
            Button(onClick = onPlay) { Text("Play") }
        }
    }
}

@Composable
private fun SearchScreen(state: AppState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        PageTitle("Search")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = { state.query = it },
                modifier = Modifier.weight(1f),
                label = { Text("Search by channel or stream name") },
                singleLine = true,
            )
            Button(
                onClick = {
                    val query = state.query.trim()
                    if (query.isEmpty()) return@Button
                    state.searchLoading = true
                    state.searchOff = false
                    Thread {
                        try {
                            val items = EngineApi(state.engineUrl).search(query)
                            state.searchItems = items ?: emptyList()
                            state.searchOff = items == null
                            state.storage.addRecentQuery(query)
                            state.recentQueries = state.storage.recentQueries()
                        } catch (exception: Exception) {
                            state.engineError = exception.message
                            state.searchItems = emptyList()
                        } finally {
                            state.searchLoading = false
                        }
                    }.start()
                },
                modifier = Modifier.height(56.dp),
            ) {
                Text("Search")
            }
        }

        if (state.searchLoading) {
            CircularProgressIndicator(modifier = Modifier.padding(16.dp).height(32.dp).width(32.dp))
        }
        if (state.searchOff) {
            EmptyCard("Stream search is off on this engine.")
        }
        if (state.recentQueries.isNotEmpty()) {
            SectionTitle("RECENT QUERIES")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.recentQueries.take(6).forEach { recent ->
                    Button(onClick = { state.query = recent }) { Text(recent) }
                }
            }
        }
        SectionTitle("RESULTS")
        if (state.searchItems.isEmpty() && !state.searchLoading && !state.searchOff) {
            EmptyCard("Search for a stream by name.")
        } else {
            state.searchItems.forEach { item ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    backgroundColor = Surface,
                    elevation = 0.dp,
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, fontWeight = FontWeight.Medium)
                            if (item.categories.isNotEmpty()) {
                                Text(item.categories.joinToString(", "), color = TextMuted, fontSize = 13.sp)
                            }
                        }
                        Button(onClick = {
                            val url = EngineApi(state.engineUrl).liveUrl("ace", "ih:${item.infohash}")
                            PlayerManager.installedPlayers().firstOrNull()?.let { PlayerManager.open(it, url) }
                                ?: run { state.engineError = "No VLC or mpv executable found" }
                        }) { Text("Play") }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(state: AppState) {
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        PageTitle("Settings")
        Text("Engine connection", color = TextMuted, modifier = Modifier.padding(bottom = 8.dp))

        Card(modifier = Modifier.fillMaxWidth(), backgroundColor = Surface, elevation = 0.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("This device", fontWeight = FontWeight.Bold)
                Text(
                    state.engineManager.binary?.toString()
                        ?: "No engine version installed",
                    color = TextMuted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(onClick = {
                        Thread {
                            try {
                                val version = EngineReleaseManager(state.storage).installLatest { message ->
                                    state.releaseStatus = message
                                }
                                state.releaseStatus = "Installed $version"
                            } catch (exception: Exception) {
                                state.releaseStatus = "Install failed: ${exception.message}"
                            }
                        }.start()
                    }) { Text("Install latest engine") }
                    Button(onClick = {
                        state.logLines = state.engineManager.logLines()
                        state.destination = Destination.Settings
                    }) { Text("View logs") }
                }
                if (state.releaseStatus.isNotBlank()) {
                    Text(
                        state.releaseStatus,
                        color = TextMuted,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }

        SectionTitle("ENGINE ADDRESS")
        OutlinedTextField(
            value = state.engineUrl,
            onValueChange = {
                state.engineUrl = it.trimEnd('/')
                state.storage.setEngineBaseUrl(state.engineUrl)
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("HTTP API base URL") },
            singleLine = true,
        )

        SectionTitle("LOCAL ENGINE")
        Text(
            "Engine binaries are stored under ${state.engineManager.enginesDir}",
            color = TextMuted,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
        )

        SectionTitle("LOGS")
        Card(modifier = Modifier.fillMaxWidth(), backgroundColor = Surface, elevation = 0.dp) {
            if (state.logLines.isEmpty()) {
                Text("No engine logs.", color = TextMuted, modifier = Modifier.padding(16.dp))
            } else {
                Column(modifier = Modifier.padding(16.dp).height(220.dp).verticalScroll(rememberScrollState())) {
                    state.logLines.forEach { line ->
                        Text(line, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    }
                }
            }
        }

        SectionTitle("EXTERNAL PLAYERS")
        val players = PlayerManager.installedPlayers()
        if (players.isEmpty()) {
            Text("No VLC or mpv executable detected.", color = TextMuted)
        } else {
            players.forEach { player ->
                Text("${player.name}: ${player.command}", modifier = Modifier.padding(vertical = 2.dp))
            }
        }

        SectionTitle("DLNA CAST")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                Thread {
                    try {
                        val targets = CastApi(state.engineUrl).targets(refresh = true)
                        state.castTargets.clear()
                        state.castTargets.addAll(targets)
                        state.castStatus = if (targets.isEmpty()) "No compatible renderers found." else "${targets.size} renderer(s) found."
                    } catch (exception: Exception) {
                        state.castStatus = "DLNA unavailable: ${exception.message}"
                    }
                }.start()
            }) { Text("Discover renderers") }
        }
        if (state.castStatus.isNotBlank()) {
            Text(state.castStatus, color = TextMuted, modifier = Modifier.padding(top = 8.dp))
        }
        state.castTargets.forEach { target ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), backgroundColor = Surface, elevation = 0.dp) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(target.name, fontWeight = FontWeight.Medium)
                        Text(target.id, color = TextMuted, fontSize = 12.sp)
                    }
                    Button(onClick = {
                        val stream = state.streams.firstOrNull()
                        if (stream == null) {
                            state.castStatus = "Start or join a stream before casting."
                        } else {
                            Thread {
                                try {
                                    CastApi(state.engineUrl).play(target.id, stream.network, stream.id)
                                    state.castStatus = "Casting ${stream.title ?: stream.id} to ${target.name}"
                                } catch (exception: Exception) {
                                    state.castStatus = "Cast failed: ${exception.message}"
                                }
                            }.start()
                        }
                    }) { Text("Cast") }
                    Button(onClick = {
                        Thread {
                            try {
                                CastApi(state.engineUrl).stop(target.id)
                                state.castStatus = "Stopped cast to ${target.name}"
                            } catch (exception: Exception) {
                                state.castStatus = "Stop failed: ${exception.message}"
                            }
                        }.start()
                    }) { Text("Stop") }
                }
            }
        }

        SectionTitle("ABOUT")
        Text("Outpace Desktop $appVersion", fontWeight = FontWeight.Medium)
        Text(
            "Android app and Engine: outpace-stream",
            color = TextMuted,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        title,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
        color = TextMuted,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
    )
}

@Composable
private fun EmptyCard(text: String) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), backgroundColor = Surface, elevation = 0.dp) {
        Text(text, modifier = Modifier.padding(16.dp), color = TextMuted)
    }
}

private fun extractContentId(input: String): String? {
    val value = input.trim()
    val regex = Regex("""[0-9a-fA-F]{40}""")
    val match = regex.find(value)
    if (match != null) return match.value.lowercase()
    val contentId = Regex("""acestream:\?content_id=([0-9a-fA-F]{40})""").find(value)?.groupValues?.get(1)
    if (contentId != null) return contentId.lowercase()
    val scheme = Regex("""acestream://([0-9a-fA-F]{40})""").find(value)?.groupValues?.get(1)
    return scheme?.lowercase()
}
