package es.davidrg.rommsync.core.sync

import es.davidrg.rommsync.core.remote.NetworkModule
import es.davidrg.rommsync.core.sync.platform.LocalSave
import es.davidrg.rommsync.core.sync.platform.SaveHandler
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Motor de sync en core: cubre el ciclo negotiate → operaciones → complete
 * con un handler falso y un MockWebServer. Lo específico de plataforma se
 * inyecta por lambdas (rutas, handler, staging, hash store).
 */
class SyncEngineTest {

    private lateinit var server: MockWebServer
    private lateinit var dir: File
    private lateinit var savesDir: File
    private lateinit var cacheDir: File
    private val requests = CopyOnWriteArrayList<String>()

    /** Handler mínimo: un .srm plano por nombre de ROM en savesDir. */
    private class FlatHandler : SaveHandler {
        override suspend fun findSaves(
            romId: Int,
            romFileName: String,
            platformSlug: String,
            savesBasePath: String,
            romLocalPath: String?,
        ): List<LocalSave> {
            val stem = romFileName.substringBeforeLast('.')
            val file = File(savesBasePath, "$stem.srm")
            if (!file.isFile) return emptyList()
            return listOf(
                LocalSave(
                    romId = romId,
                    fileName = file.name,
                    file = file,
                    lastModified = file.lastModified(),
                    sha1 = "sha1-${file.name}",
                ),
            )
        }

        override suspend fun extractDownload(
            tempFile: File,
            romFileName: String,
            platformSlug: String,
            savesBasePath: String,
            targetFileName: String,
        ): Boolean {
            val dest = File(savesBasePath, targetFileName)
            dest.parentFile?.mkdirs()
            tempFile.copyTo(dest, overwrite = true)
            return true
        }

        override suspend fun savesFingerprint(
            romId: Int,
            romFileName: String,
            platformSlug: String,
            savesBasePath: String,
            romLocalPath: String?,
        ): String? = folderFingerprint(File(savesBasePath))
    }

    private class MemoryHashStore : SyncHashStore {
        val synced = mutableMapOf<String, String>()
        val fingerprints = mutableMapOf<Int, String>()
        override fun getFingerprint(romId: Int): String? = fingerprints[romId]
        override fun setFingerprint(romId: Int, fingerprint: String) {
            fingerprints[romId] = fingerprint
        }
        override fun setSyncedHash(romId: Int, fileName: String, hash: String) {
            synced["$romId/$fileName"] = hash
        }
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        dir = Files.createTempDirectory("syncengine").toFile()
        savesDir = File(dir, "saves").apply { mkdirs() }
        cacheDir = File(dir, "cache").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        server.shutdown()
        dir.deleteRecursively()
    }

    private fun engine(
        roms: List<SyncRom>,
        hashStore: SyncHashStore? = null,
        policy: ConflictPolicy = ConflictPolicy.ASK,
    ) = SyncEngine(
        api = NetworkModule.createApiService(server.url("/").toString(), "k"),
        deviceId = "dev-1",
        roms = roms,
        platforms = mapOf("psx" to SyncPlatform("psx")),
        cacheDir = cacheDir,
        resolveBasePath = { _, _, _ -> savesDir.absolutePath },
        handlerFor = { _, _ -> FlatHandler() },
        hashStore = hashStore,
        conflictPolicy = policy,
    )

    private fun respond(negotiateJson: String, downloadBody: String = "SERVER") {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path ?: ""
                requests.add("${request.method} $path")
                return when {
                    path.startsWith("/api/sync/negotiate") ->
                        MockResponse().setBody(negotiateJson).setHeader("Content-Type", "application/json")
                    path.startsWith("/api/saves/") && path.contains("/content") ->
                        MockResponse().setBody(downloadBody)
                    path.startsWith("/api/saves") ->
                        MockResponse().setBody("""{"id":5}""").setHeader("Content-Type", "application/json")
                    path.startsWith("/api/sync/sessions/") ->
                        MockResponse().setBody("{}").setHeader("Content-Type", "application/json")
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }
    }

