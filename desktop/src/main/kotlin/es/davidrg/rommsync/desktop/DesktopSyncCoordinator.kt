package es.davidrg.rommsync.desktop

import java.net.InetAddress
import es.davidrg.rommsync.core.i18n.tr
import es.davidrg.rommsync.core.remote.NetworkModule
import es.davidrg.rommsync.core.remote.RomMApiService
import es.davidrg.rommsync.core.remote.dto.DeviceRegistrationRequest
import es.davidrg.rommsync.core.sync.ConflictPolicy
import es.davidrg.rommsync.core.sync.SaveBackupManager
import es.davidrg.rommsync.core.sync.SaveStager
import es.davidrg.rommsync.core.sync.SyncEngine
import es.davidrg.rommsync.core.sync.SyncPlatform
import es.davidrg.rommsync.core.sync.SyncRom
import es.davidrg.rommsync.core.sync.platform.SaveHandlerRegistry
import es.davidrg.rommsync.core.sync.restoreSaveBackup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// La lógica de sync vive en core (SyncEngine); estos alias mantienen los
// imports de la UI de escritorio (es.davidrg.rommsync.desktop.SyncResult, ...).
typealias SyncResult = es.davidrg.rommsync.core.sync.SyncResult
typealias FailedOpInfo = es.davidrg.rommsync.core.sync.FailedOpInfo
typealias ConflictInfo = es.davidrg.rommsync.core.sync.ConflictInfo

/**
 * Adaptador de escritorio del motor de sync (core.SyncEngine): resuelve
 * servidor, registro del dispositivo y datos de la biblioteca, y le pasa al
 * motor los enganches de plataforma (rutas de saves por defecto).
 */
