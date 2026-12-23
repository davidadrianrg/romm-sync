package es.davidadrianrg.atril.core.sync

import es.davidadrianrg.atril.core.remote.NetworkModule
import es.davidadrianrg.atril.core.sync.platform.LocalSave
import es.davidadrianrg.atril.core.sync.platform.SaveHandler
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * La subida manda `content_hash` = MD5 del blob realmente subido (el zip que
 * prepara el handler para saves de directorio, no el fichero original):
 * RomM lo guarda como baseline del device y sin él cada negotiate marcaría
 * falsos conflictos.
 */
class UploadContentHashTest {

    private lateinit var server: MockWebServer
    private lateinit var dir: File

    private class PreparedHandler(private val prepared: File) : SaveHandler {
        override suspend fun findSaves(
            romId: Int,
            romFileName: String,
            platformSlug: String,
            savesBasePath: String,
            romLocalPath: String?,
        ): List<LocalSave> {
            val src = File(savesBasePath, "game_gc_saves.zip")
            if (!src.isFile) return emptyList()
            return listOf(LocalSave(romId, src.name, src, src.lastModified(), "sha1"))
        }

        override suspend fun prepareForUpload(save: LocalSave): File = prepared

        override suspend fun extractDownload(
            tempFile: File,
            romFileName: String,
            platformSlug: String,
            savesBasePath: String,
            targetFileName: String,
        ): Boolean = true
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        dir = Files.createTempDirectory("uploadhash").toFile()
    }

    @After
    fun tearDown() {
        server.shutdown()
        dir.deleteRecursively()
    }

    @Test
    fun `upload sends the md5 of the prepared blob, not the original file`() = runBlocking {
        val saves = File(dir, "saves").apply { mkdirs() }
        val original = File(saves, "game_gc_saves.zip").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
        val prepared = File(dir, "prepared_blob.zip").apply { writeBytes(ByteArray(2048) { 9 }) }
        server.enqueue(
            MockResponse().setBody("""{"session_id":1,"operations":[{"action":"upload","rom_id":7,"file_name":"game_gc_saves.zip"}]}""")
                .setHeader("Content-Type", "application/json"),
        )
        server.enqueue(MockResponse().setBody("""{"id":2}""").setHeader("Content-Type", "application/json"))
        server.enqueue(MockResponse().setBody("{}").setHeader("Content-Type", "application/json"))

        val engine = SyncEngine(
            api = NetworkModule.createApiService(server.url("/").toString(), "k"),
            deviceId = "dev-1",
            roms = listOf(SyncRom(7, "F-Zero GX", "F-Zero GX.rvz", "gc")),
            platforms = mapOf("gc" to SyncPlatform("gc")),
            cacheDir = dir,
            resolveBasePath = { _, _, _ -> saves.absolutePath },
            handlerFor = { _, _ -> PreparedHandler(prepared) },
        )
        val result = engine.runSync()

        assertEquals(1, result.uploaded)
        server.takeRequest() // negotiate
        val upload = server.takeRequest()
        assertEquals("/api/saves", upload.path!!.substringBefore('?'))
        assertEquals(SaveHashes.md5(prepared), upload.requestUrl!!.queryParameter("content_hash"))
        assertTrue(upload.requestUrl!!.queryParameter("content_hash") != SaveHashes.md5(original))
        assertEquals("default", upload.requestUrl!!.queryParameter("slot"))
    }
}
