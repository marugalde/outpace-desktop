package io.github.outpacestream.desktop.playback

import java.io.File

data class Player(val name: String, val command: String)

object PlayerManager {
    fun installedPlayers(): List<Player> {
        val osName = System.getProperty("os.name").lowercase()
        if (osName.contains("windows")) {
            return listOf("vlc.exe" to "VLC", "mpv.exe" to "Mpv").mapNotNull { (executable, name) ->
                findOnPath(executable)?.let { Player(name, it.absolutePath) }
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
}
