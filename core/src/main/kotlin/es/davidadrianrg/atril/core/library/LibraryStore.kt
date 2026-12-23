package es.davidadrianrg.atril.core.library

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** ROM descargado tal como lo guarda cada plataforma (Room / Properties). */
data class LibraryRomRecord(
    val romId: Int,
    val name: String,
    val fileName: String,
    val platformSlug: String,
    val platformId: Int = 0,
    val localPath: String = "",
    val fileSizeBytes: Long = 0L,
    val savesPathOverride: String? = null,
    val excludedFromSync: Boolean = false,
) {
    /** Marcado a mano como descargado, sin fichero gestionado. */
    val isManual: Boolean get() = localPath.isBlank()
}

/** Configuración local por plataforma. */
data class LibraryPlatformRecord(
    val slug: String,
    val name: String = slug,
    val id: Int? = null,
    val emulatorId: String? = null,
    val savesPathOverride: String? = null,
    val romsFolderOverride: String? = null,
)

/**
 * Puerto de lectura de la biblioteca local (roms, plataformas, descargados y
 * manuales), común a Android y escritorio. Los adaptadores son finos:
 * - Android: Room (DownloadedRomEntity, PlatformEntity, RomDao, PlatformDao).
 * - Desktop: DesktopLibrary/Preferences.
 */
interface LibraryStore {

    /** Todos los ROMs descargados localmente. */
    fun roms(): List<LibraryRomRecord>

    /** Plataformas con configuración local. */
    fun platforms(): List<LibraryPlatformRecord>

    /** IDs descargados (con fichero o marcados a mano). */
    fun downloadedIds(): Set<Int> = roms().map { it.romId }.toSet()

    /** IDs marcados a mano como descargados, sin fichero gestionado. */
    fun manualIds(): Set<Int> = roms().filter { it.isManual }.map { it.romId }.toSet()

    /** Flujo reactivo de ROMs descargados (en desktop, emisión única). */
    fun observeRoms(): Flow<List<LibraryRomRecord>> = flowOf(roms())
}
