package io.github.outpacestream.desktop.playback

import java.io.File

data class Player(val name: String, val command: String)

object PlayerManager {
    fun installedPlayers(): List<Player> {
        val osName = System.getProperty("os.name").lowercase()
        if (osName.contains("windows")) {
            return listOf("vlc.exe" to "VLC", "mpv.exe" to "Mpv").mapNotNull { (executable, name) ->
                findWindowsPlayer(executable)?.let { Player(name, it.absolutePath) }
            }
        }

        val candidates = if (osName.contains("mac")) {
            listOf("/Applications/VLC.app/Contents/MacOS/VLC", "/opt/homebrew/bin/mpv", "/usr/local/bin/mpv")
        } else {
            listOf("/usr/bin/vlc", "/usr/bin/mpv")
        }
        return candidates.mapNotNull { path ->
            val file = File(path)
            if (file.isFile && file.canExecute()) {
                val name = file.nameWithoutExtension.lowercase().replaceFirstChar { it.uppercase() }
                Player(name, file.absolutePath)
            } else null
        }.distinctBy { it.command }
    }

    fun open(player: Player, url: String) {
        ProcessBuilder(player.command, url).inheritIO().start()
    }

    internal fun findOnPath(name: String, pathValue: String? = System.getenv("PATH")): File? =
        pathValue?.split(File.pathSeparator)?.asSequence()
            ?.map { it.trim().removeSurrounding("\"") }
            ?.filter { it.isNotEmpty() }
            ?.map { File(it, name) }
            ?.firstOrNull { it.isFile && it.canExecute() }

    internal fun findWindowsPlayer(
        name: String,
        pathValue: String? = System.getenv("PATH"),
        environment: Map<String, String> = System.getenv(),
    ): File? {
        findOnPath(name, pathValue)?.let { return it }
        if (!name.equals("vlc.exe", ignoreCase = true)) return null
        return windowsVlcDirectories(environment)
            .asSequence()
            .map { File(it, name) }
            .firstOrNull { it.isFile && it.canExecute() }
    }

    private fun windowsVlcDirectories(environment: Map<String, String>): List<File> =
        listOf("ProgramFiles", "ProgramFiles(x86)").mapNotNull { key ->
            environment[key]?.trim()?.removeSurrounding("\"")?.takeIf { it.isNotEmpty() }
                ?.let { File(it, "VideoLAN${File.separator}VLC") }
        } + listOfNotNull(
            environment["LOCALAPPDATA"]?.trim()?.removeSurrounding("\"")?.takeIf { it.isNotEmpty() }
                ?.let { File(it, "Programs${File.separator}VideoLAN${File.separator}VLC") },
        )
}