class DesktopSyncCoordinator(
    private val config: DesktopConfig,
    private val library: DesktopLibrary,
    private val cacheDir: File,
    private val backupManager: SaveBackupManager? = null,
    private val hashStore: DesktopHashStore? = null,
    private val conflictPolicy: ConflictPolicy = ConflictPolicy.ASK,
) {

    suspend fun runSync(): SyncResult = withContext(Dispatchers.IO) {
        val serverUrl = config.serverUrl
        val apiKey = config.apiKey
        if (serverUrl.isEmpty() || apiKey.isEmpty()) {
            return@withContext SyncResult(error = tr("common.server_not_configured"))
        }
        val api = NetworkModule.createApiService(serverUrl, apiKey)
        val deviceId = ensureDeviceRegistered(api)
            ?: return@withContext SyncResult(error = tr("sync.error.device_registration_detail"))
        engine(api, deviceId).runSync()
    }

    /**
     * Negociación sin efectos: lista qué subidas/bajadas haría un runSync y
     * qué conflictos hay (botón "Comprobar cambios" de la pestaña Saves).
     */
    suspend fun scanPendingSaves(): PendingSavesReport = withContext(Dispatchers.IO) {
        val serverUrl = config.serverUrl
        val apiKey = config.apiKey
        if (serverUrl.isEmpty() || apiKey.isEmpty()) {
            return@withContext PendingSavesReport(error = tr("common.server_not_configured"))
        }
        val api = NetworkModule.createApiService(serverUrl, apiKey)
        val deviceId = ensureDeviceRegistered(api)
            ?: return@withContext PendingSavesReport(error = tr("sync.error.device_registration"))

        val report = engine(api, deviceId).scanPending()
        PendingSavesReport(
            uploads = report.uploads.map { PendingSaveItem(it.romId, it.romName, it.fileName) },
            downloads = report.downloads.map { PendingSaveItem(it.romId, it.romName, it.fileName) },
            conflicts = report.conflicts,
            error = report.error,
        )
    }

    data class PendingSaveItem(
        val romId: Int,
        val romName: String,
        val fileName: String,
    )

    data class PendingSavesReport(
        val uploads: List<PendingSaveItem> = emptyList(),
        val downloads: List<PendingSaveItem> = emptyList(),
        val conflicts: List<ConflictInfo> = emptyList(),
        val error: String? = null,
    )

    suspend fun runConflictResolution(
        romId: Int,
        fileName: String,
        resolution: String,
    ): SyncResult = withContext(Dispatchers.IO) {
        val serverUrl = config.serverUrl
        val apiKey = config.apiKey
        if (serverUrl.isEmpty() || apiKey.isEmpty()) {
            return@withContext SyncResult(error = tr("common.server_not_configured"))
        }
        val api = NetworkModule.createApiService(serverUrl, apiKey)
        val deviceId = ensureDeviceRegistered(api)
            ?: return@withContext SyncResult(error = tr("sync.error.device_registration"))
        engine(api, deviceId).resolveConflict(romId, fileName, resolution)
    }

    /**
     * Restaura una copia de seguridad. Con servidor configurado, el motor
     * respalda antes la copia local, restaura y sube la versión restaurada a
     * RomM; sin servidor (offline) restaura solo en local.
     */
    suspend fun restoreBackup(romId: Int, fileName: String, backupFile: File): Boolean =
        withContext(Dispatchers.IO) {
            val serverUrl = config.serverUrl
            val apiKey = config.apiKey
            if (serverUrl.isNotEmpty() && apiKey.isNotEmpty()) {
                val api = NetworkModule.createApiService(serverUrl, apiKey)
                val deviceId = ensureDeviceRegistered(api)
                if (deviceId != null) {
                    return@withContext engine(api, deviceId).restoreBackup(romId, fileName, backupFile).isSuccess
                }
            }
            val rom = roms().find { it.romId == romId } ?: return@withContext false
            val cfg = platforms()[rom.platformSlug]
            restoreSaveBackup(
                rom = rom,
                config = cfg,
                fileName = fileName,
                backupFile = backupFile,
                retroArchBase = "",
                resolveBasePath = ::resolveSavesBasePath,
                handlerFor = { r, pc -> SaveHandlerRegistry.getHandler(r.platformSlug, pc?.emulatorId) },
                stager = SaveStager.Identity,
            )
        }

    // ── Enganches de plataforma ──────────────────────────────────────────

    private fun engine(api: RomMApiService, deviceId: String): SyncEngine =
        SyncEngine(
            api = api,
            deviceId = deviceId,
            roms = roms(),
            platforms = platforms(),
            cacheDir = cacheDir,
            resolveBasePath = ::resolveSavesBasePath,
            handlerFor = { rom, cfg ->
                SaveHandlerRegistry.getHandler(rom.platformSlug, cfg?.emulatorId)
            },
            retroArchBase = "",
            stager = SaveStager.Identity,
            hashStore = hashStore,
            backupManager = backupManager,
            conflictPolicy = conflictPolicy,
            backupsKept = config.backupsKept,
            log = { println(it) },
            warn = { msg, t -> println(if (t != null) "$msg: ${t.message}" else msg) },
        )

    private fun roms(): List<SyncRom> =
        library.roms().map { rom ->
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
        library.roms().map { it.platformSlug }.distinct().associateWith { slug ->
            val p = library.platform(slug)
            SyncPlatform(slug, p.emulatorId, p.savesPathOverride)
        }

    private fun resolveSavesBasePath(
        rom: SyncRom,
        config: SyncPlatform?,
        retroArchBase: String,
    ): String {
        rom.savesPathOverride?.takeIf { it.isNotBlank() }?.let { return it }
        config?.savesPathOverride?.takeIf { it.isNotBlank() }?.let { return it }
        return SaveHandlerRegistry.getDefaultSavesPath(
            emulatorId = config?.emulatorId
                ?: SaveHandlerRegistry.getDefaultEmulator(rom.platformSlug).id,
            platformSlug = rom.platformSlug,
            retroArchBase = retroArchBase,
        )
    }

    private suspend fun ensureDeviceRegistered(api: RomMApiService): String? {
        val cached = config.deviceId
        if (!cached.isNullOrBlank()) return cached

        return try {
            val response = api.registerDevice(
                DeviceRegistrationRequest(
                    name = "RomM Sync Desktop",
                    platform = "linux",
                    hostname = runCatching { InetAddress.getLocalHost().hostName }.getOrDefault("desktop"),
                ),
            )
            config.deviceId = response.deviceId
            response.deviceId
        } catch (e: retrofit2.HttpException) {
            println("Error: " + e.message)
            null
        } catch (e: Exception) {
            println("Error: " + e.message)
            null
        }
    }
}
