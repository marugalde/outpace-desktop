package io.github.outpacestream.desktop.playback

import java.io.File

data class Player(val name: String, val command: String)

object PlayerManager {
    fun installedPlayers(): List<Player> {
        val candidates = when {
            System.getProperty("os.name").lowercase().contains("windows") ->
                listOf("vlc.exe", "mpv.exe")
            System.getProperty("os.name").lowercase().contains("mac") ->
                listOf("/Applications/VLC.app/Contents/MacOS/VLC", "/opt/homebrew/bin/mpv", "/usr/local/bin/mpv")
            else ->
                listOf("/usr/bin/vlc", "/usr/bin/mpv")
        }
        return candidates.mapNotNull { path ->
            val file = File(path)
            if (file.exists()) {
                val name = file.nameWithoutExtension.lowercase().replaceFirstChar { it.uppercase() }
                Player(name, file.absolutePath)
            } else if (path.substringAfterLast('/') .lowercase() in setOf("vlc.exe", "mpv.exe")) {
                findOnPath(path.substringBeforeLast('.'))?.let { Player(it.nameWithoutExtension, it.absolutePath) }
            } else null
        }.distinctBy { it.command }
    }

    fun open(player: Player, url: String) {
        ProcessBuilder(player.command, url).inheritIO().start()
    }

    private fun findOnPath(name: String): File? =
        System.getenv("PATH")?.split(File.pathSeparator)?.asSequence()
            ?.map { File(it, name) }
            ?.firstOrNull { it.isFile && it.canExecute() }
            ?.let { it }
}
