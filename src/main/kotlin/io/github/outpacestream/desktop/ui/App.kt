package io.github.outpacestream.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.Card
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.material.NavigationRail
import androidx.compose.material.NavigationRailItem
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.RadioButton
import androidx.compose.material.Switch
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.darkColors
import androidx.compose.material.lightColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import io.github.outpacestream.desktop.api.EngineApi
import io.github.outpacestream.desktop.api.CastApi
import io.github.outpacestream.desktop.api.CastTarget
import io.github.outpacestream.desktop.api.EngineApi.ApiException
import io.github.outpacestream.desktop.core.EngineStatus
import io.github.outpacestream.desktop.core.SearchItem
import io.github.outpacestream.desktop.core.StreamInfo
import io.github.outpacestream.desktop.core.RecentStream
import io.github.outpacestream.desktop.core.RemoteEngine
import io.github.outpacestream.desktop.core.ThemePreference
import io.github.outpacestream.desktop.engine.EngineManager
import io.github.outpacestream.desktop.engine.EngineReleaseManager
import io.github.outpacestream.desktop.engine.EngineSettings
import io.github.outpacestream.desktop.playback.PlayerManager
import io.github.outpacestream.desktop.startup.StartupManager
import io.github.outpacestream.desktop.storage.AppStorage
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URI
import java.util.Properties
import kotlin.system.exitProcess

private val Accent = Color(0xFF1F6FEB)
private val Ok = Color(0xFF1A7F37)
private val Warn = Color(0xFF9A6700)
private val Error = Color(0xFFCF222E)
private val Bg: Color @Composable get() = MaterialTheme.colors.background
private val Surface: Color @Composable get() = MaterialTheme.colors.surface
private val Stroke: Color @Composable get() = MaterialTheme.colors.onSurface.copy(alpha = 0.12f)
private val Text: Color @Composable get() = MaterialTheme.colors.onSurface
private val TextMuted: Color @Composable get() = MaterialTheme.colors.onSurface.copy(alpha = 0.66f)
private val appVersion = runCatching {
    Properties().apply {
        AppVersionMarker::class.java.getResourceAsStream("/app.properties")?.use { load(it) }
    }.getProperty("app.version", "1.0.0")
}.getOrDefault("1.0.0")

private object AppVersionMarker

private val BrandPainter: Painter by lazy {
    val input = AppVersionMarker::class.java.getResourceAsStream("/icons/outpace.png")
        ?: error("Missing application brand icon resource.")
    input.use { BitmapPainter(loadImageBitmap(it)) }
}

private val LightColors = lightColors(
    primary = Accent,
    primaryVariant = Accent,
    secondary = Accent,
    background = Color(0xFFF6F8FA),
    surface = Color.White,
    onPrimary = Color.White,
    onBackground = Color(0xFF1F2328),
    onSurface = Color(0xFF1F2328),
)

private val DarkColors = darkColors(
    primary = Color(0xFF83B4FF),
    primaryVariant = Color(0xFF5B9CF5),
    secondary = Color(0xFF83B4FF),
    background = Color(0xFF11151B),
    surface = Color(0xFF1B222B),
    onPrimary = Color(0xFF062347),
    onBackground = Color(0xFFE6EDF5),
    onSurface = Color(0xFFE6EDF5),
)

enum class Destination(val label: String) {
    Home("Home"),
    Search("Search"),
    Settings("Settings"),
}

private fun Destination.icon() = when (this) {
    Destination.Home -> Icons.Default.Home
    Destination.Search -> Icons.Default.Search
    Destination.Settings -> Icons.Default.Settings
}

private class AppState(
    val storage: AppStorage,
    val engineManager: EngineManager,
    val startupManager: StartupManager,
) {
    var destination by mutableStateOf(Destination.Home)
    var engineStatus by mutableStateOf(EngineStatus.NOT_CONFIGURED)
    var engineVersion by mutableStateOf<String?>(null)
    var selectedEngineVersion by mutableStateOf(engineManager.selectedVersion)
    var installedVersions by mutableStateOf(engineManager.installedVersions)
    var engineError by mutableStateOf<String?>(null)
    var streams by mutableStateOf<List<StreamInfo>>(emptyList())
    var searchItems by mutableStateOf<List<SearchItem>>(emptyList())
    var searchLoading by mutableStateOf(false)
    var searchOff by mutableStateOf(false)
    var query by mutableStateOf("")
    var recentQueries by mutableStateOf(storage.recentQueries())
    var engineUrl by mutableStateOf(storage.engineBaseUrl())
    var remoteEngines by mutableStateOf(storage.remoteEngines())
    var logLines by mutableStateOf(engineManager.logLines())
    var releaseStatus by mutableStateOf("")
    val castTargets = mutableStateListOf<CastTarget>()
    var castStatus by mutableStateOf("")
    var castBusy by mutableStateOf(false)
    var engineSettings by mutableStateOf(storage.engineSettings())
    var runningSettings by mutableStateOf<EngineSettings?>(null)
    var runningVersion by mutableStateOf<String?>(null)
    var themePreference by mutableStateOf(storage.themePreference())
    var systemDark by mutableStateOf(
        runCatching { SystemThemeDetector.isDark() }.getOrDefault(false),
    )
    var recentStreams by mutableStateOf(storage.recentStreams())
    var preferredPlayer by mutableStateOf(storage.preferredPlayer())
    var showLicenses by mutableStateOf(false)
    var launchAtStartup by mutableStateOf(startupManager.isEnabled())
    var startupError by mutableStateOf<String?>(null)
    var installBusy by mutableStateOf(false)
    var engineRemovalVersion by mutableStateOf<String?>(null)
    var engineRemovalBusy by mutableStateOf(false)
    var searchError by mutableStateOf<String?>(null)
    val availableVersions = mutableStateListOf<EngineReleaseManager.Release>()
    var versionsLoaded by mutableStateOf(false)

    init {
        if (engineManager.isRunning()) {
            runningVersion = engineManager.runningVersion()
            runningSettings = storage.engineSettings()
        }
    }

    fun refreshEngineVersions() {
        installedVersions = engineManager.installedVersions
        selectedEngineVersion = engineManager.selectedVersion
    }

    fun updateEngineSettings(settings: EngineSettings) {
        engineSettings = settings
        storage.setEngineSettings(settings)
    }

    fun selectEngineVersion(version: String) {
        engineManager.selectVersion(version)
        selectedEngineVersion = version
        installedVersions = engineManager.installedVersions
    }

    fun rememberStream(stream: StreamInfo) {
        storage.addRecentStream(
            RecentStream(stream.network, stream.id, stream.title, System.currentTimeMillis()),
        )
        recentStreams = storage.recentStreams()
    }
}

