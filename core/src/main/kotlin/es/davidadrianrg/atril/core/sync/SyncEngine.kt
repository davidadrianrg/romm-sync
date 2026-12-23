package es.davidadrianrg.atril.core.sync

import es.davidadrianrg.atril.core.i18n.tr
import es.davidadrianrg.atril.core.remote.RomMApiService
import es.davidadrianrg.atril.core.remote.dto.ClientSaveState
import es.davidadrianrg.atril.core.remote.dto.NegotiateRequest
import es.davidadrianrg.atril.core.remote.dto.SessionCompleteRequest
import es.davidadrianrg.atril.core.remote.dto.SyncOperation
import es.davidadrianrg.atril.core.sync.platform.LocalSave
import es.davidadrianrg.atril.core.sync.platform.SaveHandler
import kotlinx.coroutines.CancellationException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Un ROM descargado, en la forma mínima que necesita el motor de sync.
 * Cada plataforma mapea su entidad/estructura propia a este tipo.
 */
data class SyncRom(
    val romId: Int,
    val name: String,
    val fileName: String,
    val platformSlug: String,
    val localPath: String? = null,
    val savesPathOverride: String? = null,
    val excludedFromSync: Boolean = false,
)

/** Configuración de plataforma relevante para el sync. */
data class SyncPlatform(
    val slug: String,
    val emulatorId: String? = null,
    val savesPathOverride: String? = null,
)

/**
 * Staging de rutas de saves restringidas. En escritorio es identidad; en
 * Android envuelve root/SAF/managed (ver SavePathAccess) para poder trabajar
 * con la API File aunque el fichero real no sea legible directamente.
 */
interface SaveStager {
    /** Devuelve una ruta base usable por los handlers para [basePath]. */
    fun stage(basePath: String): String
    /** Vuelca los cambios del directorio staged a su ubicación real. */
    fun commit(basePath: String)
    /** Borra copias temporales de toda la corrida. */
    fun cleanup()
    /** true si la ruta es utilizable (File, root o concesión SAF vigente). */
    fun isUsable(path: String): Boolean

    /** Sin staging: la ruta se usa tal cual. */
    object Identity : SaveStager {
        override fun stage(basePath: String): String = basePath
        override fun commit(basePath: String) {}
        override fun cleanup() {}
        override fun isUsable(path: String): Boolean = true
    }
}

/**
 * Persistencia mínima de estado de sync (hashes sincronizados y fingerprints
 * de escaneo). Android usa SharedPreferences; escritorio un .properties.
 */
interface SyncHashStore {
    fun getFingerprint(romId: Int): String?
    fun setFingerprint(romId: Int, fingerprint: String)
    fun setSyncedHash(romId: Int, fileName: String, hash: String)
}

/**
 * Orquestación única del ciclo de sincronización de saves con RomM:
 * 1. Escanea los saves locales de los ROMs descargados (atajo por fingerprint).
 * 2. Negocia con el servidor (subir / bajar / conflictos / no_op).
 * 3. Ejecuta las operaciones (con backup local antes de sobrescribir).
 * 4. Cierra la sesión y sella los fingerprints de los ROMs sin fallos.
 *
 * Lo específico de plataforma entra por lambdas e interfaces: resolver la
 * ruta base de saves, handler por ROM, staging y almacén de hashes.
 */
