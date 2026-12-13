package io.github.outpacestream.desktop.ui

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class SystemThemeDetectorTest {
    @Test
    fun detectsWindowsDarkThemeRegistryValue() {
        assertEquals(
            true,
            SystemThemeDetector.windowsRegistryThemeIsDark(
                "AppsUseLightTheme    REG_DWORD    0x0",
            ),
        )
        assertEquals(
            false,
            SystemThemeDetector.windowsRegistryThemeIsDark(
                "AppsUseLightTheme    REG_DWORD    0x1",
            ),
        )
    }

    @Test
    fun detectsLinuxThemeFromGtkEnvironmentAndKdeConfig() {
        val home = Files.createTempDirectory("outpace-theme-test")
        try {
            assertEquals(
                true,
                SystemThemeDetector.linuxThemeIsDark(mapOf("GTK_THEME" to "Adwaita:dark"), home, null, null),
            )
            assertEquals(
                false,
                SystemThemeDetector.linuxThemeIsDark(mapOf("GTK_THEME" to "Adwaita:light"), home, null, null),
            )

            val config = Files.createDirectories(home.resolve(".config")).resolve("kdeglobals")
            Files.writeString(config, "[General]\nColorScheme=BreezeDark\n")
            assertEquals(true, SystemThemeDetector.linuxThemeIsDark(emptyMap(), home, null, null))
        } finally {
            home.toFile().deleteRecursively()
        }
    }
}
