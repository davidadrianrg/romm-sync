package es.davidadrianrg.atril.data.local

import es.davidadrianrg.atril.core.library.LibraryPlatformRecord
import es.davidadrianrg.atril.core.library.LibraryRomRecord
import es.davidadrianrg.atril.core.library.LibraryStore
import es.davidadrianrg.atril.data.local.dao.PlatformDao
import es.davidadrianrg.atril.data.local.dao.RomDao
import es.davidadrianrg.atril.data.local.entity.DownloadedRomEntity
import es.davidadrianrg.atril.data.local.entity.PlatformEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Adaptador Room del puerto [LibraryStore]. */
class RoomLibraryStore(
    private val romDao: RomDao,
    private val platformDao: PlatformDao,
) : LibraryStore {

    override fun roms(): List<LibraryRomRecord> =
        romDao.getAllDownloadedRomsBlocking().map { it.toRecord() }

    override fun platforms(): List<LibraryPlatformRecord> =
        platformDao.getAllPlatformsBlocking().map { it.toRecord() }

    override fun observeRoms(): Flow<List<LibraryRomRecord>> =
        romDao.observeAllDownloadedRoms().map { list -> list.map { it.toRecord() } }
}

private fun DownloadedRomEntity.toRecord() = LibraryRomRecord(
    romId = romId,
    name = name,
    fileName = fileName,
    platformSlug = platformSlug,
    platformId = platformId,
    localPath = localPath,
    fileSizeBytes = fileSizeBytes,
    savesPathOverride = savesPathOverride,
    excludedFromSync = excludedFromSync,
)

private fun PlatformEntity.toRecord() = LibraryPlatformRecord(
    slug = slug,
    name = name,
    id = id,
    emulatorId = emulatorId,
    savesPathOverride = savesPathOverride,
)
