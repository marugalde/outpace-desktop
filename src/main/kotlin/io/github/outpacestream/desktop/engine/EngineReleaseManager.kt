package io.github.outpacestream.desktop.engine

import io.github.outpacestream.desktop.storage.AppStorage
import org.json.JSONObject
import org.json.JSONArray
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import java.util.zip.ZipInputStream

class EngineReleaseManager(private val storage: AppStorage) {
    data class Release(val version: String, val body: String)

    fun latest(): Release {
        val root = JSONObject(httpGet("https://api.github.com/repos/outpace-stream/outpace-engine/releases/latest"))
        val tag = root.optString("tag_name")
        require(tag.startsWith("v")) { "Invalid engine release tag" }
        return Release(tag.removePrefix("v"), root.optString("body"))
    }

    fun installLatest(progress: (String) -> Unit = {}): String {
        return installVersion(latest().version, progress)
    }

    fun releases(): List<Release> {
        val root = JSONArray(httpGet("https://api.github.com/repos/outpace-stream/outpace-engine/releases?per_page=30"))
        return (0 until root.length()).mapNotNull { index ->
            val release = root.optJSONObject(index) ?: return@mapNotNull null
            if (release.optBoolean("draft") || release.optBoolean("prerelease")) return@mapNotNull null
            val tag = release.optString("tag_name")
            if (!tag.startsWith("v")) return@mapNotNull null
            Release(tag.removePrefix("v"), release.optString("body"))
        }
    }

    fun installVersion(version: String, progress: (String) -> Unit = {}): String {
        require(version.matches(Regex("""\d+\.\d+\.\d+([-.][A-Za-z0-9.-]+)?"""))) {
            "Invalid engine version"
        }
        return install(version, progress)
    }

    private fun install(version: String, progress: (String) -> Unit): String {
        val release = Release(version, "")
        progress("Preparing Outpace Engine ${release.version}")
        val target = desktopTarget()
        val archiveName = "outpace-${release.version}-${target}.${if (target.contains("windows")) "zip" else "tar.gz"}"
        val checksumName = "$archiveName.sha256"
        val base = "https://github.com/outpace-stream/outpace-engine/releases/download/v${release.version}"
        val downloadDir = Files.createDirectories(storage.root.resolve("downloads"))
        val archive = downloadDir.resolve(archiveName)
        val checksum = downloadDir.resolve(checksumName)

        progress("Downloading checksum")
        val checksumBytes = try {
            httpGetBytes("$base/$checksumName")
        } catch (_: IOException) {
            httpGetBytes("$base/SHA256SUMS")
        }
        Files.write(checksum, checksumBytes)
        progress("Downloading engine")
        httpDownload("$base/$archiveName", archive)
        val expected = parseChecksum(Files.readString(checksum), archiveName)
        val actual = sha256(archive)
        if (!actual.equals(expected, ignoreCase = true)) {
            throw IOException("SHA-256 mismatch for $archiveName")
        }

        val staging = Files.createDirectories(storage.root.resolve("engines").resolve(".staging-${release.version}"))
        staging.toFile().deleteRecursively()
        Files.createDirectories(staging)
        val binaryName = if (target.contains("windows")) "outpace.exe" else "outpace"
        val extracted = if (target.contains("windows")) {
            extractZip(archive, binaryName, staging)
        } else {
            extractTarGz(archive, binaryName, staging)
        }
        if (!Files.exists(extracted)) throw IOException("Archive did not contain $binaryName")
        if (!target.contains("windows")) {
            extracted.toFile().setExecutable(true, true)
        }

        val targetDir = storage.root.resolve("engines").resolve(release.version)
        val oldDir = storage.root.resolve("engines").resolve(".previous-${release.version}")
        if (Files.exists(targetDir)) {
            if (Files.exists(oldDir)) oldDir.toFile().deleteRecursively()
            Files.move(targetDir, oldDir)
        }
        try {
            Files.move(staging, targetDir)
        } catch (exception: Exception) {
            if (Files.exists(oldDir) && !Files.exists(targetDir)) Files.move(oldDir, targetDir)
            throw exception
        }
        if (Files.exists(oldDir)) oldDir.toFile().deleteRecursively()
        Files.deleteIfExists(archive)
        Files.deleteIfExists(checksum)
        progress("Installed Outpace Engine ${release.version}")
        return release.version
    }

