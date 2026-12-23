package es.davidadrianrg.atril.data.sync

import android.content.Context
import android.os.Build
import android.util.Log
import es.davidadrianrg.atril.core.i18n.tr
import es.davidadrianrg.atril.core.remote.NetworkModule
import es.davidadrianrg.atril.core.remote.RomMApiService
import es.davidadrianrg.atril.core.remote.dto.DeviceRegistrationRequest
import es.davidadrianrg.atril.core.sync.ConflictPolicy
import es.davidadrianrg.atril.core.sync.SaveBackupManager
import es.davidadrianrg.atril.core.sync.SaveStager
import es.davidadrianrg.atril.core.sync.StagedPath
import es.davidadrianrg.atril.core.sync.SyncEngine
import es.davidadrianrg.atril.core.sync.SyncPlatform
import es.davidadrianrg.atril.core.sync.SyncRom
import es.davidadrianrg.atril.core.sync.platform.SaveHandlerRegistry
import es.davidadrianrg.atril.core.sync.restoreSaveBackup
import es.davidadrianrg.atril.data.local.SettingsDataStore
import es.davidadrianrg.atril.data.local.dao.RomDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// La lógica de sync vive en core (SyncEngine); estos alias mantienen los
// imports de la UI (es.davidadrianrg.atril.data.sync.SyncResult, ...) intactos.
typealias SyncResult = es.davidadrianrg.atril.core.sync.SyncResult
typealias FailedOpInfo = es.davidadrianrg.atril.core.sync.FailedOpInfo
typealias ConflictInfo = es.davidadrianrg.atril.core.sync.ConflictInfo

/**
 * Adaptador Android del motor de sync (core.SyncEngine): resuelve servidor,
 * registro del dispositivo y datos locales (Room) y le pasa al motor los
 * enganches específicos de la plataforma (rutas Android + staging root/SAF).
 */