    @Test
    fun `runSync uploads new saves, downloads server saves and completes the session`() = runBlocking {
        File(savesDir, "Gex.srm").writeBytes("LOCAL".toByteArray())
        respond(
            negotiateJson = """
                {"session_id":42,"operations":[
                  {"action":"upload","rom_id":7,"file_name":"Gex.srm"},
                  {"action":"download","rom_id":8,"file_name":"Crash [2026-11-01_10-00-00].srm","save_id":99,"server_content_hash":"h2"},
                  {"action":"no_op","rom_id":9,"file_name":"Spyro.srm"}
                ]}
            """.trimIndent(),
            downloadBody = "SERVERDATA",
        )
        val store = MemoryHashStore()
        val result = engine(
            roms = listOf(
                SyncRom(7, "Gex", "Gex.bin", "psx"),
                SyncRom(8, "Crash", "Crash.bin", "psx"),
                SyncRom(9, "Spyro", "Spyro.bin", "psx"),
            ),
            hashStore = store,
        ).runSync()

        assertNull(result.error)
        assertEquals(1, result.uploaded)
        assertEquals(1, result.downloaded)
        assertEquals(0, result.conflicts)
        assertEquals("SERVERDATA", File(savesDir, "Crash.srm").readText())
        assertTrue(File(savesDir, "Gex.srm").exists())
        // La sesión se cierra con los contadores reales
        assertTrue(requests.any { it.contains("/api/sync/sessions/42/complete") })
        // El hash local queda sellado tras subir y tras bajar
        assertEquals("sha1-Gex.srm", store.synced["7/Gex.srm"])
        assertEquals("h2", store.synced["8/Crash.srm"])
        // Fingerprints sellados al terminar sin fallos
        assertEquals(3, store.fingerprints.size)
    }

    @Test
    fun `conflict with PREFER_LOCAL uploads and counts as auto-resolved`() = runBlocking {
        File(savesDir, "Gex.srm").writeBytes("LOCAL".toByteArray())
        respond(
            negotiateJson = """
                {"session_id":7,"operations":[
                  {"action":"conflict","rom_id":7,"file_name":"Gex.srm","save_id":11,"reason":"both_changed"}
                ]}
            """.trimIndent(),
        )
        val result = engine(
            roms = listOf(SyncRom(7, "Gex", "Gex.bin", "psx")),
            policy = ConflictPolicy.PREFER_LOCAL,
        ).runSync()

        assertEquals(0, result.conflicts)
        assertEquals(1, result.autoResolvedConflicts)
        assertTrue(requests.any { it.startsWith("POST /api/saves?") })
    }

    @Test
    fun `conflict with ASK is reported and not executed`() = runBlocking {
        File(savesDir, "Gex.srm").writeBytes("LOCAL".toByteArray())
        respond(
            negotiateJson = """
                {"session_id":7,"operations":[
                  {"action":"conflict","rom_id":7,"file_name":"Gex.srm","save_id":11,"reason":"both_changed"}
                ]}
            """.trimIndent(),
        )
        val result = engine(roms = listOf(SyncRom(7, "Gex", "Gex.bin", "psx"))).runSync()

        assertEquals(1, result.conflicts)
        assertEquals(0, result.uploaded)
        val conflict = result.conflictDetails.single()
        assertEquals("Gex.srm", conflict.fileName)
        assertEquals(11, conflict.saveId)
        assertTrue(requests.none { it.startsWith("POST /api/saves") })
    }

    @Test
    fun `scanPending reports uploads, downloads and conflicts without side effects`() = runBlocking {
        File(savesDir, "Gex.srm").writeBytes("LOCAL".toByteArray())
        respond(
            negotiateJson = """
                {"session_id":1,"operations":[
                  {"action":"upload","rom_id":7,"file_name":"Gex.srm"},
                  {"action":"download","rom_id":8,"file_name":"Crash.srm","save_id":99},
                  {"action":"conflict","rom_id":9,"file_name":"Spyro.srm","save_id":12}
                ]}
            """.trimIndent(),
        )
        val report = engine(
            roms = listOf(
                SyncRom(7, "Gex", "Gex.bin", "psx"),
                SyncRom(8, "Crash", "Crash.bin", "psx"),
                SyncRom(9, "Spyro", "Spyro.bin", "psx"),
            ),
        ).scanPending()

        assertNull(report.error)
        assertEquals(listOf("Gex.srm"), report.uploads.map { it.fileName })
        assertEquals(listOf("Crash.srm"), report.downloads.map { it.fileName })
        assertEquals(listOf("Spyro.srm"), report.conflicts.map { it.fileName })
        assertEquals("Spyro", report.conflicts.single().romName)
        assertTrue(requests.none { it.startsWith("POST /api/saves") })
        assertTrue(requests.none { it.contains("/content") })
        assertTrue(requests.none { it.contains("/complete") })
    }

    @Test
    fun `empty library returns no-downloaded-roms message without network`() = runBlocking {
        val result = engine(roms = emptyList()).runSync()
        assertNotNull(result.message)
        assertTrue(requests.isEmpty())
    }
}
