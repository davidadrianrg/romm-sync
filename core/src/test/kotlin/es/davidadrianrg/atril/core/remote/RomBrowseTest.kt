package es.davidadrianrg.atril.core.remote

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

class RomBrowseTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer().also { it.start() }
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `romListParams builds the RomM query and skips blank filters`() {
        val params = RomBrowse.romListParams(
            platformId = 7,
            limit = 50,
            offset = 100,
            search = "  mario ",
            genre = " ",
            region = "EUR",
        )
        assertEquals("7", params["platform_ids"])
        assertEquals("50", params["limit"])
        assertEquals("100", params["offset"])
        assertEquals("name", params["order_by"])
        assertEquals("asc", params["order_dir"])
        assertEquals("mario", params["search_term"])
        assertNull(params["genre"])
        assertEquals("EUR", params["region"])

        val noOrder = RomBrowse.romListParams(platformId = 1, limit = 10, offset = 0, orderByName = false)
        assertNull(noOrder["order_by"])
        assertNull(noOrder["order_dir"])
    }

    @Test
    fun `resolveMediaUrl prefers absolute url and composes relative paths`() {
        assertEquals("https://cdn/x.png", RomBrowse.resolveMediaUrl("https://cdn/x.png", "/p.png", "https://srv"))
        assertEquals("https://srv/p.png", RomBrowse.resolveMediaUrl(null, "/p.png", "https://srv/"))
        assertEquals("https://srv/p.png", RomBrowse.resolveMediaUrl(" ", "p.png", "https://srv"))
        assertNull(RomBrowse.resolveMediaUrl(null, "/p.png", ""))
        assertNull(RomBrowse.resolveMediaUrl(null, null, "https://srv"))
    }

    @Test
    fun `fetchAllRoms paginates until a short page`() = runBlocking {
        server.enqueue(
            MockResponse().setBody("""{"items":[{"id":1,"name":"A","fs_name":"A.gba","platform_id":5},{"id":2,"name":"B","fs_name":"B.gba","platform_id":5}]}""")
                .setHeader("Content-Type", "application/json"),
        )
        server.enqueue(
            MockResponse().setBody("""{"items":[{"id":3,"name":"C","fs_name":"C.gba","platform_id":5}]}""")
                .setHeader("Content-Type", "application/json"),
        )
        val api = NetworkModule.createApiService(server.url("/").toString(), "k")
        val paths = CopyOnWriteArrayList<String>()
        val roms = RomBrowse.fetchAllRoms(api, platformId = 5, pageSize = 2, orderByName = false)

        assertEquals(listOf(1, 2, 3), roms.map { it.id })
        val r1 = server.takeRequest()
        val r2 = server.takeRequest()
        paths += r1.path!!
        paths += r2.path!!
        assertTrue(paths[0].contains("platform_ids=5"))
        assertTrue(paths[0].contains("limit=2"))
        assertTrue(paths[0].contains("offset=0"))
        assertTrue(paths[0].contains("order_by=name") == false)
        assertTrue(paths[1].contains("offset=2"))
    }
}
