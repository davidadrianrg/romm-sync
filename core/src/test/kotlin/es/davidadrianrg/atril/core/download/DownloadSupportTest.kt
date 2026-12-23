package es.davidadrianrg.atril.core.download

import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class DownloadSupportTest {

    private fun tempDir(): File = Files.createTempDirectory("dlsupport").toFile()

    @Test
    fun `streamBodyToDisk writes file, reports 100 percent progress and supports resume`() = runBlocking<Unit> {
        val dir = tempDir()
        val target = File(dir, "Game.bin")
        val payload = ByteArray(150_000) { (it % 251).toByte() }

        // Descarga desde cero
        val seen = mutableListOf<Int>()
        streamBodyToDisk(
            body = payload.toResponseBody("application/octet-stream".toMediaType()),
            targetFile = target,
            totalBytes = payload.size.toLong(),
            offset = 0L,
        ) { downloaded, _, _, percent ->
            assertTrue(downloaded <= payload.size.toLong())
            seen.add(percent)
        }
        assertEquals(payload.size.toLong(), target.length())
        assertEquals(100, seen.last())

        // Reanudación: 50_000 bytes ya en disco, llega el resto con offset
        target.writeBytes(payload.copyOfRange(0, 50_000))
        var finalDownloaded = 0L
        streamBodyToDisk(
            body = payload.copyOfRange(50_000, payload.size)
                .toResponseBody("application/octet-stream".toMediaType()),
            targetFile = target,
            totalBytes = payload.size.toLong(),
            offset = 50_000L,
        ) { downloaded, total, _, percent ->
            finalDownloaded = downloaded
            assertEquals(payload.size.toLong(), total)
            if (percent == 100) assertEquals(payload.size.toLong(), downloaded)
        }
        assertEquals(payload.size.toLong(), finalDownloaded)
        assertTrue(payload.contentEquals(target.readBytes()))
        dir.deleteRecursively()
    }

    @Test
    fun `streamBodyToDisk feeds incremental digest with the bytes written`() = runBlocking<Unit> {
        val dir = tempDir()
        val target = File(dir, "Incremental.bin")
        val payload = ByteArray(70_000) { (it % 13).toByte() }
        val md = MessageDigest.getInstance("MD5")
        streamBodyToDisk(
            body = payload.toResponseBody(),
            targetFile = target,
            totalBytes = payload.size.toLong(),
            offset = 0L,
            digest = md,
        ) { _, _, _, _ -> }

        val incremental = DownloadHashes.hex(md.digest())
        val expected = DownloadHashes.computeFileHash(target, "MD5")
        assertEquals(expected, incremental)
        assertTrue(DownloadHashes.verifyFile(target, expected) == true)
        dir.deleteRecursively()
    }

    @Test
    fun `hashes detect algorithm by length and reject mismatches`() {
        assertEquals("MD5", DownloadHashes.detectAlgorithm("a".repeat(32)))
        assertEquals("SHA-1", DownloadHashes.detectAlgorithm("a".repeat(40)))
        assertEquals("SHA-256", DownloadHashes.detectAlgorithm("a".repeat(64)))
        assertNull(DownloadHashes.detectAlgorithm("abc"))

        val dir = tempDir()
        val f = File(dir, "rom.bin").apply { writeText("hola") }
        val md5 = DownloadHashes.computeFileHash(f, "MD5")
        assertEquals(32, md5.length)
        assertTrue(DownloadHashes.verifyFile(f, md5.uppercase()) == true)
        assertFalse(DownloadHashes.verifyFile(f, "0".repeat(32)) == true)
        assertNull(DownloadHashes.verifyFile(f, "zzzz")) // desconocido: no verificable
        dir.deleteRecursively()
    }

    @Test
    fun `extractZipStreamToDir extracts entries and skips path traversal`() = runBlocking<Unit> {
        val dir = tempDir()
        val zipBytes = ByteArrayOutputStream().also { out ->
            ZipOutputStream(out).use { z ->
                z.putNextEntry(ZipEntry("game.cue")); z.write("CUE".toByteArray()); z.closeEntry()
                z.putNextEntry(ZipEntry("disc/track1.bin")); z.write(ByteArray(3000) { 7 }); z.closeEntry()
                z.putNextEntry(ZipEntry("../evil.txt")); z.write("nope".toByteArray()); z.closeEntry()
            }
        }.toByteArray()

        val created = extractZipStreamToDir(
            body = zipBytes.toResponseBody(),
            targetDir = dir,
        ) { _, _ -> }

        assertEquals(2, created.size)
        assertEquals("CUE", File(dir, "game.cue").readText())
        assertEquals(3000L, File(dir, "disc/track1.bin").length())
        assertFalse(File(dir.parentFile, "evil.txt").exists())
        assertNotNull(created.find { it.name == "track1.bin" })
        dir.deleteRecursively()
    }
}
