package es.davidadrianrg.atril.core.sync

import java.io.File
import java.util.Properties

/**
 * Versionado local de saves. Antes de que una operación de sync sobrescriba
 * un save (local o del servidor), se guarda una copia aquí. Se conservan las
 * últimas [keepPerFile] versiones por fichero y el usuario puede restaurarlas.
 *
 * Los blobs se guardan tal cual los prepara el SaveHandler
 * (prepareForUpload: zip para saves de directorio), así que restaurar es
 * simplemente volver a pasarlos por extractDownload.
 *
 * Layout: baseDir/<romId>/<nombre-seguro>.<epochMillis>-<origen>.bak
 *         baseDir/<romId>/index.properties
 *           f.<bak> = fileName original
 *           o.<bak> = origen ("device" | "romm")
 *
 * El origen permite distinguir la copia que había en este dispositivo de la
 * que había en RomM cuando se resolvió un conflicto sobrescribiendo una de
 * las dos. Los .bak antiguos (sin sufijo de origen) se siguen leyendo como
 * "device".
 */
class SaveBackupManager(
    private val baseDir: File,
    keepPerFile: Int = DEFAULT_KEEP_PER_FILE,
) {

    /** Copias retenidas por fichero (1–50); las más recientes se conservan. */
    var keepPerFile: Int = keepPerFile.coerceIn(MIN_KEEP, MAX_KEEP)
        set(value) {
            field = value.coerceIn(MIN_KEEP, MAX_KEEP)
        }

    data class BackupVersion(
        val romId: Int,
        val fileName: String,
        val backupFile: File,
        val timestamp: Long,
        val sizeBytes: Long,
        /** "device" (copia de este dispositivo) o "romm" (copia del servidor). */
        val origin: String = ORIGIN_DEVICE,
    ) {
        val fromServer: Boolean get() = origin == ORIGIN_ROMM
    }

    /** Copia [source] (fichero preparado por el handler) como nueva versión. */
    @Synchronized
    fun backup(
        romId: Int,
        fileName: String,
        source: File,
        origin: String = ORIGIN_DEVICE,
    ): File? {
        if (!source.isFile) return null
        val dir = romDir(romId)
        val safeOrigin = sanitizeOrigin(origin)
        // Dos copias en el mismo milisegundo no deben pisarse: se avanza el
        // sello hasta encontrar un nombre libre.
        var stamp = System.currentTimeMillis()
        var dest = File(dir, "${sanitize(fileName)}.$stamp-$safeOrigin.bak")
        while (dest.exists()) {
            stamp++
            dest = File(dir, "${sanitize(fileName)}.$stamp-$safeOrigin.bak")
        }
        source.copyTo(dest, overwrite = false)
        val props = index(dir)
        props["f.${dest.name}"] = fileName
        props["o.${dest.name}"] = safeOrigin
        storeIndex(dir, props)
        prune(romId)
        return dest
    }

    /** Todas las versiones de un ROM, más recientes primero. */
    fun versions(romId: Int): List<BackupVersion> {
        val dir = File(baseDir, romId.toString())
        if (!dir.isDirectory) return emptyList()
        val props = index(dir)
        return dir.listFiles { f -> f.isFile && f.name.endsWith(".bak") }
            ?.mapNotNull { f ->
                val fileName = props.getProperty("f.${f.name}") ?: return@mapNotNull null
                val origin = props.getProperty("o.${f.name}") ?: originFromName(f.name)
                val stamp = parseStamp(f.name) ?: f.lastModified()
                BackupVersion(romId, fileName, f, stamp, f.length(), origin)
            }
            ?.sortedWith(compareByDescending<BackupVersion> { it.timestamp }.thenBy { it.backupFile.name })
            ?: emptyList()
    }

    fun versions(romId: Int, fileName: String): List<BackupVersion> =
        versions(romId).filter { it.fileName == fileName }

    /** Borra todas las copias de un ROM (al eliminar el juego, si se pide). */
    @Synchronized
    fun clear(romId: Int) {
        File(baseDir, romId.toString()).deleteRecursively()
    }

    private fun romDir(romId: Int): File = File(baseDir, romId.toString()).apply { mkdirs() }

    private fun index(dir: File): Properties {
        val props = Properties()
        val idx = dir.resolve(INDEX_NAME)
        if (idx.isFile) runCatching { idx.inputStream().use { props.load(it) } }
        return props
    }

    private fun storeIndex(dir: File, props: Properties) {
        runCatching { dir.resolve(INDEX_NAME).outputStream().use { props.store(it, null) } }
    }

    private fun prune(romId: Int) {
        val dir = File(baseDir, romId.toString())
        val props = index(dir)
        val all = versions(romId).groupBy { it.fileName }
        var changed = false
        for ((_, list) in all) {
            list.drop(keepPerFile).forEach { v ->
                if (v.backupFile.delete()) changed = true
                props.remove("f.${v.backupFile.name}")
                props.remove("o.${v.backupFile.name}")
            }
        }
        if (changed) storeIndex(dir, props)
    }

    private fun sanitize(name: String): String =
        name.replace(Regex("[^A-Za-z0-9._ -]"), "_").take(120)

    private fun sanitizeOrigin(origin: String): String =
        if (origin == ORIGIN_ROMM) ORIGIN_ROMM else ORIGIN_DEVICE

    /** Sello epochMillis desde el nombre: nuevo "x.<ms>-<origen>.bak" o legado "x.<ms>.bak". */
    private fun parseStamp(name: String): Long? {
        val core = name.removeSuffix(".bak")
        val tail = core.substringAfterLast('.', missingDelimiterValue = "")
        if (tail.isEmpty()) return null
        return tail.substringBefore('-').toLongOrNull() ?: tail.toLongOrNull()
    }

    private fun originFromName(name: String): String =
        if (name.removeSuffix(".bak").endsWith("-$ORIGIN_ROMM")) ORIGIN_ROMM else ORIGIN_DEVICE

    companion object {
        const val DEFAULT_KEEP_PER_FILE = 10
        const val MIN_KEEP = 1
        const val MAX_KEEP = 50
        const val ORIGIN_DEVICE = "device"
        const val ORIGIN_ROMM = "romm"
        private const val INDEX_NAME = "index.properties"
    }
}
