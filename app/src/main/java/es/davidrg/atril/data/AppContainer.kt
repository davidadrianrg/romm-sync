package es.davidrg.atril.data

import android.content.Context
import es.davidrg.atril.data.local.AtrilDatabase
import es.davidrg.atril.data.local.SettingsDataStore
import es.davidrg.atril.data.metadata.MetadataExportManager
import es.davidrg.atril.data.repository.RomRepository
import es.davidrg.atril.data.repository.SettingsRepository
import es.davidrg.atril.data.sync.SaveSyncManager
import es.davidrg.atril.data.update.AppUpdateChecker
import es.davidrg.atril.data.update.ApkInstallHelper
import es.davidrg.atril.download.DownloadManager

/**
 * Manual dependency injection container.
 *
 * Initialized once in [es.davidrg.atril.AtrilApplication.onCreate].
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
    val libraryStore: es.davidrg.atril.core.library.LibraryStore =
        es.davidrg.atril.data.local.RoomLibraryStore(romDao, platformDao)

    val romRepository = RomRepository(
        platformDao = database.platformDao(),
        romDao = database.romDao(),
    )

    val downloadManager = DownloadManager(appContext)

    val saveSyncManager = SaveSyncManager(appContext)

    /** Versionado local de saves (restaurable desde el detalle de juego). */
    val saveBackupManager = es.davidrg.atril.core.sync.SaveBackupManager(
        java.io.File(appContext.filesDir, "save-backups"),
    )

    val saveBackupRestorer = es.davidrg.atril.data.sync.SaveBackupRestorer(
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
