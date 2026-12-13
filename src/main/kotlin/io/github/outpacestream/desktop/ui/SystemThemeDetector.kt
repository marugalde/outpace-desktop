package io.github.outpacestream.desktop.ui

import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

internal object SystemThemeDetector {
    fun isDark(
        osName: String = System.getProperty("os.name").lowercase(),
        environment: Map<String, String> = System.getenv(),
        home: Path = Path.of(System.getProperty("user.home")),
    ): Boolean = when {
        osName.contains("windows") -> windowsThemeIsDark()
        osName.contains("mac") -> commandOutput("defaults", "read", "-g", "AppleInterfaceStyle")
            ?.contains("dark", ignoreCase = true) == true
        else -> linuxThemeIsDark(environment, home)
    }

    internal fun linuxThemeIsDark(
        environment: Map<String, String>,
        home: Path,
        colorScheme: String? = commandOutput("gsettings", "get", "org.gnome.desktop.interface", "color-scheme"),
        gtkTheme: String? = commandOutput("gsettings", "get", "org.gnome.desktop.interface", "gtk-theme"),
    ): Boolean {
        environment["GTK_THEME"]?.let { theme ->
            if (theme.contains(":dark", ignoreCase = true) || theme.contains("dark", ignoreCase = true)) return true
            if (theme.contains(":light", ignoreCase = true) || theme.contains("light", ignoreCase = true)) return false
        }

        if (colorScheme?.contains("prefer-dark", ignoreCase = true) == true) return true
        if (colorScheme?.contains("prefer-light", ignoreCase = true) == true) return false
        if (gtkTheme?.contains("dark", ignoreCase = true) == true) return true
        if (gtkTheme?.contains("light", ignoreCase = true) == true) return false

        val kdeGlobals = home.resolve(".config/kdeglobals")
        if (Files.isRegularFile(kdeGlobals)) {
            val colorSchemeName = Files.readAllLines(kdeGlobals)
                .firstOrNull { it.startsWith("ColorScheme=") }
                ?.substringAfter('=')
            if (colorSchemeName != null) return colorSchemeName.contains("dark", ignoreCase = true)
        }
        return false
    }

    internal fun windowsRegistryThemeIsDark(output: String): Boolean? {
        val setting = Regex("""AppsUseLightTheme\s+REG_DWORD\s+0x([0-9a-f]+)""", RegexOption.IGNORE_CASE)
            .find(output)?.groupValues?.get(1)?.toIntOrNull(16)
        return setting?.let { it == 0 }
    }

    private fun windowsThemeIsDark(): Boolean {
        val output = commandOutput(
            "reg.exe",
            "query",
            "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
            "/v",
            "AppsUseLightTheme",
        ) ?: return false
        return windowsRegistryThemeIsDark(output) ?: false
    }

    private fun commandOutput(vararg command: String): String? {
        return try {
            val process = ProcessBuilder(*command).redirectErrorStream(true).start()
            if (!process.waitFor(1, TimeUnit.SECONDS)) {
                process.destroyForcibly()
                null
            } else if (process.exitValue() != 0) {
                null
            } else {
                process.inputStream.bufferedReader().use { it.readText().trim() }
            }
        } catch (_: Exception) {
            null
        }
    }
}
