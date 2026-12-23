package es.davidadrianrg.atril.core.library

import es.davidadrianrg.atril.core.i18n.tr
import es.davidadrianrg.atril.core.remote.dto.RomDto
import es.davidadrianrg.atril.domain.model.DownloadStatus
import es.davidadrianrg.atril.domain.model.Rom

/** Criterios de ordenación de la biblioteca (Android y escritorio). */
enum class LibrarySort(val labelKey: String) {
    NAME_ASC("state.library_sort.name_asc"),
    NAME_DESC("state.library_sort.name_desc"),
    SIZE_DESC("state.library_sort.size_desc"),
    SIZE_ASC("state.library_sort.size_asc"),
    YEAR_DESC("state.library_sort.year_desc"),
    YEAR_ASC("state.library_sort.year_asc"),
    RATING_DESC("state.library_sort.rating_desc"),
    RATING_ASC("state.library_sort.rating_asc"),
    ;

    val label: String get() = tr(labelKey)
}

/** Filtro de estado de descarga de la biblioteca. */
enum class LibraryFilter { ALL, MISSING, DOWNLOADED }

/**
 * Juego agrupado listo para pintar como card, independiente del DTO de origen.
 *
 * @param rom entrada representativa del grupo (la de la card).
 * @param status estado derivado del grupo completo.
 * @param discCount nº de discos/variantes detectados.
 * @param groupRomIds entradas a descargar/borrar para tener el juego completo.
 * @param allRomIds todas las entradas agrupadas (discos/versiones).
 */
data class LibraryEntry<T>(
    val rom: T,
    val status: DownloadStatus,
    val discCount: Int,
    val groupRomIds: List<Int>,
    val allRomIds: List<Int>,
)

/** Campos de un ROM que necesita [LibraryQuery] para agrupar, filtrar y ordenar. */
interface LibraryRomAdapter<T> {
    fun id(rom: T): Int
    fun name(rom: T): String
    fun toDiscEntry(rom: T): DiscEntry
    fun regions(rom: T): List<String>
    fun sizeBytes(rom: T): Long
    fun releaseDate(rom: T): Long?
    fun rating(rom: T): Double
}

/** Adaptador para el modelo de dominio compartido [Rom]. */
object RomLibraryAdapter : LibraryRomAdapter<Rom> {
    override fun id(rom: Rom): Int = rom.id
    override fun name(rom: Rom): String = rom.name
    override fun toDiscEntry(rom: Rom): DiscEntry = DiscEntry(
        id = rom.id,
        name = rom.name,
        platformSlug = rom.platformSlug,
        igdbId = rom.igdbId,
        fileNames = rom.files.map { it.filename }.ifEmpty { listOf(rom.fileName) },
    )
    override fun regions(rom: Rom): List<String> = rom.regions
    override fun sizeBytes(rom: Rom): Long = rom.fileSizeBytes
    override fun releaseDate(rom: Rom): Long? = rom.igdbMetadata?.firstReleaseDate
    override fun rating(rom: Rom): Double = rom.igdbMetadata?.totalRating ?: -1.0
}

/** Adaptador para el DTO de la API que usa el escritorio. */
object RomDtoLibraryAdapter : LibraryRomAdapter<RomDto> {
    override fun id(rom: RomDto): Int = rom.id
    override fun name(rom: RomDto): String = rom.name
    override fun toDiscEntry(rom: RomDto): DiscEntry = DiscEntry(
        id = rom.id,
        name = rom.name,
        platformSlug = rom.platformSlug.orEmpty(),
        igdbId = rom.igdbId,
        fileNames = rom.files.map { it.filename }.ifEmpty { listOf(rom.fileName) },
    )
    override fun regions(rom: RomDto): List<String> = rom.regions
    override fun sizeBytes(rom: RomDto): Long = rom.fileSizeBytes
    override fun releaseDate(rom: RomDto): Long? =
        rom.igdbMetadata?.firstReleaseDate?.takeIf { it > 0 }
    override fun rating(rom: RomDto): Double =
        rom.igdbMetadata?.totalRating?.toDoubleOrNull() ?: -1.0
}

