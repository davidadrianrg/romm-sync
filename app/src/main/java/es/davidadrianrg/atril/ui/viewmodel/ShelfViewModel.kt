package es.davidadrianrg.atril.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import es.davidadrianrg.atril.core.library.LibraryQuery
import es.davidadrianrg.atril.core.library.LibraryRomRecord
import es.davidadrianrg.atril.core.library.LibrarySort
import es.davidadrianrg.atril.core.library.LibraryStore
import es.davidadrianrg.atril.core.library.RomLibraryAdapter
import es.davidadrianrg.atril.core.remote.NetworkModule
import es.davidadrianrg.atril.core.remote.dto.RomDto
import es.davidadrianrg.atril.core.sync.platform.SaveHandlerRegistry
import es.davidadrianrg.atril.data.local.dao.RomDao
import es.davidadrianrg.atril.data.repository.RomRepository
import es.davidadrianrg.atril.data.repository.SettingsRepository
import es.davidadrianrg.atril.domain.model.Rom
import es.davidadrianrg.atril.domain.model.RomFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/** Un juego descargado listo para pintar en la estantería y abrir su detalle. */
data class ShelfItem(
    val rom: Rom,
    val platformLabel: String,
    val groupRomIds: List<Int>,
    val discCount: Int,
    val savesPathOverride: String?,
    val excludedFromSync: Boolean,
    val platformSavesPath: String,
    val isManualDownloaded: Boolean,
    val fileSizeBytes: Long,
)

/**
 * Estantería: todos los juegos descargados (Room), agrupados por juego
 * (multidisco) y enriquecidos con los metadatos del servidor (carátula).
 *
 * Si un ROM ya no existe en el servidor o la petición falla, se pinta igual
 * con los datos locales: la estantería nunca oculta un juego descargado.
 */