    fun desktopTarget(): String {
        val os = System.getProperty("os.name").lowercase()
        val arch = System.getProperty("os.arch").lowercase()
        val arm = arch.contains("aarch64") || arch.contains("arm64")
        return when {
            os.contains("mac") -> if (arm) "aarch64-apple-darwin" else "x86_64-apple-darwin"
            os.contains("windows") -> if (arm) "aarch64-pc-windows-msvc" else "x86_64-pc-windows-msvc"
            arm -> "aarch64-unknown-linux-musl"
            arch.contains("x86_64") || arch.contains("amd64") -> "x86_64-unknown-linux-musl"
            else -> throw IOException("Unsupported desktop architecture: $arch")
        }
    }

    private fun extractTarGz(archive: Path, binaryName: String, staging: Path): Path {
        GZIPInputStream(BufferedInputStream(Files.newInputStream(archive))).use { gzip ->
            val input = BufferedInputStream(gzip)
            val header = ByteArray(512)
            while (true) {
                var read = 0
                while (read < header.size) {
                    val n = input.read(header, read, header.size - read)
                    if (n < 0) break
                    read += n
                }
                if (read == 0) break
                if (read < header.size) break
                val name = header.decodeName()
                if (name.isBlank() || name.all { it == '\u0000' }) continue
                val size = parseTarSize(header)
                val isBinary = name.substringAfterLast('/').equals(binaryName, ignoreCase = true)
                if (isBinary) {
                    val out = staging.resolve(binaryName)
                    FileOutputStream(out.toFile()).use { file ->
                        var remaining = size
                        val buffer = ByteArray(8192)
                        while (remaining > 0) {
                            val n = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                            if (n < 0) break
                            file.write(buffer, 0, n)
                            remaining -= n
                        }
                    }
                    val padding = ((512 - (size % 512)) % 512).toInt()
                    repeat(padding) { input.read() }
                    return out
                }
                var remaining = size
                while (remaining > 0) {
                    val n = input.skip(minOf(remaining, 8192L))
                    if (n <= 0) break
                    remaining -= n
                }
                val padding = ((512 - (size % 512)) % 512).toInt()
                repeat(padding) { input.read() }
            }
        }
        return staging.resolve(binaryName)
    }

    internal fun extractZip(archive: Path, binaryName: String, staging: Path): Path {
        ZipInputStream(BufferedInputStream(Files.newInputStream(archive))).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory && zipEntryMatchesBinary(entry.name, binaryName)) {
                    val out = staging.resolve(binaryName)
                    Files.copy(zip, out, java.nio.file.StandardCopyOption.REPLACE_EXISTING)
                    return out
                }
            }
        }
        return staging.resolve(binaryName)
    }

    internal fun zipEntryMatchesBinary(entryName: String, binaryName: String): Boolean =
        entryName.substringAfterLast('/').substringAfterLast('\\').equals(binaryName, ignoreCase = true)

    private fun ByteArray.decodeName(): String =
        String(this, 0, 100, StandardCharsets.UTF_8).trim('\u0000').trim()

    private fun parseTarSize(header: ByteArray): Long {
        val raw = String(header, 124, 12, StandardCharsets.US_ASCII).trim('\u0000', ' ')
        if (raw.isEmpty()) return 0
        return raw.trimEnd { it == ' ' }.toLong(8)
    }

    private fun parseChecksum(text: String, archiveName: String): String {
        text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .firstOrNull { it.contains(archiveName) }
            ?.let { line ->
                val checksum = line.substringBefore(" ").substringBefore('\t').trim()
                if (checksum.matches(Regex("[0-9a-fA-F]{64}"))) return checksum.lowercase()
            }
        throw IOException("No SHA-256 checksum found for $archiveName")
    }

    private fun sha256(path: Path): String {
        val digest = MessageDigest.getInstance("SHA-256")
        Files.newInputStream(path).use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun httpGet(url: String): String =
        String(httpGetBytes(url), StandardCharsets.UTF_8)

    private fun httpGetBytes(url: String): ByteArray {
        val connection = URI(url).toURL().openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", "Outpace-Desktop")
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        val code = connection.responseCode
        val input = if (code in 200..299) connection.inputStream else connection.errorStream
        val bytes = input?.readBytes() ?: ByteArray(0)
        if (code !in 200..299) throw IOException("HTTP $code")
        return bytes
    }

    private fun httpDownload(url: String, destination: Path) {
        val connection = URI(url).toURL().openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.setRequestProperty("User-Agent", "Outpace-Desktop")
        connection.connectTimeout = 15_000
        connection.readTimeout = 60_000
        val code = connection.responseCode
        if (code !in 200..299) throw IOException("HTTP $code")
        Files.newOutputStream(destination).use { output ->
            connection.inputStream.use { input -> input.copyTo(output) }
        }
    }
}
