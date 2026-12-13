package io.github.outpacestream.desktop.engine

import io.github.outpacestream.desktop.storage.AppStorage
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertTrue

class EngineReleaseManagerTest {
    @Test
    fun extractsExecutableFromWindowsZipWithBackslashPaths() {
        val directory = Files.createTempDirectory("outpace-windows-engine")
        try {
            val archive = directory.resolve("engine.zip")
            val staging = Files.createDirectory(directory.resolve("staging"))
            val executable = byteArrayOf(0x4d, 0x5a, 0x01)
            ZipOutputStream(Files.newOutputStream(archive)).use { zip ->
                zip.putNextEntry(ZipEntry("outpace-1.5.1-x86_64-pc-windows-msvc\\outpace.exe"))
                zip.write(executable)
                zip.closeEntry()
            }

            val extracted = EngineReleaseManager(AppStorage(directory.resolve("app")))
                .extractZip(archive, "outpace.exe", staging)

            assertTrue(Files.isRegularFile(extracted))
            assertContentEquals(executable, Files.readAllBytes(extracted))
        } finally {
            directory.toFile().deleteRecursively()
        }
    }
}
