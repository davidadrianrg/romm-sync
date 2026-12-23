package es.davidadrianrg.atril.data

import android.content.Context
import es.davidadrianrg.atril.data.local.AtrilDatabase
import es.davidadrianrg.atril.data.local.SettingsDataStore
import es.davidadrianrg.atril.data.metadata.MetadataExportManager
import es.davidadrianrg.atril.data.repository.RomRepository
import es.davidadrianrg.atril.data.repository.SettingsRepository
import es.davidadrianrg.atril.data.sync.SaveSyncManager
import es.davidadrianrg.atril.data.update.AppUpdateChecker
import es.davidadrianrg.atril.data.update.ApkInstallHelper
import es.davidadrianrg.atril.download.DownloadManager

/**
 * Manual dependency injection container.
 *
 * Initialized once in [es.davidadrianrg.atril.AtrilApplication.onCreate].
 * All ViewModels receive their dependencies from here via ViewModelFactory.
 *
 * This avoids the annotation-processing complexity of Hilt while keeping
 * a clean, testable architecture.
 */
class AppContainer(private val appContext: Context) {

    private val database: AtrilDatabase = AtrilDatabase.getDatabase(appContext)

    val settingsDataStore = SettingsDataStore(appContext)

    val settingsRepository = SettingsRepository(settingsDataStore)

    /** DAOs expuestos para pantallas que leen directamente de Room (Estantería). */
    val romDao = database.romDao()
    val platformDao = database.platformDao()

    /** Puerto de biblioteca local (adaptador Room). */
    val libraryStore: es.davidadrianrg.atril.core.library.LibraryStore =
        es.davidadrianrg.atril.data.local.RoomLibraryStore(romDao, platformDao)

    val romRepository = RomRepository(
        platformDao = database.platformDao(),
        romDao = database.romDao(),
    )

    val downloadManager = DownloadManager(appContext)

    val saveSyncManager = SaveSyncManager(appContext)

    /** Versionado local de saves (restaurable desde el detalle de juego). */
    val saveBackupManager = es.davidadrianrg.atril.core.sync.SaveBackupManager(
        java.io.File(appContext.filesDir, "save-backups"),
    )

    val saveBackupRestorer = es.davidadrianrg.atril.data.sync.SaveBackupRestorer(
        context = appContext,
        settingsDataStore = settingsDataStore,
        romDao = database.romDao(),
        platformDao = database.platformDao(),
        backupManager = saveBackupManager,
    )

    val metadataExportManager = MetadataExportManager(appContext)

    val appUpdateChecker = AppUpdateChecker()

    val apkInstallHelper = ApkInstallHelper(appContext)

    /**
     * Called when server settings change to refresh the API client.
     */
    fun configureApi(serverUrl: String, apiKey: String) {
        romRepository.configureApi(serverUrl, apiKey)
    }
}
