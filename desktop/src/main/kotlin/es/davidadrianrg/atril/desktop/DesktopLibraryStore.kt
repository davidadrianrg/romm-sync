package es.davidadrianrg.atril.desktop

import es.davidadrianrg.atril.core.library.LibraryPlatformRecord
import es.davidadrianrg.atril.core.library.LibraryRomRecord
import es.davidadrianrg.atril.core.library.LibraryStore

/** Adaptador de [LibraryStore] sobre DesktopLibrary + Preferences. */
class DesktopLibraryStore(
    private val library: DesktopLibrary,
    private val manualCsv: () -> String = { DesktopConfig.manualDownloaded },
) : LibraryStore {

    override fun roms(): List<LibraryRomRecord> = library.roms().map { entry ->
        LibraryRomRecord(
            romId = entry.romId,
            name = entry.name,
            fileName = entry.fileName,
            platformSlug = entry.platformSlug,
            localPath = entry.localPath ?: "",
            savesPathOverride = entry.savesPathOverride,
            excludedFromSync = entry.excludedFromSync,
        )
    }

    override fun platforms(): List<LibraryPlatformRecord> = library.platforms().map { entry ->
        LibraryPlatformRecord(
            slug = entry.slug,
            name = entry.slug,
            emulatorId = entry.emulatorId,
            savesPathOverride = entry.savesPathOverride,
            romsFolderOverride = entry.romsFolderOverride,
        )
    }

    override fun manualIds(): Set<Int> = manualCsv()
        .split(',')
        .mapNotNull { it.trim().toIntOrNull() }
        .toSet()

    override fun downloadedIds(): Set<Int> =
        roms().map { it.romId }.toSet() + manualIds()
}