/**
 * Única implementación de la consulta de biblioteca: agrupado multi-disco,
 * derivación de estado, filtro por región/búsqueda/estado y los 8 órdenes.
 */
object LibraryQuery {

    /** Agrupa los ROMs y deriva el estado de cada juego. */
    fun <T> group(
        roms: List<T>,
        adapter: LibraryRomAdapter<T>,
        downloadedIds: Set<Int>,
        downloadingIds: Set<Int> = emptySet(),
    ): List<LibraryEntry<T>> {
        val groups = MultiDiscGrouper.group(roms.map(adapter::toDiscEntry))
        val byId = roms.associateBy(adapter::id)
        return groups.mapNotNull { group ->
            val rom = byId[group.representativeId] ?: return@mapNotNull null
            val status = when {
                group.downloadIds.all { it in downloadedIds } -> DownloadStatus.DOWNLOADED
                group.downloadIds.any { it in downloadingIds } -> DownloadStatus.DOWNLOADING
                else -> DownloadStatus.NOT_DOWNLOADED
            }
            LibraryEntry(
                rom = rom,
                status = status,
                discCount = group.discCount,
                groupRomIds = group.downloadIds,
                allRomIds = group.allIds,
            )
        }
    }

    /** Agrupa, filtra y ordena en una sola llamada. */
    fun <T> query(
        roms: List<T>,
        adapter: LibraryRomAdapter<T>,
        downloadedIds: Set<Int>,
        downloadingIds: Set<Int> = emptySet(),
        sort: LibrarySort = LibrarySort.NAME_ASC,
        region: String? = null,
        search: String? = null,
        filter: LibraryFilter = LibraryFilter.ALL,
    ): List<LibraryEntry<T>> =
        apply(group(roms, adapter, downloadedIds, downloadingIds), adapter, sort, region, search, filter)

    /** Filtra y ordena entradas ya agrupadas. */
    fun <T> apply(
        entries: List<LibraryEntry<T>>,
        adapter: LibraryRomAdapter<T>,
        sort: LibrarySort = LibrarySort.NAME_ASC,
        region: String? = null,
        search: String? = null,
        filter: LibraryFilter = LibraryFilter.ALL,
    ): List<LibraryEntry<T>> {
        val q = search?.trim()?.lowercase().orEmpty()
        val filtered = entries.filter { entry ->
            val regionMatch = region == null ||
                adapter.regions(entry.rom).any { it.equals(region, ignoreCase = true) }
            val searchMatch = q.isEmpty() || adapter.name(entry.rom).lowercase().contains(q)
            val statusMatch = when (filter) {
                LibraryFilter.ALL -> true
                LibraryFilter.MISSING -> entry.status != DownloadStatus.DOWNLOADED
                LibraryFilter.DOWNLOADED -> entry.status == DownloadStatus.DOWNLOADED
            }
            regionMatch && searchMatch && statusMatch
        }
        return when (sort) {
            LibrarySort.NAME_ASC -> filtered.sortedBy { adapter.name(it.rom).lowercase() }
            LibrarySort.NAME_DESC -> filtered.sortedByDescending { adapter.name(it.rom).lowercase() }
            LibrarySort.SIZE_DESC -> filtered.sortedByDescending { adapter.sizeBytes(it.rom) }
            LibrarySort.SIZE_ASC -> filtered.sortedBy { adapter.sizeBytes(it.rom) }
            LibrarySort.YEAR_DESC -> filtered.sortedByDescending { adapter.releaseDate(it.rom) ?: 0L }
            LibrarySort.YEAR_ASC -> filtered.sortedBy { adapter.releaseDate(it.rom) ?: Long.MAX_VALUE }
            LibrarySort.RATING_DESC -> filtered.sortedByDescending { adapter.rating(it.rom) }
            LibrarySort.RATING_ASC -> filtered.sortedBy { adapter.rating(it.rom) }
        }
    }
}