private fun installLatest(state: AppState) {
    if (state.installBusy) return
    state.installBusy = true
    Thread {
        try {
            val version = EngineReleaseManager(state.storage).installLatest { message ->
                state.releaseStatus = message
            }
            state.refreshEngineVersions()
            state.selectEngineVersion(version)
            state.releaseStatus = "Installed $version"
        } catch (exception: Exception) {
            state.releaseStatus = "Install failed: ${exception.message}"
        } finally {
            state.installBusy = false
        }
    }.apply { isDaemon = true }.start()
}

private fun uninstallEngine(state: AppState, version: String) {
    if (state.engineRemovalBusy) return
    state.engineRemovalBusy = true
    Thread {
        try {
            val wasRunning = state.engineManager.runningVersion() == version
            state.engineManager.uninstallVersion(version)
            state.refreshEngineVersions()
            if (wasRunning) {
                state.engineStatus = EngineStatus.STOPPED
                state.runningVersion = null
                state.runningSettings = null
            }
            state.releaseStatus = "Removed Outpace Engine $version"
            state.engineRemovalVersion = null
        } catch (exception: Exception) {
            state.releaseStatus = "Could not remove $version: ${exception.message}"
        } finally {
            state.engineRemovalBusy = false
        }
    }.apply { isDaemon = true }.start()
}

private fun loadVersions(state: AppState) {
    if (state.versionsLoaded) return
    Thread {
        try {
            state.availableVersions.clear()
            state.availableVersions.addAll(EngineReleaseManager(state.storage).releases())
            state.versionsLoaded = true
        } catch (exception: Exception) {
            state.releaseStatus = "Could not load versions: ${exception.message}"
        }
    }.apply { isDaemon = true }.start()
}

private fun playStream(state: AppState, stream: StreamInfo, hls: Boolean = false) {
    Thread {
        try {
            val unavailable = ensureEngineReady(state)
            if (unavailable != null) throw IllegalStateException(unavailable)
            val api = EngineApi(state.engineUrl)
            val players = PlayerManager.installedPlayers()
            val player = players.firstOrNull { it.command == state.preferredPlayer } ?: players.firstOrNull()
                ?: throw IllegalStateException(playerUnavailableMessage())
            val url = if (hls) api.hlsUrl(stream.network, stream.id) else api.liveUrl(stream.network, stream.id)
            PlayerManager.open(player, url)
            state.rememberStream(stream)
            state.engineError = null
        } catch (exception: Exception) {
            state.engineError = exception.message ?: exception.javaClass.simpleName
        }
    }.apply { isDaemon = true }.start()
}

private fun playerUnavailableMessage(): String =
    if (System.getProperty("os.name").contains("windows", ignoreCase = true)) {
        "No VLC or mpv player found. Add the folder containing vlc.exe or mpv.exe to PATH, then restart Outpace."
    } else {
        "No VLC or mpv player found. Install one and ensure its executable is on PATH."
    }

private fun isLocalEngine(url: String, port: Int): Boolean =
    runCatching {
        val uri = URI(url)
        uri.host in setOf("127.0.0.1", "localhost", "::1", "[::1]") && uri.port == port
    }.getOrDefault(false)

private fun openExternalUrl(state: AppState, url: String) {
    try {
        java.awt.Desktop.getDesktop().browse(URI(url))
    } catch (exception: Exception) {
        state.engineError = "Could not open link: ${exception.message}"
    }
}

@Composable
private fun BrandMark(modifier: Modifier = Modifier) {
    Image(
        painter = BrandPainter,
        contentDescription = "Outpace",
        modifier = modifier.size(38.dp).clip(RoundedCornerShape(11.dp)),
    )
}

@Composable
private fun NavigationButton(destination: Destination, state: AppState) {
    val selected = state.destination == destination
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) Accent.copy(alpha = 0.12f) else Color.Transparent,
                androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
            )
            .clickable { state.destination = destination }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(destination.icon(), null, tint = if (selected) Accent else TextMuted)
        Text(
            destination.label,
            modifier = Modifier.padding(start = 12.dp),
            color = if (selected) Accent else Text,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun NavigationAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = TextMuted)
        Text(label, modifier = Modifier.padding(start = 12.dp), color = Text)
    }
}