class ShelfViewModel(
    private val romRepository: RomRepository,
    private val romDao: RomDao,
    private val libraryStore: LibraryStore,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val dtoCache = mutableMapOf<Int, RomDto>()

    private val _items = MutableStateFlow<List<ShelfItem>>(emptyList())
    val items: StateFlow<List<ShelfItem>> = _items.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            combine(
                libraryStore.observeRoms(),
                settingsRepository.settings,
                settingsRepository.retroArchBasePath,
            ) { downloaded, cfg, retroBase -> Triple(downloaded, cfg, retroBase) }
                .collectLatest { (downloaded, cfg, retroBase) ->
                    if (downloaded.isEmpty()) {
                        _items.value = emptyList()
                        _loading.value = false
                        return@collectLatest
                    }
                    _loading.value = true

                    val platforms = withContext(Dispatchers.IO) {
                        runCatching { libraryStore.platforms() }.getOrDefault(emptyList())
                    }.associateBy { it.slug }
                    val baseCoverUrl = cfg.serverUrl.trimEnd('/') + "/"
                    val api = if (cfg.serverUrl.isNotBlank() && cfg.apiKey.isNotBlank()) {
                        NetworkModule.createApiService(cfg.serverUrl, cfg.apiKey)
                    } else null
                    val semaphore = Semaphore(4)

                    // Hidratación por LISTADO de plataforma (la misma fuente que
                    // usa la Biblioteca): así las carátulas coinciden siempre.
                    // Luego, para ids que no aparezcan, se pide el detalle.
                    val dtoById = mutableMapOf<Int, RomDto>()
                    dtoCache.forEach { (id, dto) -> dtoById[id] = dto }

                    if (api != null) {
                        val platformIds = downloaded
                            .mapNotNull { platforms[it.platformSlug]?.id }
                            .distinct()
                        coroutineScope {
                            platformIds.map { platformId ->
                                async(Dispatchers.IO) {
                                    semaphore.withPermit {
                                        var offset = 0
                                        val pageSize = 500
                                        while (true) {
                                            val response = runCatching {
                                                api.getRoms(
                                                    mapOf(
                                                        "platform_ids" to platformId.toString(),
                                                        "limit" to pageSize.toString(),
                                                        "offset" to offset.toString(),
                                                        "order_by" to "name",
                                                        "order_dir" to "asc",
                                                    ),
                                                )
                                            }.getOrNull() ?: break
                                            response.items.forEach { dto ->
                                                dtoById[dto.id] = dto
                                                dtoCache[dto.id] = dto
                                            }
                                            if (response.items.size < pageSize) break
                                            offset += pageSize
                                            if (offset >= 10_000) break
                                        }
                                    }
                                }
                            }.awaitAll()
                        }

                        val missing = downloaded.map { it.romId }.filter { it !in dtoById }
                        if (missing.isNotEmpty()) {
                            coroutineScope {
                                missing.map { romId ->
                                    async(Dispatchers.IO) {
                                        semaphore.withPermit {
                                            val dto = runCatching { api.getRom(romId) }.getOrNull()
                                            if (dto != null) {
                                                dtoById[romId] = dto
                                                dtoCache[romId] = dto
                                            }
                                        }
                                    }
                                }.awaitAll()
                            }
                        }
                    }

                    val romsById = downloaded.associate { entity ->
                        entity.romId to buildRom(entity, dtoById[entity.romId], baseCoverUrl)
                    }

                    val downloadedIds = downloaded.map { it.romId }.toSet()
                    val entries = LibraryQuery.apply(
                        LibraryQuery.group(romsById.values.toList(), RomLibraryAdapter, downloadedIds),
                        RomLibraryAdapter,
                        sort = LibrarySort.NAME_ASC,
                    )

                    val items = entries.mapNotNull { entry ->
                        val repEntity = downloaded.firstOrNull { it.romId == entry.rom.id }
                            ?: return@mapNotNull null
                        val repRom = entry.rom
                        val platform = platforms[repRom.platformSlug]
                        val emulatorId = platform?.emulatorId
                            ?: SaveHandlerRegistry.getDefaultEmulator(repRom.platformSlug).id
                        val platformSavesPath = platform?.savesPathOverride
                            ?.takeIf { it.isNotBlank() }
                            ?: SaveHandlerRegistry.getDefaultSavesPath(
                                emulatorId = emulatorId,
                                platformSlug = repRom.platformSlug,
                                retroArchBase = retroBase,
                            )
                        ShelfItem(
                            rom = repRom,
                            platformLabel = platform?.name ?: repRom.platformSlug.uppercase(),
                            groupRomIds = entry.allRomIds.filter { it in downloadedIds },
                            discCount = entry.discCount,
                            savesPathOverride = repEntity.savesPathOverride,
                            excludedFromSync = repEntity.excludedFromSync,
                            platformSavesPath = platformSavesPath,
                            isManualDownloaded = repEntity.isManual,
                            fileSizeBytes = downloaded
                                .filter { it.romId in entry.allRomIds }
                                .sumOf { it.fileSizeBytes },
                        )
                    }

                    _items.value = items
                    _loading.value = false
                }
        }
    }

    fun setSavesPathOverride(romId: Int, path: String?) {
        viewModelScope.launch { romDao.updateSavesPathOverride(romId, path) }
    }

    fun setExcludedFromSync(romId: Int, excluded: Boolean) {
        viewModelScope.launch { romDao.updateExcludedFromSync(romId, excluded) }
    }

    /** Borra del dispositivo todos los ficheros del grupo (multidisco incluido). */
    fun delete(item: ShelfItem) {
        viewModelScope.launch {
            var any = false
            item.groupRomIds.forEach { id ->
                if (romRepository.deleteDownloadedRom(id)) any = true
            }
            if (!any) _messages.tryEmit("No se pudo borrar ${item.rom.name}")
        }
    }

    /**
     * Convierte el DTO del servidor en el modelo de dominio. Si no hay DTO
     * (servidor caído o ROM eliminada) construye un Rom mínimo con los datos
     * locales para que el detalle siga abriéndose.
     */
    private fun buildRom(entity: LibraryRomRecord, dto: RomDto?, baseCoverUrl: String): Rom {
        if (dto == null) {
            return Rom(
                id = entity.romId,
                name = entity.name,
                fileName = entity.fileName,
                fileSizeBytes = entity.fileSizeBytes,
                platformId = entity.platformId,
                platformSlug = entity.platformSlug,
                coverUrlSmall = null,
                coverUrlLarge = null,
                files = emptyList(),
                isMulti = false,
                revision = null,
                regions = emptyList(),
            )
        }
        return Rom(
            id = dto.id,
            name = dto.name.ifBlank { dto.fileName },
            fileName = dto.fileName,
            fileSizeBytes = dto.fileSizeBytes,
            platformId = dto.platformId,
            platformSlug = dto.platformSlug ?: entity.platformSlug,
            coverUrlSmall = dto.urlCover
                ?: dto.pathCoverSmall?.let { baseCoverUrl + it.removePrefix("/") },
            coverUrlLarge = dto.pathCoverLarge?.let { baseCoverUrl + it.removePrefix("/") },
            files = dto.files.map { RomFile(it.filename, it.size, it.hash) },
            isMulti = dto.multi || dto.hasMultipleFiles,
            revision = dto.revision,
            regions = dto.regions,
            languages = dto.languages,
            genres = dto.genres,
            summary = dto.summary,
            fileNameNoTags = dto.fileNameNoTags,
            fileNameNoExt = dto.fileNameNoExt,
            fileExtension = dto.fileExtension,
            igdbId = dto.igdbId,
            screenshots = dto.mergedScreenshots.map { baseCoverUrl + it.removePrefix("/") },
            videoPath = dto.pathVideo?.let { baseCoverUrl + it.removePrefix("/") },
            manualPath = dto.pathManual?.let { baseCoverUrl + it.removePrefix("/") },
            youtubeVideoId = dto.youtubeVideoId,
        )
    }
}
