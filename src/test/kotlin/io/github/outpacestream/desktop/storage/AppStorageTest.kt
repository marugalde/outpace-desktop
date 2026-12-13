package io.github.outpacestream.desktop.storage

import io.github.outpacestream.desktop.core.RecentStream
import io.github.outpacestream.desktop.core.RemoteEngine
import io.github.outpacestream.desktop.core.ThemePreference
import io.github.outpacestream.desktop.engine.EngineSettings
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AppStorageTest {
    @Test
    fun defaultsToSystemTheme() = withStorage { storage ->
        assertEquals(ThemePreference.SYSTEM, storage.themePreference())
    }

    @Test
    fun persistsThemeEngineSettingsAndPreferredPlayer() = withStorage { storage ->
        val settings = EngineSettings(
            lan = true,
            port = 7890,
            seeding = false,
            inbound = true,
            portMapping = true,
            cast = true,
            aceCompat = false,
            search = true,
        )

        storage.setThemePreference(ThemePreference.DARK)
        storage.setEngineSettings(settings)
        storage.setPreferredPlayer("/usr/bin/mpv")

        assertEquals(ThemePreference.DARK, storage.themePreference())
        assertEquals(settings, storage.engineSettings())
        assertEquals("/usr/bin/mpv", storage.preferredPlayer())
    }

    @Test
    fun recentStreamsAreDeduplicatedAndCappedAtTwelve() = withStorage { storage ->
        repeat(12) { index ->
            storage.addRecentStream(RecentStream("ace", "id-$index", "Stream $index", index.toLong()))
        }
        storage.addRecentStream(RecentStream("ace", "id-3", "Updated title", 20))
        storage.addRecentStream(RecentStream("ace", "id-new", "Newest", 21))

        val recent = storage.recentStreams()
        assertEquals(12, recent.size)
        assertEquals("id-new", recent.first().id)
        assertEquals(1, recent.count { it.id == "id-3" })
        assertEquals("Updated title", recent.first { it.id == "id-3" }.title)
    }

    @Test
    fun recentQueriesAreDeduplicatedAndCanBeCleared() = withStorage { storage ->
        storage.addRecentQuery("news")
        storage.addRecentQuery("music")
        storage.addRecentQuery("NEWS")

        assertEquals(listOf("NEWS", "music"), storage.recentQueries())

        storage.clearRecentQueries()
        assertEquals(emptyList(), storage.recentQueries())
    }

    @Test
    fun selectedEngineVersionCanBeCleared() = withStorage { storage ->
        storage.selectEngineVersion("1.2.3")
        assertEquals("1.2.3", storage.selectedEngineVersion())

        storage.clearSelectedEngineVersion()
        assertEquals(null, storage.selectedEngineVersion())
    }

    @Test
    fun remoteEngineListIsLimitedToSixteen() = withStorage { storage ->
        val entries = (1..16).map { RemoteEngine("Engine $it", "http://engine-$it:6878") }
        storage.saveRemoteEngines(entries)
        assertEquals(entries, storage.remoteEngines())
        assertFailsWith<IllegalArgumentException> {
            storage.saveRemoteEngines(entries + RemoteEngine("Extra", "http://extra:6878"))
        }
    }

    private fun withStorage(block: (AppStorage) -> Unit) {
        val directory = Files.createTempDirectory("outpace-storage-test")
        try {
            block(AppStorage(directory))
        } finally {
            directory.toFile().deleteRecursively()
        }
    }
}