private fun toggleEngine(state: AppState) {
    if (!isLocalEngine(state.engineUrl, state.engineSettings.port)) {
        state.destination = Destination.Settings
    } else if (state.engineManager.isRunning()) {
        stopEngine(state)
    } else if (state.engineManager.start(state.engineSettings)) {
        state.engineStatus = EngineStatus.STARTING
        state.runningSettings = state.engineSettings
        state.runningVersion = state.engineManager.selectedVersion
    } else {
        state.destination = Destination.Settings
    }
}

private fun stopEngine(state: AppState) {
    state.engineManager.stop()
    state.engineStatus = EngineStatus.STOPPED
    state.runningSettings = null
    state.runningVersion = null
}

private fun setTheme(state: AppState, preference: ThemePreference) {
    state.themePreference = preference
    state.storage.setThemePreference(preference)
}

private fun castError(state: AppState, exception: Exception): String {
    val apiException = exception as? ApiException
    val details = exception.message.orEmpty()
    return when {
        apiException?.statusCode == 404 && isLocalEngine(state.engineUrl, state.engineSettings.port) ->
            "Enable DLNA casting in Local engine settings, then restart the engine."
        apiException?.statusCode == 404 ->
            "Enable OUTPACE_ENABLE_CAST=1 on the remote engine and restart it."
        details.contains("loopback_bind", ignoreCase = true) ->
            "Enable LAN connections and restart the engine so the TV can reach the stream."
        else -> "DLNA request failed: $details"
    }
}

private fun ensureEngineReady(state: AppState, startLocalEngine: Boolean = true): String? {
    val local = isLocalEngine(state.engineUrl, state.engineSettings.port)
    if (local && !state.engineManager.isRunning()) {
        if (!startLocalEngine) {
            val alreadyReady = runCatching { EngineApi(state.engineUrl).health() }.getOrDefault(false)
            if (!alreadyReady) {
                return if (state.engineManager.binary == null) {
                    "No local engine is installed. Install one from Settings > Engine versions."
                } else {
                    "The local engine is stopped. Go to Home and select Start engine, then try again."
                }
            }
        } else {
            if (!state.engineManager.start(state.engineSettings)) {
                return "No local engine is installed. Install one from Settings > Engine versions."
            }
            state.runningSettings = state.engineSettings
            state.runningVersion = state.engineManager.selectedVersion
            state.engineStatus = EngineStatus.STARTING
        }
    }
    val api = EngineApi(state.engineUrl)
    val deadline = System.currentTimeMillis() + 15_000
    while (System.currentTimeMillis() < deadline) {
        val ready = try {
            api.health()
        } catch (_: Exception) {
            false
        }
        if (ready) return null
        Thread.sleep(500)
    }
    return if (local) {
        "The local engine did not become ready. Check Settings > Logs for details, then try starting it again."
    } else {
        "Could not reach the remote engine at ${state.engineUrl}. Check its address, network connection, and running status."
    }
}

private fun searchErrorMessage(state: AppState, exception: Exception): String {
    val apiException = exception as? ApiException
    val details = exception.message.orEmpty()
    if (apiException != null && (
            apiException.statusCode == 502 ||
                details.contains("search_upstream", ignoreCase = true) ||
                details.contains("getsockopt", ignoreCase = true) ||
                details.contains("connection refused", ignoreCase = true)
        )
    ) {
        return "The engine could not reach its stream-search provider. Check the engine's internet access or try again later."
    }
    if (exception is java.net.ConnectException || details.contains("connection refused", ignoreCase = true)) {
        return "Could not connect to the engine at ${state.engineUrl}. Check that it is running and the address is correct."
    }
    return when (apiException?.statusCode) {
        400 -> "The engine rejected this search query. Try a shorter search term."
        429 -> "The engine is limiting search requests. Wait a moment, then try again."
        503 -> "The engine's search service is unavailable. Try again later."
        504 -> "The engine's search provider timed out. Try again later."
        else -> "Search failed. Check the engine status and try again. Details: ${details.ifBlank { "unknown error" }}"
    }
}

private fun searchDisabledMessage(state: AppState): String =
    if (isLocalEngine(state.engineUrl, state.engineSettings.port)) {
        "Stream search is disabled. In Settings > Local engine, enable “Enable stream search”, then start or restart the engine."
    } else {
        "Stream search is disabled or unsupported by this remote engine. Enable search on that engine or choose another engine."
    }

@Composable
private fun AppMenuOption(label: String, onClick: () -> Unit) {
    DropdownMenuItem(onClick = onClick) {
        Text(label, color = MaterialTheme.colors.onSurface)
    }
}

@Composable
private fun OutpaceTextFieldColors() = TextFieldDefaults.outlinedTextFieldColors(
    textColor = Text,
    cursorColor = MaterialTheme.colors.primary,
    focusedBorderColor = MaterialTheme.colors.primary,
    unfocusedBorderColor = TextMuted.copy(alpha = 0.6f),
    focusedLabelColor = MaterialTheme.colors.primary,
    unfocusedLabelColor = TextMuted,
    placeholderColor = TextMuted,
    backgroundColor = Surface,
)

