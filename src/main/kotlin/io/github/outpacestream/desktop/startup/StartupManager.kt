package io.github.outpacestream.desktop.startup

import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

class StartupManager {
    private val os = System.getProperty("os.name").lowercase()
    private val launcher = ProcessHandle.current().info().command()
        .map(Path::of)
        .orElse(null)

    fun isSupported(): Boolean =
        launcher != null && launcher.fileName.toString().lowercase() in setOf("outpace", "outpace.exe") &&
            (os.contains("windows") || os.contains("mac") || os.contains("linux"))

    fun isEnabled(): Boolean {
        if (!isSupported()) return false
        return when {
            os.contains("windows") -> runCommand("query", "/v", "Outpace").first == 0
            else -> Files.exists(startupFile())
        }
    }

    fun setEnabled(enabled: Boolean) {
        check(isSupported()) { "Launch at login is available only in the installed desktop application." }
        when {
            os.contains("windows") -> setWindowsEnabled(enabled)
            enabled -> writeStartupFile()
            else -> Files.deleteIfExists(startupFile())
        }
    }

    private fun startupFile(): Path = when {
        os.contains("mac") ->
            Path.of(System.getProperty("user.home"), "Library", "LaunchAgents", "io.github.outpacestream.desktop.plist")
        else ->
            Path.of(
                System.getenv("XDG_CONFIG_HOME")?.takeIf(String::isNotBlank)
                    ?: Path.of(System.getProperty("user.home"), ".config").toString(),
                "autostart",
                "io.github.outpacestream.desktop.desktop",
            )
    }

    private fun writeStartupFile() {
        val destination = startupFile()
        Files.createDirectories(destination.parent)
        val command = requireNotNull(launcher).toAbsolutePath().normalize().toString()
        val contents = if (os.contains("mac")) {
            """<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0">
<dict>
  <key>Label</key><string>io.github.outpacestream.desktop</string>
  <key>ProgramArguments</key><array><string>${xmlEscape(command)}</string></array>
  <key>RunAtLoad</key><true/>
</dict>
</plist>
"""
        } else {
            val escapedCommand = command.replace("\\", "\\\\").replace("\"", "\\\"")
            """[Desktop Entry]
Type=Application
Name=Outpace
Exec="$escapedCommand"
Terminal=false
X-GNOME-Autostart-enabled=true
"""
        }
        val temporary = Files.createTempFile(destination.parent, "outpace-startup-", ".tmp")
        try {
            Files.writeString(temporary, contents)
            try {
                Files.move(
                    temporary,
                    destination,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(temporary)
        }
    }

    private fun setWindowsEnabled(enabled: Boolean) {
        val (exitCode, output) = if (enabled) {
            runCommand(
                "add",
                "/v",
                "Outpace",
                "/t",
                "REG_SZ",
                "/d",
                "\"${requireNotNull(launcher).toAbsolutePath().normalize()}\"",
                "/f",
            )
        } else {
            runCommand("delete", "/v", "Outpace", "/f")
        }
        if (exitCode != 0 && (enabled || !output.contains("unable to find", ignoreCase = true))) {
            error("Could not update Windows startup entry: $output")
        }
    }

    private fun runCommand(vararg arguments: String): Pair<Int, String> {
        val process = ProcessBuilder(
            listOf("reg.exe", if (arguments.firstOrNull() == "query") "query" else arguments.firstOrNull().orEmpty()) +
                listOf("HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run") +
                arguments.drop(1),
        ).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        return process.waitFor() to output
    }

    private fun xmlEscape(value: String): String =
        value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&apos;")
}
