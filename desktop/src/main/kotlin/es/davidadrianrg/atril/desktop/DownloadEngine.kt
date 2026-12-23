package es.davidadrianrg.atril.desktop

import es.davidadrianrg.atril.core.download.DownloadHashes
import es.davidadrianrg.atril.core.download.PathMapper
import es.davidadrianrg.atril.core.download.extractZipStreamToDir
import es.davidadrianrg.atril.core.download.streamBodyToDisk
import es.davidadrianrg.atril.core.i18n.tr
import es.davidadrianrg.atril.core.remote.RomMApiService
import es.davidadrianrg.atril.core.remote.dto.RomDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import java.io.File
import kotlinx.coroutines.isActive
import kotlin.coroutines.cancellation.CancellationException

/**
 * Motor de descargas de la app desktop. Replica la lógica del DownloadWorker
 * de Android: fichero único → disco directo con reanudación vía Range;
 * multi-fichero (RomM zipea al vuelo con mod_zip, sin Content-Length) →
 * extracción en streaming con contador de bytes.
 *
 * Cancelación: los streams comprueban el Job de la corrutina llamante en cada
 * reporte de progreso; al cancelar se lanza CancellationException, se cierra
 * la conexión y el fichero parcial queda en disco para reanudar luego.
 */
class DownloadEngine(
    private val api: RomMApiService,
    private val romsRoot: File,
    private val cacheDir: File,
    private val library: DesktopLibrary? = null,
) {

    /** Progreso notificado durante la descarga. total=-1 → indeterminado (zip). */
    data class Progress(val bytesRead: Long, val total: Long, val speedBps: Long)

    data class Result(val message: String, val failed: Boolean = false)

    suspend fun download(
        rom: RomDto,
        onProgress: (Progress) -> Unit = {},
    ): Result = withContext(Dispatchers.IO) {
        val fileName = rom.fileName
        // Carpeta por plataforma (override del usuario) o slug por defecto
        val folderOverride = library?.platform(rom.platformSlug ?: "")?.romsFolderOverride
        val targetDir = if (!folderOverride.isNullOrBlank()) {
            File(romsRoot, folderOverride).also { it.mkdirs() }
        } else {
            PathMapper.getPlatformDir(romsRoot.absolutePath, rom.platformSlug ?: "unknown").also { it.mkdirs() }
        }

        // Fichero objetivo y parcial previo (para reanudar) se calculan ANTES
        // de la petición: el Range depende de lo que ya hay en disco.
        val target = File(targetDir, fileName)
        val existing = if (target.isFile) target.length() else 0L
        val range = if (existing > 0L) "bytes=$existing-" else null

        val response = api.downloadRom(rom.id, fileName, range)
        if (!response.isSuccessful) {
            when (response.code()) {
                416 -> {
                    // Range insatisfiable: el fichero ya está completo en disco.
                    registerInLibrary(rom, target)
                    return@withContext Result(tr("download.done_already_complete", rom.name))
                }
                else -> {
                    response.body()?.close()
                    response.raw().close()
                    return@withContext Result(tr("download.http_error", response.code()), failed = true)
                }
            }
        }
        val body = response.body() ?: return@withContext Result(tr("download.empty_response"))

        val job = coroutineContext[Job]

        // ¿Zip en streaming? (multi-fichero: sin Content-Length)
        val isZipStream = body.contentLength() == -1L
        if (isZipStream) {
            val created = extractZipStreamToDir(body, targetDir) { read, speed ->
                if (job?.isActive == false) throw CancellationException("Descarga cancelada")
                onProgress(Progress(read, -1L, speed))
            }
            registerInLibrary(rom, targetDir)
            return@withContext Result(tr("download.done_extracted", rom.name, created.size))
        }

        // Fichero único — con reanudación: si hay un parcial de una descarga
        // previa (fallida o cancelada) se pide Range y se concatena (206);
        // si el servidor ignora el Range (200) se empieza de cero.
        val resumed = existing > 0L && response.code() == 206
        if (existing > 0L && !resumed && target.isFile) {
            target.delete() // 200 ignorando Range: descartar el parcial
        }
        // En 206 Content-Length es lo que QUEDA, no el total.
        val total = if (resumed) existing + body.contentLength() else body.contentLength()
        val baseBytes = if (resumed) existing else 0L
        streamBodyToDisk(body, target, total, baseBytes, digest = null) { downloaded, _, speed, _ ->
            // La corrutina se cancela desde fuera (Job.cancel) y OkHttp corta
            // la lectura; el parcial queda en disco para reanudar.
            if (job?.isActive == false) throw CancellationException("Descarga cancelada")
            onProgress(Progress(downloaded, total, speed))
        }

        // Verificación de integridad contra el hash del servidor (mismo
        // criterio que Android: algoritmo por longitud hex; desconocida = skip).
        val hashError = verifyHash(rom, target)
        if (hashError != null) {
            target.delete() // corrupto: no dejarlo en la biblioteca
            return@withContext Result(hashError, failed = true)
        }

        registerInLibrary(rom, target)
        return@withContext Result(tr("download.done_path", rom.name, target.absolutePath))
    }

    /**
     * Compara el hash del fichero descargado con el que reporta el servidor
     * (rom.files[0].hash). Devuelve un mensaje de error si NO coincide, o
     * null si está OK o no hay hash verificable.
     */
    private fun verifyHash(rom: RomDto, target: File): String? {
        val expected = rom.files.firstOrNull()?.hash?.takeIf { it.isNotBlank() } ?: return null
        // Algoritmo desconocido → no verificar, no fallar
        val algo = DownloadHashes.detectAlgorithm(expected) ?: return null
        val actual = runCatching { DownloadHashes.computeFileHash(target, algo) }.getOrNull() ?: return null
        return if (!actual.equals(expected, ignoreCase = true)) {
            tr("download.hash_mismatch", expected.take(8), actual.take(8))
        } else {
            null
        }
    }

    private fun registerInLibrary(rom: RomDto, localPath: File) {
        // Android/PC nativos requieren ruta de saves manual juego a juego:
        // se excluyen del sync por defecto (el usuario puede activarlo).
        val manualOnly = setOf("android", "android-games", "pc", "windows", "dos", "msdos")
        library?.upsertRom(
            DesktopLibrary.RomEntry(
                romId = rom.id,
                name = rom.name,
                fileName = rom.fileName,
                platformSlug = rom.platformSlug ?: "unknown",
                localPath = localPath.absolutePath,
                excludedFromSync = (rom.platformSlug ?: "").lowercase() in manualOnly,
            ),
        )
    }
}
