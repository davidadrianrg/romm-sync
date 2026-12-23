package es.davidadrianrg.atril.core.download

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import okhttp3.ResponseBody
import java.io.File
import java.io.FileOutputStream
import java.io.FilterInputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Mecánica de descarga compartida por Android (DownloadWorker) y escritorio
 * (DownloadEngine): escritura a disco con progreso, extracción mod_zip en
 * streaming y verificación de integridad. Antes estaba duplicada en los dos
 * módulos con pequeñas divergencias.
 */

/** Algoritmo y cálculo de hashes de integridad de ROMs (MD5/SHA-1/SHA-256). */
object DownloadHashes {

    /** Detecta el algoritmo por la longitud del hash en hex. RomM usa MD5 o SHA-1. */
    fun detectAlgorithm(hash: String): String? = when (hash.length) {
        32 -> "MD5"
        40 -> "SHA-1"
        64 -> "SHA-256"
        else -> null
    }

    /** Hash del fichero completo con el algoritmo dado, en hex minúsculas. */
    fun computeFileHash(file: File, algorithm: String, bufferSize: Int = 64 * 1024): String {
        val digest = MessageDigest.getInstance(algorithm)
        file.inputStream().use { input ->
            val buf = ByteArray(bufferSize)
            while (true) {
                val read = input.read(buf)
                if (read < 0) break
                digest.update(buf, 0, read)
            }
        }
        return hex(digest.digest())
    }

    /** Hex minúsculas de un array de bytes. */
    fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }

    /**
     * Compara el hash del fichero con [expectedHash]. Devuelve true/false si se
     * pudo verificar, o null si el formato del hash es desconocido (no verificar
     * y no fallar).
     */
    fun verifyFile(file: File, expectedHash: String): Boolean? {
        val algo = detectAlgorithm(expectedHash) ?: return null
        val actual = runCatching { computeFileHash(file, algo) }.getOrNull() ?: return null
        return actual.equals(expectedHash, ignoreCase = true)
    }
}

/**
 * InputStream que cuenta bytes leídos y notifica progreso con velocidad EMA
 * (suavizado ~2s para que el número no oscile con las ráfagas de TCP y los
 * ciclos de writeback de disco).
 */
class CountingInputStream(
    private val delegate: InputStream,
    /** Bytes ya en disco (reanudación): el contador arranca desde aquí. */
    private val baseBytes: Long,
    private val onReport: (bytesRead: Long, speed: Long) -> Unit,
) : FilterInputStream(delegate) {

    private var count = baseBytes
    private var emaBps = 0.0
    private var lastReport = baseBytes
    private var lastReportAt = System.currentTimeMillis()

    override fun read(): Int {
        val b = delegate.read()
        if (b >= 0) tally(1)
        return b
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        val n = delegate.read(b, off, len)
        if (n > 0) tally(n.toLong())
        return n
    }

    private fun tally(n: Long) {
        count += n
        val now = System.currentTimeMillis()
        val elapsed = now - lastReportAt
        if (elapsed >= 500) {
            val windowBps = (count - lastReport) * 1000.0 / elapsed
            emaBps = if (emaBps == 0.0) windowBps else emaBps * 0.75 + windowBps * 0.25
            lastReport = count
            lastReportAt = now
            onReport(count, emaBps.toLong())
        }
    }
}

/**
 * Vuelca un response body a disco reportando progreso por byte.
 *
 * - [offset] > 0 (reanudación 206): abre el fichero en modo append y suma el
 *   offset al contador de progreso.
 * - El progreso se notifica cada 1 % o cada 500 ms (barra fluida y velocidad
 *   estable sin saturar la UI), con velocidad EMA.
 * - [digest] opcional se alimenta con los mismos bytes escritos (hash
 *   incremental: sin relectura del fichero al 100 %).
 * - fsync al terminar: sin él una caída tras el 100 % puede dejar un fichero
 *   truncado.
 * - En fallo el fichero parcial SIEMPRE se conserva para reanudar después.
 *
 * @return bytes recibidos en esta transferencia (sin contar el offset).
 */
suspend fun streamBodyToDisk(
    body: ResponseBody,
    targetFile: File,
    totalBytes: Long,
    offset: Long,
    digest: MessageDigest? = null,
    onProgress: suspend (downloadedBytes: Long, totalBytes: Long, speedBps: Long, percent: Int) -> Unit,
): Long {
    var input: InputStream? = null
    var output: FileOutputStream? = null
    try {
        input = body.byteStream()
        output = FileOutputStream(targetFile, offset > 0L)
        // 256 KB: ROMs de varios GB con lecturas SD lentas; 64 KB obligaba a
        // syscalls excesivas y limitaba el throughput en transfers largos.
        val buffer = ByteArray(256 * 1024)
        var bytesDownloaded = 0L
        var lastReportedProgress = -1
        var lastReportTime = System.currentTimeMillis()
        var lastReportBytes = 0L
        var speedBps = 0L

        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            output.write(buffer, 0, read)
            if (digest != null) digest.update(buffer, 0, read)
            bytesDownloaded += read.toLong()

            val now = System.currentTimeMillis()
            if (totalBytes > 0L) {
                val progress = (((offset + bytesDownloaded) * 100 / totalBytes)).toInt()
                if (progress - lastReportedProgress >= 1 || now - lastReportTime >= 500) {
                    val windowMs = now - lastReportTime
                    if (windowMs > 0) {
                        val instantBps = (bytesDownloaded - lastReportBytes) * 1000 / windowMs
                        speedBps = if (speedBps == 0L) instantBps
                        else (speedBps * 2 + instantBps) / 3
                    }
                    lastReportedProgress = progress
                    lastReportTime = now
                    lastReportBytes = bytesDownloaded
                    onProgress(offset + bytesDownloaded, totalBytes, speedBps, progress)
                }
            }
        }
        // Reporte final (100 %) con bytes totales
        onProgress(totalBytes, totalBytes, speedBps, 100)
        output.fd.sync()
        return bytesDownloaded
    } finally {
        try { input?.close() } catch (_: Exception) {}
        try { output?.close() } catch (_: Exception) {}
    }
}

/**
 * Extrae un stream mod_zip (ROM multi-archivo, Content-Length = -1) directamente
 * a [targetDir]. Protege contra path traversal y borra los ficheros creados si
 * la extracción falla a mitad.
 */
suspend fun extractZipStreamToDir(
    body: ResponseBody,
    targetDir: File,
    onBytes: ((bytesRead: Long, speedBps: Long) -> Unit)? = null,
): List<File> {
    val ctx = currentCoroutineContext()
    val counting = CountingInputStream(body.byteStream(), 0L) { read, speed ->
        if (!ctx.isActive) throw CancellationException("Descarga cancelada")
        onBytes?.invoke(read, speed)
    }
    val createdFiles = mutableListOf<File>()
    try {
        ZipInputStream(counting).use { zipIn ->
            var entry = zipIn.nextEntry
            while (entry != null) {
                val outFile = File(targetDir, entry.name)
                // Seguridad: evitar path traversal
                if (!outFile.canonicalPath.startsWith(targetDir.canonicalPath)) {
                    zipIn.closeEntry()
                    entry = zipIn.nextEntry
                    continue
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { out -> zipIn.copyTo(out) }
                    createdFiles.add(outFile)
                }
                zipIn.closeEntry()
                entry = zipIn.nextEntry
            }
        }
    } catch (e: Exception) {
        createdFiles.forEach { if (it.exists()) it.delete() }
        throw e
    }
    return createdFiles
}
