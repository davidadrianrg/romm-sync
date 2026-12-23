package es.davidadrianrg.atril.core.remote

import es.davidadrianrg.atril.core.remote.dto.RomDto

/**
 * Parámetros de consulta y ayuda común para listar/buscar ROMs y construir
 * URLs de media. Compartido por Android (RomRepository) y escritorio
 * (DesktopAppState / Covers) para que ambos hablen con RomM igual.
 */
object RomBrowse {

    const val ALL_ROMS_PAGE_SIZE = 500

    /**
     * Query params de `GET /api/roms`. Con [orderByName] añade
     * `order_by=name&order_dir=asc` (paginación estable por nombre).
     */
    fun romListParams(
        platformId: Int,
        limit: Int,
        offset: Int,
        search: String? = null,
        genre: String? = null,
        region: String? = null,
        orderByName: Boolean = true,
    ): Map<String, String> = buildMap {
        put("platform_ids", platformId.toString())
        put("limit", limit.toString())
        put("offset", offset.toString())
        if (orderByName) {
            put("order_by", "name")
            put("order_dir", "asc")
        }
        if (!search.isNullOrBlank()) put("search_term", search.trim())
        if (!genre.isNullOrBlank()) put("genre", genre.trim())
        if (!region.isNullOrBlank()) put("region", region.trim())
    }

    /**
     * Todas las ROMs de una plataforma recorriendo páginas de [pageSize].
     * Propaga HttpException/IOException al llamante (cada app los mapea a su
     * forma de error).
     */
    suspend fun fetchAllRoms(
        api: RomMApiService,
        platformId: Int,
        pageSize: Int = ALL_ROMS_PAGE_SIZE,
        search: String? = null,
        genre: String? = null,
        region: String? = null,
        orderByName: Boolean = true,
    ): List<RomDto> {
        val all = mutableListOf<RomDto>()
        var offset = 0
        while (true) {
            val resp = api.getRoms(
                romListParams(
                    platformId = platformId,
                    limit = pageSize,
                    offset = offset,
                    search = search,
                    genre = genre,
                    region = region,
                    orderByName = orderByName,
                ),
            )
            all += resp.items
            if (resp.items.size < pageSize) return all
            offset += resp.items.size
        }
    }

    /**
     * URL final de una imagen de RomM: prefiere la URL absoluta y, si no,
     * compone `serverUrl + path` relativo.
     */
    fun resolveMediaUrl(absoluteUrl: String?, relativePath: String?, serverUrl: String): String? = when {
        !absoluteUrl.isNullOrBlank() -> absoluteUrl
        !relativePath.isNullOrBlank() && serverUrl.isNotBlank() ->
            serverUrl.trimEnd('/') + "/" + relativePath.removePrefix("/")
        else -> null
    }
}