class SyncEngine(
    private val api: RomMApiService,
    private val deviceId: String,
    private val roms: List<SyncRom>,
    private val platforms: Map<String, SyncPlatform>,
    private val cacheDir: File,
    private val resolveBasePath: (SyncRom, SyncPlatform?, String) -> String,
    private val handlerFor: (SyncRom, SyncPlatform?) -> SaveHandler,
    private val retroArchBase: String = "",
    private val stager: SaveStager = SaveStager.Identity,
    private val hashStore: SyncHashStore? = null,
    private val backupManager: SaveBackupManager? = null,
    private val conflictPolicy: ConflictPolicy = ConflictPolicy.ASK,
    private val backupsKept: Int? = null,
    private val log: (String) -> Unit = {},
    private val warn: (String, Throwable?) -> Unit = { _, _ -> },
) {

    init {
        // La retención de copias es configuración de usuario; el motor la
        // aplica al manager antes de cualquier backup/prune de la corrida.
        if (backupsKept != null && backupManager != null) {
            backupManager.keepPerFile = backupsKept
        }
    }

    private fun basePath(rom: SyncRom, config: SyncPlatform?): String =
        stager.stage(resolveBasePath(rom, config, retroArchBase))

    private fun romName(romId: Int): String =
        roms.find { it.romId == romId }?.name ?: tr("sync.unknown_rom", romId)

    /**
     * Busca el save local por el nombre que manda el servidor, aceptando
     * también su nombre canónico sin la etiqueta de versión (slot) que RomM
     * añade en el negotiate ("Gex [2026-11-04_20-10-29].srm" → "Gex.srm").
     */
    private fun findLocalSave(saves: List<LocalSave>?, fileName: String): LocalSave? {
        if (saves == null) return null
        val canonical = SaveNames.stripVersionTag(fileName)
        return saves.find { it.fileName == fileName } ?: saves.find { it.fileName == canonical }
    }

    // ── Sync completo ────────────────────────────────────────────────────

    suspend fun runSync(): SyncResult {
        val downloadedRoms = roms.filterNot { it.excludedFromSync }
        if (roms.isEmpty()) return SyncResult(message = tr("sync.no_downloaded_roms"))
        if (downloadedRoms.isEmpty()) return SyncResult(message = tr("sync.all_excluded"))

        val localSavesMap = mutableMapOf<Int, List<LocalSave>>()
        val handlerByRom = mutableMapOf<Int, SaveHandler>()
        val pathWarnings = mutableListOf<String>()

        for (rom in downloadedRoms) {
            val config = platforms[rom.platformSlug]
            val handler = handlerFor(rom, config)
            handlerByRom[rom.romId] = handler

            val rawBasePath = resolveBasePath(rom, config, retroArchBase)
            val effectiveBasePath = stager.stage(rawBasePath)

            // Una ruta configurada (por juego o por plataforma) que no se puede
            // leer haría que el handler devolviera 0 saves en silencio: el sync
            // diría "Todo sincronizado" sin pista alguna. Avisar explícitamente.
            val explicitOverride = !rom.savesPathOverride.isNullOrBlank() ||
                config?.savesPathOverride?.isNotBlank() == true
            if (explicitOverride && !stager.isUsable(effectiveBasePath) &&
                pathWarnings.size < MAX_PATH_WARNINGS
            ) {
                warn("Ruta de saves configurada ilegible: '${rom.name}' → $effectiveBasePath", null)
                pathWarnings.add("${rom.name}: $effectiveBasePath")
            }

            // ── Atajo por fingerprint: si los saves no cambiaron desde el
            // último sync, saltarse el zipeo+hash completo de este ROM. ──
            val cachedFp = hashStore?.getFingerprint(rom.romId)
            if (cachedFp != null) {
                val currentFp = handler.savesFingerprint(
                    romId = rom.romId,
                    romFileName = rom.fileName,
                    platformSlug = rom.platformSlug,
                    savesBasePath = effectiveBasePath,
                    romLocalPath = rom.localPath,
                )
                if (currentFp != null && currentFp == cachedFp) {
                    log("Skipping unchanged saves for '${rom.name}' (fingerprint hit)")
                    continue
                }
            }

            val saves = handler.findSaves(
                romId = rom.romId,
                romFileName = rom.fileName,
                platformSlug = rom.platformSlug,
                savesBasePath = effectiveBasePath,
                romLocalPath = rom.localPath,
            )
            if (saves.isNotEmpty()) localSavesMap[rom.romId] = saves
        }

        // Negociar con la API real de RomM
        val negotiateRequest = NegotiateRequest(
            deviceId = deviceId,
            saves = buildClientSaves(localSavesMap),
        )
        val negotiateResponse = try {
            api.negotiateSync(negotiateRequest)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            warn("Negotiate failed", e)
            return SyncResult(error = tr("sync.error.negotiation", e.message))
        }

        var completed = 0
        var failed = 0
        var uploadedCount = 0
        var downloadedCount = 0
        var autoResolvedConflicts = 0
        val failedRomIds = mutableSetOf<Int>()
        val failures = mutableListOf<FailedOpInfo>()
        val conflicts = mutableListOf<SyncOperation>()

        try {
            for (op in negotiateResponse.operations) {
                when (op.action) {
                    "upload" -> {
                        val save = findLocalSave(localSavesMap[op.romId], op.fileName)
                        val handler = handlerByRom[op.romId]
                        if (save != null && handler != null) {
                            if (executeUpload(save, op.romId, handler)) {
                                completed++
                                uploadedCount++
                                hashStore?.setSyncedHash(op.romId, save.fileName, save.sha1)
                            } else {
                                failed++
                                failedRomIds.add(op.romId)
                                failures.add(
                                    FailedOpInfo(
                                        romId = op.romId,
                                        romName = romName(op.romId),
                                        fileName = op.fileName,
                                        action = tr("sync.failed.action.upload"),
                                        reason = tr("sync.failed.upload_failed"),
                                    ),
                                )
                            }
                        } else {
                            failed++
                            failedRomIds.add(op.romId)
                            failures.add(
                                FailedOpInfo(
                                    romId = op.romId,
                                    romName = romName(op.romId),
                                    fileName = op.fileName,
                                    action = tr("sync.failed.action.upload"),
                                    reason = tr("sync.failed.save_missing"),
                                ),
                            )
                        }
                    }
                    "download" -> {
                        val rom = downloadedRoms.find { it.romId == op.romId }
                        val handler = handlerByRom[op.romId]
                        val opSaveId = op.saveId
                        if (rom != null && opSaveId != null && handler != null) {
                            val config = platforms[rom.platformSlug]
                            val rawBasePath = resolveBasePath(rom, config, retroArchBase)
                            val effectiveBasePath = stager.stage(rawBasePath)
                            // El servidor etiqueta las versiones con slot; el fichero
                            // local debe conservar el nombre canónico del emulador.
                            val localFileName = SaveNames.stripVersionTag(op.fileName)
                            backupLocalSave(op.romId, localFileName, localSavesMap[op.romId], handler)
                            val ok = executeDownload(
                                saveId = opSaveId,
                                rom = rom,
                                fileName = op.fileName,
                                savesBasePath = effectiveBasePath,
                                handler = handler,
                            )
                            if (ok) {
                                completed++
                                downloadedCount++
                                stager.commit(rawBasePath)
                                // Tras un download exitoso, el hash local es el del servidor
                                op.serverContentHash?.let { hash ->
                                    hashStore?.setSyncedHash(op.romId, localFileName, hash)
                                }
                            } else {
                                failed++
                                failedRomIds.add(op.romId)
                                failures.add(
                                    FailedOpInfo(
                                        romId = op.romId,
                                        romName = romName(op.romId),
                                        fileName = op.fileName,
                                        action = tr("sync.failed.action.download"),
                                        reason = tr("sync.failed.download_failed"),
                                    ),
                                )
                            }
                        } else {
                            failed++
                            failedRomIds.add(op.romId)
                            failures.add(
                                FailedOpInfo(
                                    romId = op.romId,
                                    romName = romName(op.romId),
                                    fileName = op.fileName,
                                    action = tr("sync.failed.action.download"),
                                    reason = tr("sync.failed.rom_not_downloaded"),
                                ),
                            )
                        }
                    }
                    "conflict" -> {
                        // Política automática si el usuario no quiere decidir uno a uno
                        val handler = handlerByRom[op.romId]
                        val rom = downloadedRoms.find { it.romId == op.romId }
                        val localSave = findLocalSave(localSavesMap[op.romId], op.fileName)
                        val canonicalName = SaveNames.stripVersionTag(op.fileName)
                        val localWins: Boolean? = when (conflictPolicy) {
                            ConflictPolicy.PREFER_LOCAL -> true
                            ConflictPolicy.PREFER_SERVER -> false
                            ConflictPolicy.PREFER_NEWEST -> {
                                val localTs = localSave?.lastModified
                                val serverTs = parseIso8601(op.serverUpdatedAt)
                                if (localTs != null && serverTs != null) localTs >= serverTs else null
                            }
                            ConflictPolicy.ASK -> null
                        }
                        var autoUploaded = false
                        var autoDownloaded = false
                        if (localWins == true) {
                            if (localSave != null && handler != null) {
                                // Respaldo de la copia del servidor antes de sobrescribirla
                                op.saveId?.let { backupRemoteSave(it, op.romId, canonicalName) }
                                if (executeUpload(localSave, op.romId, handler)) {
                                    hashStore?.setSyncedHash(op.romId, localSave.fileName, localSave.sha1)
                                    autoUploaded = true
                                }
                            }
                        } else if (localWins == false) {
                            val saveId = op.saveId
                            if (rom != null && handler != null && saveId != null) {
                                val config = platforms[rom.platformSlug]
                                val rawBase = resolveBasePath(rom, config, retroArchBase)
                                val base = stager.stage(rawBase)
                                backupLocalSave(op.romId, canonicalName, localSavesMap[op.romId], handler)
                                if (executeDownload(saveId, rom, op.fileName, base, handler)) {
                                    stager.commit(rawBase)
                                    op.serverContentHash?.let { hash ->
                                        hashStore?.setSyncedHash(op.romId, canonicalName, hash)
                                    }
                                    autoDownloaded = true
                                }
                            }
                        }
                        if (autoUploaded || autoDownloaded) {
                            completed++
                            autoResolvedConflicts++
                            if (autoUploaded) uploadedCount++ else downloadedCount++
                        } else {
                            // ASK, o una política automática a la que le faltó el
                            // dato/fichero para decidir: queda como conflicto visible.
                            conflicts.add(op)
                            warn(
                                "Conflicto sin resolver (${conflictPolicy.id}): ${op.fileName} para rom ${op.romId}: ${op.reason}",
                                null,
                            )
                        }
                    }
                    "no_op" -> {
                        // Ya sincronizado: registrar hash local para que el preview sepa
                        val save = localSavesMap[op.romId]?.find { it.fileName == op.fileName }
                        if (save != null) {
                            hashStore?.setSyncedHash(op.romId, save.fileName, save.sha1)
                        }
                    }
                }
            }

            // Cerrar sesión
            try {
                api.completeSession(
                    sessionId = negotiateResponse.sessionId,
                    request = SessionCompleteRequest(
                        operationsCompleted = completed,
                        operationsFailed = failed,
                    ),
                )
            } catch (e: Exception) {
                warn("Failed to complete session", e)
            }

            // Sellar fingerprints de los ROMs cuyo sync terminó sin fallos:
            // en el próximo ciclo, si el save no cambió, se saltará el zipeo.
            for (rom in downloadedRoms) {
                if (failed == 0 || rom.romId !in failedRomIds) {
                    val handler = handlerByRom[rom.romId] ?: continue
                    val config = platforms[rom.platformSlug]
                    val effectiveBasePath = basePath(rom, config)
                    val fp = handler.savesFingerprint(
                        romId = rom.romId,
                        romFileName = rom.fileName,
                        platformSlug = rom.platformSlug,
                        savesBasePath = effectiveBasePath,
                        romLocalPath = rom.localPath,
                    )
                    if (fp != null) hashStore?.setFingerprint(rom.romId, fp)
                }
            }
        } finally {
            stager.cleanup()
        }

        return SyncResult(
            // Transferencias realmente completadas (incluye conflictos
            // resueltos automáticamente: subidos o bajados de verdad).
            uploaded = uploadedCount,
            downloaded = downloadedCount,
            conflicts = conflicts.size,
            autoResolvedConflicts = autoResolvedConflicts,
            conflictDetails = conflicts.map { op ->
                ConflictInfo(
                    romId = op.romId,
                    romName = romName(op.romId),
                    fileName = op.fileName,
                    serverUpdatedAt = op.serverUpdatedAt,
                    reason = op.reason,
                    saveId = op.saveId,
                )
            },
            failedDetails = failures,
            message = buildResultMessage(completed, failed, conflicts.size, pathWarnings),
            // Señales explícitas para la UI: el estado no debe deducirse
            // leyendo el texto del mensaje (que es traducible).
            allSynced = completed == 0 && failed == 0 &&
                conflicts.isEmpty() && pathWarnings.isEmpty(),
            hasWarnings = pathWarnings.isNotEmpty(),
        )
    }

    // ── Comprobar cambios pendientes (sin efectos) ───────────────────────

    /**
     * Negociación sin efectos: lista qué subidas/bajadas haría un runSync y
     * qué conflictos hay (botón "Comprobar cambios").
     */
    suspend fun scanPending(): PendingSavesReport {
        val downloadedRoms = roms.filterNot { it.excludedFromSync }
        if (downloadedRoms.isEmpty()) return PendingSavesReport()

        val localSavesMap = mutableMapOf<Int, List<LocalSave>>()
        for (rom in downloadedRoms) {
            val config = platforms[rom.platformSlug]
            val handler = handlerFor(rom, config)
            val effectiveBasePath = basePath(rom, config)
            val saves = handler.findSaves(
                romId = rom.romId,
                romFileName = rom.fileName,
                platformSlug = rom.platformSlug,
                savesBasePath = effectiveBasePath,
                romLocalPath = rom.localPath,
            )
            if (saves.isNotEmpty()) localSavesMap[rom.romId] = saves
        }

        val negotiateResponse = try {
            api.negotiateSync(
                NegotiateRequest(deviceId = deviceId, saves = buildClientSaves(localSavesMap)),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return PendingSavesReport(error = tr("sync.error.negotiation", e.message))
        } finally {
            stager.cleanup()
        }

        return PendingSavesReport(
            uploads = negotiateResponse.operations
                .filter { it.action == "upload" }
                .map { PendingSaveItem(it.romId, romName(it.romId), it.fileName) },
            downloads = negotiateResponse.operations
                .filter { it.action == "download" }
                .map { PendingSaveItem(it.romId, romName(it.romId), it.fileName) },
            conflicts = negotiateResponse.operations
                .filter { it.action == "conflict" }
                .map {
                    ConflictInfo(
                        romId = it.romId,
                        romName = romName(it.romId),
                        fileName = it.fileName,
                        serverUpdatedAt = it.serverUpdatedAt,
                        reason = it.reason,
                        saveId = it.saveId,
                    )
                },
        )
    }

    // ── Resolución manual de conflictos ──────────────────────────────────

    /**
     * Resuelve un conflicto pendiente forzando la dirección elegida por el
     * usuario:
     * - "local": sube la versión local con overwrite (gana este dispositivo).
     * - "server": negocia para obtener el saveId y descarga la versión del
     *   servidor sobrescribiendo la local.
     */
    suspend fun resolveConflict(
        romId: Int,
        fileName: String,
        resolution: String,
    ): SyncResult {
        val rom = roms.find { it.romId == romId }
            ?: return SyncResult(error = tr("sync.error.rom_not_downloaded", romId))
        val config = platforms[rom.platformSlug]
        val handler = handlerFor(rom, config)
        val rawBasePath = resolveBasePath(rom, config, retroArchBase)
        val effectiveBasePath = stager.stage(rawBasePath)

        try {
            return when (resolution) {
                "local" -> {
                    val saves = handler.findSaves(
                        romId = rom.romId,
                        romFileName = rom.fileName,
                        platformSlug = rom.platformSlug,
                        savesBasePath = effectiveBasePath,
                        romLocalPath = rom.localPath,
                    )
                    val save = findLocalSave(saves, fileName)
                        ?: return SyncResult(error = tr("sync.error.local_save_not_found", fileName))

                    // Respaldo de la copia del servidor antes de sobrescribirla
                    // (best-effort: si no se puede listar, se sube igualmente).
                    findServerSaveId(rom, handler, effectiveBasePath)?.let { saveId ->
                        backupRemoteSave(saveId, rom.romId, SaveNames.stripVersionTag(fileName))
                    }

                    if (executeUpload(save, rom.romId, handler)) {
                        hashStore?.setSyncedHash(rom.romId, save.fileName, save.sha1)
                        SyncResult(uploaded = 1, message = tr("sync.conflict.local_uploaded", fileName))
                    } else {
                        SyncResult(error = tr("sync.error.upload_failed", fileName))
                    }
                }
                "server" -> {
                    // Negociar para descubrir el saveId del servidor para este save
                    val localSaves = handler.findSaves(
                        romId = rom.romId,
                        romFileName = rom.fileName,
                        platformSlug = rom.platformSlug,
                        savesBasePath = effectiveBasePath,
                        romLocalPath = rom.localPath,
                    )
                    val negotiateResponse = try {
                        api.negotiateSync(
                            NegotiateRequest(
                                deviceId = deviceId,
                                saves = buildClientSaves(mapOf(rom.romId to localSaves)),
                            ),
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        return SyncResult(error = tr("sync.error.negotiation", e.message))
                    }

                    val op = negotiateResponse.operations.find {
                        it.romId == rom.romId && it.fileName == fileName
                    } ?: return SyncResult(error = tr("sync.error.no_server_operation", fileName))

                    val saveId = op.saveId
                        ?: return SyncResult(error = tr("sync.error.no_save_id", fileName))

                    // Respaldo de la copia local antes de sobrescribirla (nombre
                    // canónico: el op.fileName del servidor puede llevar la
                    // etiqueta de versión del slot).
                    val canonicalName = SaveNames.stripVersionTag(fileName)
                    backupLocalSave(rom.romId, canonicalName, localSaves, handler)

                    if (executeDownload(saveId, rom, fileName, effectiveBasePath, handler)) {
                        stager.commit(rawBasePath)
                        op.serverContentHash?.let { hash ->
                            hashStore?.setSyncedHash(rom.romId, fileName, hash)
                        }
                        try {
                            api.completeSession(
                                sessionId = negotiateResponse.sessionId,
                                request = SessionCompleteRequest(operationsCompleted = 1),
                            )
                        } catch (_: Exception) {
                        }
                        SyncResult(downloaded = 1, message = tr("sync.conflict.server_restored", fileName))
                    } else {
                        SyncResult(error = tr("sync.error.download_failed", fileName))
                    }
                }
                else -> SyncResult(error = tr("sync.error.unknown_resolution", resolution))
            }
        } finally {
            stager.cleanup()
        }
    }

    // ── Restauración de copias de seguridad ──────────────────────────────

    /**
     * Restaura una copia de seguridad sobre la ubicación del save:
     * 1. Respalda la copia local actual (no se pierde lo que había).
     * 2. Extrae el blob en su sitio con handler.extractDownload.
     * 3. Sube la copia restaurada a RomM para que sea la versión en uso en el
     *    resto de dispositivos (si falla, la restauración local se mantiene).
     */
    suspend fun restoreBackup(romId: Int, fileName: String, backupFile: File): SyncResult {
        val rom = roms.find { it.romId == romId }
            ?: return SyncResult(error = tr("sync.error.rom_not_downloaded", romId))
        val config = platforms[rom.platformSlug]
        val handler = handlerFor(rom, config)
        val rawBase = resolveBasePath(rom, config, retroArchBase)
        val canonicalName = SaveNames.stripVersionTag(fileName)
        try {
            val base = stager.stage(rawBase)
            // 1. Respaldo de la copia actual antes de sustituirla
            val current = findLocalSave(
                handler.findSaves(rom.romId, rom.fileName, rom.platformSlug, base, rom.localPath),
                canonicalName,
            )
            val manager = backupManager
            if (current != null && manager != null) {
                runCatching { manager.backup(rom.romId, current.fileName, handler.prepareForUpload(current)) }
            }
            // 2. Restaurar el blob
            val ok = runCatching {
                handler.extractDownload(
                    tempFile = backupFile,
                    romFileName = rom.fileName,
                    platformSlug = rom.platformSlug,
                    savesBasePath = base,
                    targetFileName = canonicalName,
                )
            }.getOrDefault(false)
            if (!ok) return SyncResult(error = tr("sync.backup.restore_failed", canonicalName))
            stager.commit(rawBase)

            // 3. Subir la copia restaurada (staging fresco tras el commit)
            stager.cleanup()
            val freshBase = stager.stage(rawBase)
            val restored = findLocalSave(
                handler.findSaves(rom.romId, rom.fileName, rom.platformSlug, freshBase, rom.localPath),
                canonicalName,
            )
            val uploaded = if (restored != null && executeUpload(restored, rom.romId, handler)) {
                hashStore?.setSyncedHash(rom.romId, restored.fileName, restored.sha1)
                true
            } else {
                false
            }
            return if (uploaded) {
                SyncResult(uploaded = 1, downloaded = 1, message = tr("sync.backup.restored_uploaded", canonicalName))
            } else {
                SyncResult(
                    downloaded = 1,
                    message = tr("sync.backup.restored_local_only", canonicalName),
                    hasWarnings = true,
                )
            }
        } finally {
            stager.cleanup()
        }
    }

    // ── Internos ─────────────────────────────────────────────────────────

    private fun buildClientSaves(localSavesMap: Map<Int, List<LocalSave>>): List<ClientSaveState> {
        val clientSaves = mutableListOf<ClientSaveState>()
        for ((romId, saves) in localSavesMap) {
            for (save in saves) {
                clientSaves.add(
                    ClientSaveState(
                        romId = romId,
                        fileName = save.fileName,
                        slot = SyncSlots.DEFAULT,
                        contentHash = save.sha1,
                        updatedAt = formatIso8601(save.lastModified),
                        fileSizeBytes = save.file.length().toInt(),
                    ),
                )
            }
        }
        return clientSaves
    }

    /**
     * Guarda una copia de seguridad de la copia local de un save justo antes
     * de que una descarga del servidor la sobrescriba (blob preparado por el
     * handler, restaurable vía extractDownload).
     */
    private suspend fun backupLocalSave(
        romId: Int,
        fileName: String,
        saves: List<LocalSave>?,
        handler: SaveHandler,
    ) {
        val manager = backupManager ?: return
        val local = saves?.find { it.fileName == fileName } ?: return
        runCatching { manager.backup(romId, fileName, handler.prepareForUpload(local)) }
    }

    /**
     * Guarda una copia de la versión que hay en el servidor (saveId) antes de
     * que una subida la sobrescriba (resolución de conflictos), con origen
     * "romm" para distinguirla en el historial. Best-effort: un fallo aquí
     * no bloquea la subida, solo se registra.
     */
    private suspend fun backupRemoteSave(saveId: Int, romId: Int, fileName: String) {
        val manager = backupManager ?: return
        val temp = File(cacheDir, "sync_rbak_${romId}_${System.nanoTime()}")
        try {
            val body = api.downloadSave(saveId, deviceId)
            FileOutputStream(temp).use { out ->
                body.byteStream().use { input -> input.copyTo(out) }
            }
            manager.backup(romId, fileName, temp, SaveBackupManager.ORIGIN_ROMM)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            warn("No se pudo respaldar la copia del servidor de $fileName", e)
        } finally {
            temp.delete()
        }
    }

    /**
     * Negocia en modo lectura para localizar el saveId de la copia del
     * servidor de un save (necesario para respaldarla antes de un upload
     * manual). Cierra la sesión sin operaciones. null si no hay forma de
     * obtenerlo.
     */
    private suspend fun findServerSaveId(
        rom: SyncRom,
        handler: SaveHandler,
        savesBasePath: String,
    ): Int? {
        return try {
            val saves = handler.findSaves(
                romId = rom.romId,
                romFileName = rom.fileName,
                platformSlug = rom.platformSlug,
                savesBasePath = savesBasePath,
                romLocalPath = rom.localPath,
            )
            val response = api.negotiateSync(
                NegotiateRequest(
                    deviceId = deviceId,
                    saves = buildClientSaves(mapOf(rom.romId to saves)),
                ),
            )
            try {
                api.completeSession(
                    sessionId = response.sessionId,
                    request = SessionCompleteRequest(operationsCompleted = 0),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
            response.operations.firstOrNull {
                it.romId == rom.romId && it.saveId != null &&
                    (it.action == "conflict" || it.action == "download")
            }?.saveId
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            warn("No se pudo consultar la copia del servidor de ${rom.name}", e)
            null
        }
    }

    private suspend fun executeUpload(
        save: LocalSave,
        romId: Int,
        handler: SaveHandler,
    ): Boolean {
        return try {
            val fileToUpload = handler.prepareForUpload(save)
            // MD5 del blob que se sube (no siempre es save.file: varios
            // handlers preparan un zip). RomM lo guarda como baseline del
            // device; sin él el siguiente negotiate ve «cambió el cliente».
            val clientHash = SaveHashes.md5(fileToUpload)
            val requestFile = fileToUpload.asRequestBody("application/octet-stream".toMediaType())
            val filePart = MultipartBody.Part.createFormData("saveFile", save.fileName, requestFile)
            api.uploadSave(
                file = filePart,
                romId = romId,
                deviceId = deviceId,
                slot = SyncSlots.DEFAULT,
                overwrite = true,
                contentHash = clientHash,
            )
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            warn("Upload failed for ${save.fileName}", e)
            false
        }
    }

    private suspend fun executeDownload(
        saveId: Int,
        rom: SyncRom,
        fileName: String,
        savesBasePath: String,
        handler: SaveHandler,
    ): Boolean {
        return try {
            val responseBody = api.downloadSave(saveId, deviceId)
            val tempFile = File(cacheDir, "sync_dl_${rom.romId}_$fileName")
            FileOutputStream(tempFile).use { out ->
                responseBody.byteStream().use { input ->
                    input.copyTo(out)
                }
            }

            val ok = handler.extractDownload(
                tempFile = tempFile,
                romFileName = rom.fileName,
                platformSlug = rom.platformSlug,
                savesBasePath = savesBasePath,
                targetFileName = SaveNames.stripVersionTag(fileName),
            )
            tempFile.delete()
            ok
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            warn("Download failed for $fileName (rom ${rom.romId})", e)
            false
        }
    }

    private fun buildResultMessage(
        completed: Int,
        failed: Int,
        conflicts: Int,
        pathWarnings: List<String> = emptyList(),
    ): String {
        val parts = mutableListOf<String>()
        if (completed > 0) parts.add(tr("sync.result.completed", completed))
        if (failed > 0) parts.add(tr("sync.result.failed", failed))
        if (conflicts > 0) parts.add(tr("sync.result.conflicts", conflicts))
        if (pathWarnings.isNotEmpty()) {
            val shown = pathWarnings.take(3).joinToString(", ") +
                if (pathWarnings.size > 3) {
                    " " + tr("android.sync.result.more_paths", pathWarnings.size - 3)
                } else {
                    ""
                }
            parts.add(tr("android.sync.result.path_warnings", pathWarnings.size, shown))
        }
        return if (parts.isEmpty()) tr("sync.result.all_synced") else parts.joinToString(" · ")
    }

    companion object {
        /** Tope de rutas ilegibles detalladas en el mensaje de resultado. */
        private const val MAX_PATH_WARNINGS = 10

        fun formatIso8601(millis: Long): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            return sdf.format(Date(millis))
        }

        /**
         * Parsea timestamps ISO-8601 de RomM: con/sin fracciones de segundo,
         * con Z u offset, separados por T o espacio, o solo fecha.
         * Devuelve epoch millis o null si no se puede interpretar.
         */
        fun parseIso8601(value: String?): Long? {
            val raw = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val normalized = raw.replace(' ', 'T')
            return runCatching { java.time.Instant.parse(normalized).toEpochMilli() }.getOrNull()
                ?: runCatching { java.time.OffsetDateTime.parse(normalized).toInstant().toEpochMilli() }.getOrNull()
                ?: runCatching {
                    java.time.LocalDateTime.parse(normalized)
                        .toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                }.getOrNull()
                ?: runCatching {
                    java.time.LocalDate.parse(normalized)
                        .atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                }.getOrNull()
        }
    }
}

/** Resultado de un ciclo de sync, listo para la UI. */
data class SyncResult(
    val uploaded: Int = 0,
    val downloaded: Int = 0,
    val conflicts: Int = 0,
    val autoResolvedConflicts: Int = 0,
    val conflictDetails: List<ConflictInfo> = emptyList(),
    val failedDetails: List<FailedOpInfo> = emptyList(),
    val message: String? = null,
    val error: String? = null,
    /** No hubo nada que hacer (ni subidas, ni bajadas, ni fallos ni avisos). */
    val allSynced: Boolean = false,
    /** El resultado trae avisos (p. ej. rutas de saves configuradas ilegibles). */
    val hasWarnings: Boolean = false,
) {
    val isSuccess: Boolean get() = error == null
}

/** Detalle de una operación de sync que falló, para mostrar en la UI. */
data class FailedOpInfo(
    val romId: Int,
    val romName: String,
    val fileName: String,
    val action: String,
    val reason: String,
)

/**
 * Detalle de un conflicto detectado durante la negociación: la copia local
 * y la del servidor difieren y ambas son más recientes que la última
 * sincronización conocida.
 */
data class ConflictInfo(
    val romId: Int,
    val romName: String,
    val fileName: String,
    val serverUpdatedAt: String?,
    val reason: String?,
    val saveId: Int?,
)

/** Elemento de la lista de cambios pendientes (subida o bajada). */
data class PendingSaveItem(
    val romId: Int,
    val romName: String,
    val fileName: String,
)

/** Informe de "Comprobar cambios": qué haría un sync, sin ejecutarlo. */
data class PendingSavesReport(
    val uploads: List<PendingSaveItem> = emptyList(),
    val downloads: List<PendingSaveItem> = emptyList(),
    val conflicts: List<ConflictInfo> = emptyList(),
    val error: String? = null,
)

/**
 * Restaura una copia de seguridad sobre la ubicación del save. El blob
 * vuelve a pasar por extractDownload del handler, así que sirve para saves
 * de fichero y de directorio. No necesita API (funciona sin conexión).
 */
suspend fun restoreSaveBackup(
    rom: SyncRom,
    config: SyncPlatform?,
    fileName: String,
    backupFile: File,
    retroArchBase: String,
    resolveBasePath: (SyncRom, SyncPlatform?, String) -> String,
    handlerFor: (SyncRom, SyncPlatform?) -> SaveHandler,
    stager: SaveStager,
): Boolean {
    val handler = handlerFor(rom, config)
    val rawBase = resolveBasePath(rom, config, retroArchBase)
    val staged = stager.stage(rawBase)
    val ok = runCatching {
        handler.extractDownload(
            tempFile = backupFile,
            romFileName = rom.fileName,
            platformSlug = rom.platformSlug,
            savesBasePath = staged,
            targetFileName = SaveNames.stripVersionTag(fileName),
        )
    }.getOrDefault(false)
    if (ok) stager.commit(rawBase)
    stager.cleanup()
    return ok
}
