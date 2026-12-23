package es.davidadrianrg.atril.data.sync

import es.davidadrianrg.atril.data.local.parseEsdeExportEnabled
import es.davidadrianrg.atril.data.local.parseSaveSyncEnabled
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncStartupPolicyTest {

    @Test
    fun `empty settings schedule no sync work at startup`() {
        // DataStore vacío: save_sync_enabled ausente, intervalo 0, vigilancia ausente.
        val saveSyncEnabled = parseSaveSyncEnabled(null)
        val esdeEnabled = parseEsdeExportEnabled(null)
        val intervalMinutes = 0
        val watchEnabled = false

        assertFalse(saveSyncEnabled)
        assertFalse(esdeEnabled)
        assertFalse(
            SyncStartupPolicy.shouldRestorePeriodicSync(saveSyncEnabled, intervalMinutes),
        )
        assertFalse(
            SyncStartupPolicy.shouldRestoreSaveWatch(saveSyncEnabled, watchEnabled),
        )
        assertFalse(
            SyncStartupPolicy.shouldScheduleForegroundFastSync(saveSyncEnabled, intervalMinutes),
        )
    }

    @Test
    fun `enabled sync restores only configured work`() {
        assertTrue(SyncStartupPolicy.shouldRestorePeriodicSync(saveSyncEnabled = true, intervalMinutes = 15))
        assertFalse(SyncStartupPolicy.shouldRestorePeriodicSync(saveSyncEnabled = true, intervalMinutes = 0))
        assertFalse(SyncStartupPolicy.shouldRestorePeriodicSync(saveSyncEnabled = false, intervalMinutes = 15))
        assertTrue(SyncStartupPolicy.shouldRestoreSaveWatch(saveSyncEnabled = true, watchEnabled = true))
        assertFalse(SyncStartupPolicy.shouldRestoreSaveWatch(saveSyncEnabled = false, watchEnabled = true))
        assertTrue(SyncStartupPolicy.shouldScheduleForegroundFastSync(saveSyncEnabled = true, intervalMinutes = 5))
        assertFalse(SyncStartupPolicy.shouldScheduleForegroundFastSync(saveSyncEnabled = false, intervalMinutes = 5))
        assertFalse(SyncStartupPolicy.shouldScheduleForegroundFastSync(saveSyncEnabled = true, intervalMinutes = 15))
    }
}
