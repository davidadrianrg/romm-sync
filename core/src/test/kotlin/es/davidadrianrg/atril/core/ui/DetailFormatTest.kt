package es.davidadrianrg.atril.core.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DetailFormatTest {

    @Test
    fun `bytes are formatted compactly and unknown sizes show a dash`() {
        assertEquals("—", DetailFormat.formatBytes(0))
        assertEquals("—", DetailFormat.formatBytes(-5))
        assertEquals("512B", DetailFormat.formatBytes(512))
        assertEquals("1.5 KB", DetailFormat.formatBytes(1536))
        assertEquals("2.0 MB", DetailFormat.formatBytes(2L * 1024 * 1024))
        assertEquals("1.5 GB", DetailFormat.formatBytes((1.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun `server timestamps are trimmed to date and time`() {
        assertEquals("2026-09-25 16:24", DetailFormat.formatServerDate("2026-09-25T16:24:05"))
        assertEquals("2026-09-25 16:24", DetailFormat.formatServerDate("2026-09-25 16:24:05"))
        assertEquals("", DetailFormat.formatServerDate(null))
    }

    @Test
    fun `date time formatting never throws on unknown epochs`() {
        assertEquals("—", DetailFormat.formatDateTime(0))
        assertTrue(DetailFormat.formatDateTime(1_700_000_000_000).isNotBlank())
    }
}
