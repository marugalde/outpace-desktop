package io.github.outpacestream.desktop.playback

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlayerManagerTest {
    @Test
    fun findsWindowsExecutableByItsFullNameOnPath() {
        val directory = Files.createTempDirectory("outpace-player-test")
        try {
            val executable = directory.resolve("mpv.exe")
            Files.write(executable, byteArrayOf())
            executable.toFile().setExecutable(true)

            assertEquals(
                executable.toFile().absolutePath,
                PlayerManager.findOnPath("mpv.exe", directory.toString())?.absolutePath,
            )
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    @Test
    fun doesNotMatchAnExecutableWhenItsExtensionIsMissing() {
        val directory = Files.createTempDirectory("outpace-player-test")
        try {
            val executable = directory.resolve("vlc")
            Files.write(executable, byteArrayOf())
            executable.toFile().setExecutable(true)

            assertNull(PlayerManager.findOnPath("vlc.exe", directory.toString()))
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    @Test
    fun findsVlcInStandardWindowsInstallDirectory() {
        val directory = Files.createTempDirectory("outpace-player-test")
        try {
            val executable = Files.createDirectories(directory.resolve("VideoLAN/VLC"))
                .resolve("vlc.exe")
            Files.write(executable, byteArrayOf())
            executable.toFile().setExecutable(true)

            assertEquals(
                executable.toFile().absolutePath,
                PlayerManager.findWindowsPlayer(
                    "vlc.exe",
                    pathValue = "",
                    environment = mapOf("ProgramFiles" to directory.toString()),
                )?.absolutePath,
            )
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    @Test
    fun findsVlcInThe32BitWindowsInstallDirectory() {
        val directory = Files.createTempDirectory("outpace-player-test")
        try {
            val executable = Files.createDirectories(directory.resolve("VideoLAN/VLC"))
                .resolve("vlc.exe")
            Files.write(executable, byteArrayOf())
            executable.toFile().setExecutable(true)

            assertEquals(
                executable.toFile().absolutePath,
                PlayerManager.findWindowsPlayer(
                    "vlc.exe",
                    pathValue = "",
                    environment = mapOf("ProgramFiles(x86)" to directory.toString()),
                )?.absolutePath,
            )
        } finally {
            directory.toFile().deleteRecursively()
        }
    }
}
