package es.davidadrianrg.atril.data.local

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Defaults de las funciones opcionales: con DataStore vacío (clave ausente)
 * tanto la exportación a ES-DE como el sync de partidas quedan desactivados.
 */
class SettingsDefaultsTest {

    @Test
    fun `save sync defaults to disabled when key is absent`() {
        assertFalse(parseSaveSyncEnabled(null))
    }

    @Test
    fun `save sync honours stored values`() {
        assertTrue(parseSaveSyncEnabled("true"))
        assertFalse(parseSaveSyncEnabled("false"))
    }

    @Test
    fun `esde export defaults to disabled when key is absent`() {
        assertFalse(parseEsdeExportEnabled(null))
    }

    @Test
    fun `esde export honours stored values`() {
        assertTrue(parseEsdeExportEnabled(true))
        assertFalse(parseEsdeExportEnabled(false))
    }
}
