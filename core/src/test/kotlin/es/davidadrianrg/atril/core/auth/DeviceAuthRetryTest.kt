package es.davidadrianrg.atril.core.auth

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * El login QR debe sobrevivir a un arranque lento de RomM (disco mecánico):
 * un 503/504 de la puerta de enlace seguido de un OK no puede mostrarse como
 * "servidor caído".
 */
class DeviceAuthRetryTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun okBody() = """
        {"device_code":"dev-1","user_code":"ABCD","verification_path_complete":"/device",
         "expires_in":600,"interval":2}
    """.trimIndent()

    private fun request() = DeviceAuthRequest(
        clientDeviceIdentifier = "test-device",
        name = "test",
        platform = "android",
        clientVersion = "0.9.2",
    )

    @Test
    fun `init retries once after a gateway timeout`() = runTest {
        server.enqueue(MockResponse().setResponseCode(504))
        server.enqueue(MockResponse().setBody(okBody()).setHeader("Content-Type", "application/json"))

        val client = DeviceAuthClient(server.url("/").toString(), retryDelayMs = 0)
        val result = client.init(request())

        assertTrue(result.isSuccess)
        assertEquals("dev-1", result.getOrThrow().deviceCode)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `init does not retry client errors`() = runTest {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"detail":"nope"}"""))

        val client = DeviceAuthClient(server.url("/").toString(), retryDelayMs = 0)
        val result = client.init(request())

        assertTrue(result.isFailure)
        assertEquals(DeviceAuthError.UNAUTHORIZED, (result.exceptionOrNull() as DeviceAuthException).kind)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `init gives up after two server errors`() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        server.enqueue(MockResponse().setResponseCode(503))

        val client = DeviceAuthClient(server.url("/").toString(), retryDelayMs = 0)
        val result = client.init(request())

        assertTrue(result.isFailure)
        assertEquals(2, server.requestCount)
    }
}
