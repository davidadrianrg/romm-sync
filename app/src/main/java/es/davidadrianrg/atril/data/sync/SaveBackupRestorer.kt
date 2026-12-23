package es.davidadrianrg.atril.data.sync

import android.content.Context
import es.davidadrianrg.atril.core.sync.SaveBackupManager
import es.davidadrianrg.atril.data.local.SettingsDataStore
import es.davidadrianrg.atril.data.local.dao.PlatformDao
import es.davidadrianrg.atril.data.local.dao.RomDao
import java.io.File

/**
 * Fachada para la UI del historial de copias de seguridad de saves: lista
 * las versiones de un ROM y las restaura reutilizando la lógica del
 * [SyncCoordinator] (resolución de handler + extractDownload).
 */
class SaveBackupRestorer(
    private val context: Context,
    private val settingsDataStore: SettingsDataStore,
    private val romDao: RomDao,
    private val platformDao: PlatformDao,
    val backupManager: SaveBackupManager,
) {

    fun versions(romId: Int): List<SaveBackupManager.BackupVersion> =
        backupManager.versions(romId)

    suspend fun restore(romId: Int, fileName: String, backupFile: File): Boolean {
        backupManager.keepPerFile = settingsDataStore.getBackupKeptBlocking()
        return SyncCoordinator(
            settingsDataStore = settingsDataStore,
            romDao = romDao,
            platformDao = platformDao,
            cacheDir = File(context.cacheDir, "restore"),
            backupManager = backupManager,
            appContext = context,
        ).restoreBackup(romId, fileName, backupFile)
    }
}