@Composable
private fun AppMenuBar(state: AppState, onQuit: () -> Unit) {
    var expandedMenu by remember { mutableStateOf<String?>(null) }
    Row(
        modifier = Modifier.fillMaxWidth().background(Surface),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf("File", "Engine", "View", "Help").forEach { label ->
            Box {
                TextButton(onClick = {
                    expandedMenu = if (expandedMenu == label) null else label
                }) {
                    Text(label, color = Text)
                }
                CompositionLocalProvider(LocalContentColor provides Text) {
                    DropdownMenu(
                        expanded = expandedMenu == label,
                        onDismissRequest = { expandedMenu = null },
                        modifier = Modifier.background(Surface),
                    ) {
                        when (label) {
                            "File" -> {
                                AppMenuOption("Settings") {
                                    expandedMenu = null
                                    state.destination = Destination.Settings
                                }
                                AppMenuOption("Quit") {
                                    expandedMenu = null
                                    onQuit()
                                }
                            }
                            "Engine" -> {
                                AppMenuOption(
                                    when {
                                        !isLocalEngine(state.engineUrl, state.engineSettings.port) -> "Remote engine settings"
                                        state.engineManager.isRunning() -> "Stop engine"
                                        else -> "Start engine"
                                    },
                                ) {
                                    expandedMenu = null
                                    toggleEngine(state)
                                }
                                AppMenuOption("Install latest engine") {
                                    expandedMenu = null
                                    installLatest(state)
                                }
                                AppMenuOption("Manage engine versions") {
                                    expandedMenu = null
                                    state.destination = Destination.Settings
                                    loadVersions(state)
                                }
                                AppMenuOption("View engine logs") {
                                    expandedMenu = null
                                    state.destination = Destination.Settings
                                }
                            }
                            "View" -> {
                                Destination.entries.forEach { destination ->
                                    AppMenuOption(destination.label) {
                                        expandedMenu = null
                                        state.destination = destination
                                    }
                                }
                                AppMenuOption("System theme") {
                                    expandedMenu = null
                                    setTheme(state, ThemePreference.SYSTEM)
                                }
                                AppMenuOption("Light theme") {
                                    expandedMenu = null
                                    setTheme(state, ThemePreference.LIGHT)
                                }
                                AppMenuOption("Dark theme") {
                                    expandedMenu = null
                                    setTheme(state, ThemePreference.DARK)
                                }
                            }
                            "Help" -> {
                                AppMenuOption("About Outpace") {
                                    expandedMenu = null
                                    state.destination = Destination.Settings
                                }
                                AppMenuOption("Open-source licenses") {
                                    expandedMenu = null
                                    state.showLicenses = true
                                }
                                AppMenuOption("Download latest release") {
                                    expandedMenu = null
                                    openExternalUrl(state, "https://github.com/marugalde/outpace-desktop/releases/latest")
                                }
                                AppMenuOption("Project on GitHub") {
                                    expandedMenu = null
                                    openExternalUrl(state, "https://github.com/marugalde/outpace-desktop")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    Divider(modifier = Modifier.fillMaxWidth().height(1.dp), color = Stroke)
}

fun main() = application {
    val storage = remember { AppStorage() }
    val engineManager = remember { EngineManager(storage) }
    val startupManager = remember { StartupManager() }
    val state = remember { AppState(storage, engineManager, startupManager) }
    val quit = {
        // The engine intentionally outlives the desktop UI; stopping it is an explicit action.
        exitApplication()
        exitProcess(0)
    }

    Window(
        onCloseRequest = quit,
        title = "Outpace",
        icon = BrandPainter,
        onPreviewKeyEvent = { event ->
            if (event.type != KeyEventType.KeyDown || !(event.isCtrlPressed || event.isMetaPressed)) {
                false
            } else {
                when (event.key) {
                    Key.Comma -> {
                        state.destination = Destination.Settings
                        true
                    }
                    Key.Q -> {
                        quit()
                        true
                    }
                    else -> false
                }
            }
        },
    ) {
        val darkTheme = when (state.themePreference) {
            ThemePreference.SYSTEM -> state.systemDark
            ThemePreference.LIGHT -> false
            ThemePreference.DARK -> true
        }
        MaterialTheme(colors = if (darkTheme) DarkColors else LightColors) {
            LaunchedEffect(state.themePreference) {
                while (state.themePreference == ThemePreference.SYSTEM) {
                    state.systemDark = withContext(Dispatchers.IO) { SystemThemeDetector.isDark() }
                    delay(2_000)
                }
            }
            LaunchedEffect(state.engineManager) {
                while (true) {
                    state.logLines = state.engineManager.logLines()
                    val api = EngineApi(state.engineUrl)
                    val processRunning = state.engineManager.isRunning()
                    state.engineStatus = when {
                        isLocalEngine(state.engineUrl, state.engineSettings.port) &&
                            state.engineManager.binary == null ->
                            EngineStatus.NOT_CONFIGURED
                        else -> try {
                            if (api.health()) EngineStatus.RUNNING
                            else if (processRunning) EngineStatus.STARTING
                            else EngineStatus.STOPPED
                        } catch (_: Exception) {
                            if (processRunning) EngineStatus.STARTING else EngineStatus.STOPPED
                        }
                    }
                    val installed = state.engineManager.installedVersions
                    if (installed != state.installedVersions) {
                        state.installedVersions = installed
                        state.selectedEngineVersion = state.engineManager.selectedVersion
                    }
                    when (state.engineStatus) {
                        EngineStatus.RUNNING -> {
                            state.runningVersion = state.engineManager.runningVersion()
                            if (state.runningSettings == null) state.runningSettings = state.engineSettings
                        }
                        EngineStatus.STOPPED -> {
                            state.runningSettings = null
                            state.runningVersion = null
                        }
                        else -> Unit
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

            CompositionLocalProvider(LocalContentColor provides Text) {
                Column(Modifier.fillMaxSize().background(Bg)) {
                    AppMenuBar(state, quit)
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                    val expanded = maxWidth >= 1000.dp
                    Row(Modifier.fillMaxSize()) {
                    if (expanded) {
                        Column(
                            modifier = Modifier.fillMaxHeight().width(220.dp).background(Surface).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BrandMark()
                                Text(
                                    "Outpace",
                                    modifier = Modifier.padding(start = 10.dp),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = Text,
                                )
                            }
                            Divider(color = Stroke, modifier = Modifier.padding(bottom = 10.dp))
                            Destination.entries.forEach { destination ->
                                NavigationButton(destination, state)
                            }
                            Text("ENGINE", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp, top = 14.dp))
                            NavigationAction("Manage versions", Icons.Default.Tune) {
                                state.destination = Destination.Settings
                                loadVersions(state)
                            }
                            NavigationAction("View logs", Icons.Default.Terminal) { state.destination = Destination.Settings }
                        }
                    } else {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight().width(96.dp),
                            backgroundColor = Surface,
                            elevation = 0.dp,
                        ) {
                            BrandMark(Modifier.padding(top = 16.dp, bottom = 18.dp))
                            Destination.entries.forEach { destination ->
                                NavigationRailItem(
                                    selected = state.destination == destination,
                                    onClick = { state.destination = destination },
                                    label = { Text(destination.label) },
                                    icon = { Icon(destination.icon(), destination.label) },
                                    alwaysShowLabel = true,
                                )
                            }
                        }
                    }
                    Divider(modifier = Modifier.fillMaxHeight().width(1.dp), color = Stroke)
                    Box(Modifier.fillMaxSize()) {
                        when (state.destination) {
                            Destination.Home -> HomeScreen(state)
                            Destination.Search -> SearchScreen(state)
                            Destination.Settings -> SettingsScreen(state)
                        }
                    }
                }
                    }
                    state.engineRemovalVersion?.let { version ->
                        androidx.compose.material.AlertDialog(
                            onDismissRequest = {
                                if (!state.engineRemovalBusy) state.engineRemovalVersion = null
                            },
                            title = { Text("Remove Outpace Engine $version?") },
                            text = {
                                Text(
                                    "The downloaded engine binary will be deleted. If it is running it will be stopped first, " +
                                        "and any streams using it will be interrupted.",
                                )
                            },
                            confirmButton = {
                                androidx.compose.material.TextButton(
                                    enabled = !state.engineRemovalBusy,
                                    onClick = { uninstallEngine(state, version) },
                                ) {
                                    Text(if (state.engineRemovalBusy) "Removing…" else "Remove")
                                }
                            },
                            dismissButton = {
                                androidx.compose.material.TextButton(
                                    enabled = !state.engineRemovalBusy,
                                    onClick = { state.engineRemovalVersion = null },
                                ) {
                                    Text("Cancel")
                                }
                            },
                        )
                    }
                    if (state.showLicenses) {
                    androidx.compose.material.AlertDialog(
                        onDismissRequest = { state.showLicenses = false },
                        title = { Text("Open-source licenses") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Outpace Desktop is distributed under the GNU Affero General Public License v3.0.")
                                Text(
                                    "Outpace Android: github.com/outpace-stream/outpace-android",
                                    modifier = Modifier.clickable {
                                        openExternalUrl(state, "https://github.com/outpace-stream/outpace-android")
                                    },
                                    color = Accent,
                                )
                                Text(
                                    "Outpace Engine: github.com/outpace-stream/outpace-engine",
                                    modifier = Modifier.clickable {
                                        openExternalUrl(state, "https://github.com/outpace-stream/outpace-engine")
                                    },
                                    color = Accent,
                                )
                                Text("Third-party dependency licenses are available from their respective projects.")
                            }
                        },
                        confirmButton = {
                            androidx.compose.material.TextButton(onClick = { state.showLicenses = false }) {
                                Text("Close")
                            }
                        },
                    )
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
    val localEngine = isLocalEngine(state.engineUrl, state.engineSettings.port)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrandMark()
            Text(
                "Outpace",
                modifier = Modifier.padding(start = 12.dp),
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
                color = Text,
            )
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
                        if (!localEngine) {
                            state.destination = Destination.Settings
                        } else if (state.engineManager.isRunning() || state.engineStatus == EngineStatus.STARTING) {
                            stopEngine(state)
                        } else if (state.engineManager.binary != null) {
                            state.engineStatus = if (state.engineManager.start(state.engineSettings)) EngineStatus.STARTING else EngineStatus.CRASHED
                            state.runningSettings = state.engineSettings
                            state.runningVersion = state.engineManager.selectedVersion
                        } else {
                            state.destination = Destination.Settings
                        }
                    },
                ) {
                    Text(
                        if (!localEngine) "Remote settings" else when (state.engineStatus) {
                            EngineStatus.NOT_CONFIGURED -> "Configure"
                            EngineStatus.STOPPED -> "Start engine"
                            EngineStatus.CRASHED -> "Restart engine"
                            EngineStatus.RUNNING -> "Stop engine"
                            EngineStatus.STARTING -> "Stop engine"
                        },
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
                colors = OutpaceTextFieldColors(),
                singleLine = true,
            )
            Button(
                onClick = {
                    val id = extractContentId(pasteText)
                    if (id != null) {
                        playStream(state, StreamInfo("ace", "cid:$id", null, 0, null))
                    } else {
                        state.engineError = "Enter a valid 40-character content id"
                    }
                },
                modifier = Modifier.height(56.dp),
            ) {
                Text("Play")
            }
        }
        state.engineError?.let { Text(it, color = Error, modifier = Modifier.padding(top = 8.dp)) }

        SectionTitle("NOW PLAYING")
        if (state.streams.isEmpty()) {
            EmptyCard("No active streams.")
        } else {
            state.streams.forEach { stream ->
                StreamCard(stream) { playStream(state, stream) }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "RECENTLY PLAYED",
                modifier = Modifier.weight(1f),
                color = TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            if (state.recentStreams.isNotEmpty()) {
                androidx.compose.material.TextButton(onClick = {
                    state.storage.clearRecentStreams()
                    state.recentStreams = emptyList()
                }) { Text("Clear") }
            }
        }
        if (state.recentStreams.isEmpty()) {
            EmptyCard("Recently played streams will appear here.")
        } else {
            state.recentStreams.forEach { recent ->
                val recentStream = StreamInfo(recent.network, recent.id, recent.title, 0, null)
                StreamCard(recentStream) { playStream(state, recentStream) }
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
                colors = OutpaceTextFieldColors(),
                singleLine = true,
            )
            Button(
                onClick = {
                    val query = state.query.trim()
                    if (query.isEmpty()) return@Button
                    state.searchLoading = true
                    state.searchOff = false
                    state.searchError = null
                    Thread {
                        try {
                            val unavailable = ensureEngineReady(state, startLocalEngine = false)
                            if (unavailable != null) {
                                state.searchError = unavailable
                                state.searchItems = emptyList()
                                return@Thread
                            }
                            val items = EngineApi(state.engineUrl).search(query)
                            state.searchItems = items ?: emptyList()
                            state.searchOff = items == null
                            state.storage.addRecentQuery(query)
                            state.recentQueries = state.storage.recentQueries()
                        } catch (exception: Exception) {
                            state.searchError = searchErrorMessage(state, exception)
                            state.searchItems = emptyList()
                        } finally {
                            state.searchLoading = false
                        }
                    }.apply { isDaemon = true }.start()
                },
                modifier = Modifier.height(56.dp),
                enabled = !state.searchLoading,
            ) {
                Text(if (state.searchLoading) "Searching…" else "Search")
            }
        }

        if (state.searchLoading) {
            CircularProgressIndicator(modifier = Modifier.padding(16.dp).height(32.dp).width(32.dp))
        }
        state.searchError?.let { Text(it, color = Error, modifier = Modifier.padding(top = 8.dp)) }
        if (state.searchOff) {
            EmptyCard(searchDisabledMessage(state))
        }
        if (state.recentQueries.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "RECENT QUERIES",
                    modifier = Modifier.weight(1f),
                    color = TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
                androidx.compose.material.TextButton(onClick = {
                    state.storage.clearRecentQueries()
                    state.recentQueries = emptyList()
                }) { Text("Clear") }
            }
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
                            playStream(state, StreamInfo("ace", "ih:${item.infohash}", item.name, 0, null))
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
    var portInput by remember { mutableStateOf(state.engineSettings.port.toString()) }
    var remoteName by remember { mutableStateOf("") }
    var remoteUrl by remember { mutableStateOf("") }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        PageTitle("Settings")
        SectionTitle("APPEARANCE")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ThemePreference.entries.forEach { preference ->
                Row(
                    modifier = Modifier.clickable {
                        state.themePreference = preference
                        state.storage.setThemePreference(preference)
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = state.themePreference == preference,
                        onClick = {
                            state.themePreference = preference
                            state.storage.setThemePreference(preference)
                        },
                    )
                    Text(
                        preference.name.lowercase().replaceFirstChar(Char::uppercase),
                        color = Text,
                    )
                }
            }
        }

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
                    Button(onClick = { installLatest(state) }, enabled = !state.installBusy) {
                        Text(if (state.installBusy) "Installing…" else "Install latest engine")
                    }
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
            colors = OutpaceTextFieldColors(),
            singleLine = true,
        )
        SectionTitle("REMOTE ENGINES")
        Text("Save up to 16 remote Outpace Engine endpoints.", color = TextMuted, fontSize = 13.sp)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = remoteName,
                onValueChange = { remoteName = it },
                modifier = Modifier.weight(0.7f),
                label = { Text("Name") },
                colors = OutpaceTextFieldColors(),
                singleLine = true,
            )
            OutlinedTextField(
                value = remoteUrl,
                onValueChange = { remoteUrl = it },
                modifier = Modifier.weight(1.3f),
                label = { Text("http(s)://host:port") },
                colors = OutpaceTextFieldColors(),
                singleLine = true,
            )
            Button(
                enabled = state.remoteEngines.size < 16 && remoteName.isNotBlank(),
                onClick = {
                    try {
                        val uri = URI(remoteUrl.trim().trimEnd('/'))
                        require(uri.scheme in setOf("http", "https") && !uri.host.isNullOrBlank())
                        require(uri.userInfo == null && uri.query == null && uri.fragment == null)
                        val endpoint = uri.toString().trimEnd('/')
                        val updated = (state.remoteEngines.filterNot { it.url == endpoint } +
                            RemoteEngine(remoteName.trim(), endpoint)).take(16)
                        state.storage.saveRemoteEngines(updated)
                        state.remoteEngines = updated
                        state.engineUrl = endpoint
                        state.storage.setEngineBaseUrl(endpoint)
                        remoteName = ""
                        remoteUrl = ""
                    } catch (exception: Exception) {
                        state.engineError = "Invalid remote engine URL: ${exception.message}"
                    }
                },
                modifier = Modifier.height(56.dp),
            ) { Text("Add") }
        }
        state.remoteEngines.forEach { remote ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable {
                    state.engineUrl = remote.url
                    state.storage.setEngineBaseUrl(remote.url)
                }.padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = state.engineUrl == remote.url, onClick = {
                    state.engineUrl = remote.url
                    state.storage.setEngineBaseUrl(remote.url)
                })
                Column(Modifier.weight(1f)) {
                    Text(remote.name, color = Text)
                    Text(remote.url, color = TextMuted, fontSize = 12.sp)
                }
                androidx.compose.material.IconButton(onClick = {
                    val updated = state.remoteEngines.filterNot { it.url == remote.url }
                    state.storage.saveRemoteEngines(updated)
                    state.remoteEngines = updated
                    if (state.engineUrl == remote.url) {
                        state.engineUrl = "http://127.0.0.1:${state.engineSettings.port}"
                        state.storage.setEngineBaseUrl(state.engineUrl)
                    }
                }) {
                    Icon(Icons.Default.Delete, "Remove remote engine", tint = Error)
                }
            }
        }

        SectionTitle("LOCAL ENGINE")
        Text(
            "Engine binaries are stored under ${state.engineManager.enginesDir}",
            color = TextMuted,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
        )
        val selectedVersion = state.selectedEngineVersion
        val restartRequired = state.engineManager.isRunning() &&
            (state.runningSettings != state.engineSettings || state.runningVersion != selectedVersion)
        if (restartRequired) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Restart the engine to apply the selected version or settings.",
                    color = Warn,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = {
                    state.engineManager.stop()
                    state.engineStatus =
                        if (state.engineManager.start(state.engineSettings)) EngineStatus.STARTING
                        else EngineStatus.CRASHED
                    state.runningSettings = state.engineSettings
                    state.runningVersion = state.engineManager.selectedVersion
                }) { Text("Restart") }
            }
        }
        OutlinedTextField(
            value = portInput,
            onValueChange = { input ->
                portInput = input
                input.toIntOrNull()?.takeIf { it in 1024..65535 }?.let { port ->
                    state.updateEngineSettings(state.engineSettings.copy(port = port))
                    state.engineUrl = "http://127.0.0.1:$port"
                    state.storage.setEngineBaseUrl(state.engineUrl)
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            label = { Text("Local API port (1024-65535)") },
            colors = OutpaceTextFieldColors(),
            singleLine = true,
        )
        SettingSwitch("Allow LAN connections", state.engineSettings.lan) {
            state.updateEngineSettings(state.engineSettings.copy(lan = it))
        }
        if (state.engineSettings.lan) {
            Text(
                "The engine API has no authentication and will be reachable from devices on your local network.",
                color = Warn,
                fontSize = 13.sp,
            )
        }
        SettingSwitch("Enable seeding", state.engineSettings.seeding) {
            state.updateEngineSettings(state.engineSettings.copy(seeding = it))
        }
        SettingSwitch("Enable inbound connections", state.engineSettings.inbound) {
            state.updateEngineSettings(state.engineSettings.copy(inbound = it))
        }
        SettingSwitch("Enable automatic port mapping", state.engineSettings.portMapping) {
            state.updateEngineSettings(state.engineSettings.copy(portMapping = it))
        }
        SettingSwitch("Enable DLNA casting", state.engineSettings.cast) {
            state.updateEngineSettings(state.engineSettings.copy(cast = it))
        }
        if (state.engineSettings.cast && !state.engineSettings.lan) {
            Text(
                "Casting needs LAN access so the TV can reach this engine.",
                color = Warn,
                fontSize = 13.sp,
            )
        }
        SettingSwitch("Enable Ace Stream compatibility", state.engineSettings.aceCompat) {
            state.updateEngineSettings(state.engineSettings.copy(aceCompat = it))
        }
        SettingSwitch("Enable stream search", state.engineSettings.search) {
            state.updateEngineSettings(state.engineSettings.copy(search = it))
        }

        SectionTitle("ENGINE VERSIONS")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.material.TextButton(onClick = { loadVersions(state) }) { Text("Check releases") }
            androidx.compose.material.TextButton(
                onClick = { state.versionsLoaded = false; loadVersions(state) },
            ) { Text("Refresh") }
        }
        if (state.installedVersions.isEmpty()) {
            EmptyCard("No engine versions installed.")
        } else {
            state.installedVersions.forEach { version ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { state.selectEngineVersion(version) }
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = selectedVersion == version,
                        onClick = { state.selectEngineVersion(version) },
                    )
                    Text(version, modifier = Modifier.weight(1f), color = Text)
                    if (state.runningVersion == version) Text("Running", color = Ok)
                    androidx.compose.material.IconButton(
                        enabled = !state.engineRemovalBusy,
                        onClick = { state.engineRemovalVersion = version },
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            "Remove engine version $version",
                            tint = Error,
                        )
                    }
                }
            }
        }
        state.availableVersions.take(10).forEach { release ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Outpace Engine ${release.version}")
                    if (release.version in state.installedVersions) {
                        Text("Installed", color = TextMuted, fontSize = 12.sp)
                    }
                }
                if (release.version !in state.installedVersions) {
                    androidx.compose.material.TextButton(
                        enabled = !state.installBusy,
                        onClick = {
                            if (!state.installBusy) {
                                state.installBusy = true
                                Thread {
                                    try {
                                        val installed = EngineReleaseManager(state.storage).installVersion(release.version) {
                                            state.releaseStatus = it
                                        }
                                        state.refreshEngineVersions()
                                        state.selectEngineVersion(installed)
                                        state.releaseStatus = "Installed $installed"
                                    } catch (exception: Exception) {
                                        state.releaseStatus = "Install failed: ${exception.message}"
                                    } finally {
                                        state.installBusy = false
                                    }
                                }.apply { isDaemon = true }.start()
                            }
                        },
                    ) { Text("Install") }
                }
            }
        }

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
            Text(playerUnavailableMessage(), color = TextMuted)
        } else {
            players.forEach { player ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        state.preferredPlayer = player.command
                        state.storage.setPreferredPlayer(player.command)
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = state.preferredPlayer == player.command ||
                            (state.preferredPlayer.isBlank() && players.firstOrNull() == player),
                        onClick = {
                            state.preferredPlayer = player.command
                            state.storage.setPreferredPlayer(player.command)
                        },
                    )
                    Text("${player.name}: ${player.command}", color = Text)
                }
            }
        }

        SectionTitle("STARTUP")
        if (state.startupManager.isSupported()) {
            SettingSwitch("Launch Outpace when I sign in", state.launchAtStartup) { enabled ->
                try {
                    state.startupManager.setEnabled(enabled)
                    state.launchAtStartup = enabled
                    state.startupError = null
                } catch (exception: Exception) {
                    state.startupError = exception.message ?: "Could not update startup settings."
                }
            }
        } else {
            Text("Available when running an installed desktop build.", color = TextMuted, fontSize = 13.sp)
        }
        state.startupError?.let { Text(it, color = Error, modifier = Modifier.padding(top = 4.dp)) }

        SectionTitle("DLNA CAST")
        Text(
            "Discover a compatible TV, then cast one of this engine's active streams.",
            color = TextMuted,
            fontSize = 13.sp,
        )
        if (state.streams.isEmpty()) {
            Text("No active streams to cast. Start or join a stream first.", color = TextMuted, fontSize = 13.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                if (state.castBusy) return@Button
                state.castBusy = true
                state.castStatus = "Searching for DLNA renderers…"
                Thread {
                    try {
                        val unavailable = ensureEngineReady(state)
                        if (unavailable != null) {
                            state.castStatus = unavailable
                            return@Thread
                        }
                        val targets = CastApi(state.engineUrl).targets(refresh = true)
                        state.castTargets.clear()
                        state.castTargets.addAll(targets)
                        state.castStatus = if (targets.isEmpty()) "No compatible renderers found." else "${targets.size} renderer(s) found."
                    } catch (exception: Exception) {
                        state.castStatus = castError(state, exception)
                    } finally {
                        state.castBusy = false
                    }
                }.apply { isDaemon = true }.start()
            }, enabled = !state.castBusy) {
                Text(if (state.castBusy) "Searching…" else "Discover renderers")
            }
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
                        if (state.castBusy) return@Button
                        val stream = state.streams.firstOrNull()
                        if (stream == null) {
                            state.castStatus = "Start or join a stream before casting."
                        } else {
                            state.castBusy = true
                            state.castStatus = "Connecting to ${target.name}…"
                            Thread {
                                try {
                                    CastApi(state.engineUrl).play(target.id, stream.network, stream.id)
                                    state.castStatus = "Casting ${stream.title ?: stream.id} to ${target.name}"
                                } catch (exception: Exception) {
                                    state.castStatus = castError(state, exception)
                                } finally {
                                    state.castBusy = false
                                }
                            }.apply { isDaemon = true }.start()
                        }
                    }, enabled = !state.castBusy && state.streams.isNotEmpty()) { Text("Cast") }
                    Button(onClick = {
                        if (state.castBusy) return@Button
                        state.castBusy = true
                        Thread {
                            try {
                                CastApi(state.engineUrl).stop(target.id)
                                state.castStatus = "Stopped cast to ${target.name}"
                            } catch (exception: Exception) {
                                state.castStatus = castError(state, exception)
                            } finally {
                                state.castBusy = false
                            }
                        }.apply { isDaemon = true }.start()
                    }, enabled = !state.castBusy) { Text("Stop") }
                }
            }
        }

        SectionTitle("ABOUT")
        Text("Outpace Desktop $appVersion", fontWeight = FontWeight.Medium, color = Text)
        Text(
            "Source repositories and licenses",
            color = TextMuted,
            modifier = Modifier.padding(top = 4.dp),
        )
        androidx.compose.material.TextButton(onClick = { state.showLicenses = true }) {
            Text("View licenses and references")
        }
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f), color = Text)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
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