class SyncCoordinator(
    private val settingsDataStore: SettingsDataStore,
    private val romDao: RomDao,
    private val platformDao: es.davidadrianrg.atril.data.local.dao.PlatformDao,
    private val cacheDir: File,
    private val syncedHashStore: SyncedHashStore? = null,
    private val backupManager: SaveBackupManager? = null,
    private val conflictPolicy: ConflictPolicy = ConflictPolicy.ASK,
    private val appContext: Context,
) {

    /** Staging de rutas restringidas con la caché de esta corrida. */
    private inner class AndroidStager : SaveStager {
        private val stagedPaths = mutableMapOf<String, StagedPath>()

        override fun stage(basePath: String): String =
            stagedPaths.getOrPut(basePath) {
                SavePathAccess.stage(basePath, File(cacheDir, "save_stage"), appContext)
            }.dir.path

        override fun commit(basePath: String) {
            stagedPaths[basePath]?.let { SavePathAccess.commit(it, appContext) }
        }

        override fun cleanup() {
            stagedPaths.values.forEach { SavePathAccess.cleanup(it, appContext) }
            stagedPaths.clear()
        }

        override fun isUsable(path: String): Boolean =
            SavePathAccess.isUsable(path, appContext)
    }

    suspend fun runSync(): SyncResult = withContext(Dispatchers.IO) {
        val serverUrl = settingsDataStore.getServerUrlBlocking()
        val apiKey = settingsDataStore.getApiKeyBlocking()
        if (serverUrl.isEmpty() || apiKey.isEmpty()) {
            return@withContext SyncResult(error = tr("common.server_not_configured"))
        }
        val retroArchBase = settingsDataStore.getRetroArchBasePathBlocking()
        val api = NetworkModule.createApiService(serverUrl, apiKey)
        val deviceId = ensureDeviceRegistered(api)
            ?: return@withContext SyncResult(error = tr("sync.error.device_registration_detail"))
        engine(api, deviceId, retroArchBase).runSync()
    }

    suspend fun runConflictResolution(
        romId: Int,
        fileName: String,
        resolution: String,
    ): SyncResult = withContext(Dispatchers.IO) {
        val serverUrl = settingsDataStore.getServerUrlBlocking()
        val apiKey = settingsDataStore.getApiKeyBlocking()
        if (serverUrl.isEmpty() || apiKey.isEmpty()) {
            return@withContext SyncResult(error = tr("common.server_not_configured"))
        }
        val retroArchBase = settingsDataStore.getRetroArchBasePathBlocking()
        val api = NetworkModule.createApiService(serverUrl, apiKey)
        val deviceId = ensureDeviceRegistered(api)
            ?: return@withContext SyncResult(error = tr("sync.error.device_registration"))
        engine(api, deviceId, retroArchBase).resolveConflict(romId, fileName, resolution)
    }

    /**
     * Restaura una copia de seguridad. Con servidor configurado, el motor
     * respalda antes la copia local, restaura y sube la versión restaurada a
     * RomM; sin servidor (offline) restaura solo en local.
     */
    suspend fun restoreBackup(romId: Int, fileName: String, backupFile: File): Boolean =
        withContext(Dispatchers.IO) {
            val serverUrl = settingsDataStore.getServerUrlBlocking()
            val apiKey = settingsDataStore.getApiKeyBlocking()
            if (serverUrl.isNotEmpty() && apiKey.isNotEmpty()) {
                val api = NetworkModule.createApiService(serverUrl, apiKey)
                val deviceId = ensureDeviceRegistered(api)
                if (deviceId != null) {
                    val retroArchBase = settingsDataStore.getRetroArchBasePathBlocking()
                    return@withContext engine(api, deviceId, retroArchBase)
                        .restoreBackup(romId, fileName, backupFile).isSuccess
                }
            }
            val rom = roms().find { it.romId == romId } ?: return@withContext false
            val config = platforms()[rom.platformSlug]
            restoreSaveBackup(
                rom = rom,
                config = config,
                fileName = fileName,
                backupFile = backupFile,
                retroArchBase = settingsDataStore.getRetroArchBasePathBlocking(),
                resolveBasePath = ::resolveSavesBasePath,
                handlerFor = { r, cfg -> SaveHandlerRegistry.getHandler(r.platformSlug, cfg?.emulatorId) },
                stager = AndroidStager(),
            )
        }

    // ── Enganches de plataforma ──────────────────────────────────────────

    private fun engine(api: RomMApiService, deviceId: String, retroArchBase: String): SyncEngine =
        SyncEngine(
            api = api,
            deviceId = deviceId,
            roms = roms(),
            platforms = platforms(),
            cacheDir = cacheDir,
            resolveBasePath = ::resolveSavesBasePath,
            handlerFor = { rom, config ->
                SaveHandlerRegistry.getHandler(rom.platformSlug, config?.emulatorId)
            },
            retroArchBase = retroArchBase,
            stager = AndroidStager(),
            hashStore = syncedHashStore,
            backupManager = backupManager,
            conflictPolicy = conflictPolicy,
            backupsKept = settingsDataStore.getBackupKeptBlocking(),
            log = { Log.d(TAG, it) },
            warn = { msg, t -> if (t != null) Log.w(TAG, msg, t) else Log.w(TAG, msg) },
        )

    private fun roms(): List<SyncRom> =
        romDao.getAllDownloadedRomsBlocking().map { rom ->
            SyncRom(
                romId = rom.romId,
                name = rom.name,
                fileName = rom.fileName,
                platformSlug = rom.platformSlug,
                localPath = rom.localPath,
                savesPathOverride = rom.savesPathOverride,
                excludedFromSync = rom.excludedFromSync,
            )
        }

    private fun platforms(): Map<String, SyncPlatform> =
        platformDao.getAllPlatformsBlocking().associate { p ->
            p.slug to SyncPlatform(p.slug, p.emulatorId, p.savesPathOverride)
        }

    private fun resolveSavesBasePath(
        rom: SyncRom,
        config: SyncPlatform?,
        retroArchBase: String,
    ): String {
        rom.savesPathOverride?.takeIf { it.isNotBlank() }?.let { return it }
        config?.savesPathOverride?.takeIf { it.isNotBlank() }?.let { return it }
        val emulatorId = config?.emulatorId
            ?: SaveHandlerRegistry.getDefaultEmulator(rom.platformSlug).id
        // Varias rutas candidatas por emulador (paquetes alternativos, layouts
        // por core, retroarch.cfg): elegir la que existe y tiene contenido.
        return AndroidSavePathResolver.resolveDefault(
            emulatorId = emulatorId,
            platformSlug = rom.platformSlug,
            retroArchBase = retroArchBase,
            context = appContext,
        )
    }

    private suspend fun ensureDeviceRegistered(api: RomMApiService): String? {
        val cached = settingsDataStore.getSyncDeviceIdStringBlocking()
        if (!cached.isNullOrBlank()) return cached

        return try {
            val response = api.registerDevice(
                DeviceRegistrationRequest(
                    name = "${Build.MANUFACTURER} ${Build.MODEL}",
                    platform = "android",
                    hostname = Build.DEVICE,
                ),
            )
            settingsDataStore.setSyncDeviceIdString(response.deviceId)
            response.deviceId
        } catch (e: retrofit2.HttpException) {
            Log.e(TAG, "Device registration HTTP ${e.code()}: ${e.message()}", e)
            null
        } catch (e: Exception) {
            Log.e(TAG, "Device registration failed", e)
            null
        }
    }

    companion object {
        private const val TAG = "SyncCoordinator"
    }
}
