package es.davidadrianrg.atril.core.remote

import es.davidadrianrg.atril.core.remote.dto.PlatformDto
import es.davidadrianrg.atril.core.remote.dto.RomDto
import es.davidadrianrg.atril.core.remote.dto.RomResponse
import es.davidadrianrg.atril.core.remote.dto.ScanRequest
import es.davidadrianrg.atril.core.remote.dto.SaveDto
import es.davidadrianrg.atril.core.remote.dto.SearchRomDto
import es.davidadrianrg.atril.core.remote.dto.StateDto
import es.davidadrianrg.atril.core.remote.dto.UploadStartRequest
import es.davidadrianrg.atril.core.remote.dto.UploadStartResponse
import es.davidadrianrg.atril.core.remote.dto.DeviceRegistrationRequest
import es.davidadrianrg.atril.core.remote.dto.DeviceRegistrationResponse
import es.davidadrianrg.atril.core.remote.dto.NegotiateRequest
import es.davidadrianrg.atril.core.remote.dto.NegotiateResponse
import es.davidadrianrg.atril.core.remote.dto.SessionCompleteRequest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap
import retrofit2.http.Streaming

interface RomMApiService {

    /**
     * Get all platforms available on the RomM server.
     * GET /api/platforms
     *
     * RomM returns a bare JSON array, NOT a wrapped object.
     */
    @GET("api/platforms")
    suspend fun getPlatforms(): List<PlatformDto>

    /**
     * Get ROMs filtered by platform with pagination.
     * GET /api/roms?platform_ids=[id]&limit=50&offset=0
     *
     * RomM uses fastapi-pagination → response is {items, total, page, size, pages}.
     * IMPORTANT: Use platform_ids (plural), NOT platform_id (singular).
     */
    @GET("api/roms")
    suspend fun getRoms(
        @QueryMap params: Map<String, String>,
    ): RomResponse

    /** GET /api/roms/{id} — detalle (para verificar ficheros de una ROM). */
    @GET("api/roms/{id}")
    suspend fun getRom(@Path("id") romId: Int): RomDto

    /**
     * Download ROM content — returns a streaming response body.
     * GET /api/roms/{id}/content/{file_name}
     *
     * For multi-file ROMs, the server may use mod_zip (Content-Length = -1)
     * and return a dynamically zipped stream.
     */
    @Streaming
    @GET("api/roms/{id}/content/{file_name}")
    suspend fun downloadRom(
        @Path("id") romId: Int,
        @Path("file_name", encoded = true) fileName: String,
        /** Cabecera Range para reanudar descargas parciales (p.ej. "bytes=1048576-"). */
        @Header("Range") range: String? = null,
    ): Response<ResponseBody>

    // ── Save Sync endpoints ──────────────────────────────────────────────

    /**
     * Register this device with the RomM server for save sync.
     * POST /api/devices
     */
    @POST("api/devices")
    suspend fun registerDevice(
        @Body request: DeviceRegistrationRequest,
    ): DeviceRegistrationResponse

    /**
     * Negotiate sync operations with the server.
     * POST /api/sync/negotiate
     */
    @POST("api/sync/negotiate")
    suspend fun negotiateSync(
        @Body request: NegotiateRequest,
    ): NegotiateResponse

    /**
     * Upload a save file to the server.
     * POST /api/saves?rom_id=...&emulator=...&device_id=...
     */
    @Multipart
    @POST("api/saves")
    suspend fun uploadSave(
        @Part file: MultipartBody.Part,
        @Query("rom_id") romId: Int,
        @Query("emulator") emulator: String? = null,
        @Query("device_id") deviceId: String? = null,
        @Query("slot") slot: String? = null,
        @Query("overwrite") overwrite: Boolean = true,
        /**
         * MD5 hex del blob subido tal como lo guarda RomM. Sin esto el
         * servidor deja `last_sync_hash = null` para el device y el siguiente
         * negotiate lo considera «cambió el cliente» → falsos conflictos.
         */
        @Query("content_hash") contentHash: String? = null,
    ): ResponseBody

    /**
     * Download a save file from the server.
     * GET /api/saves/{id}/content
     */
    @Streaming
    @GET("api/saves/{id}/content")
    suspend fun downloadSave(
        @Path("id") saveId: Int,
        @Query("device_id") deviceId: String? = null,
    ): ResponseBody

    /**
     * Complete a sync session.
     * POST /api/sync/sessions/{session_id}/complete
     */
    @POST("api/sync/sessions/{session_id}/complete")
    suspend fun completeSession(
        @Path("session_id") sessionId: Int,
        @Body request: SessionCompleteRequest,
    ): ResponseBody

    // ── Assets en el servidor (listado + subida manual) ─────────────────

    /** GET /api/saves?rom_id=... → guardados subidos del juego. */
    @GET("api/saves")
    suspend fun getSaves(
        @Query("rom_id") romId: Int,
        @Query("limit") limit: Int = 200,
    ): List<SaveDto>

    /** GET /api/states?rom_id=... → save states subidos del juego. */
    @GET("api/states")
    suspend fun getStates(
        @Query("rom_id") romId: Int,
        @Query("limit") limit: Int = 200,
    ): List<StateDto>

    /** POST /api/states?rom_id=... (multipart stateFile). */
    @Multipart
    @POST("api/states")
    suspend fun uploadState(
        @Part file: MultipartBody.Part,
        @Query("rom_id") romId: Int,
        @Query("emulator") emulator: String? = null,
    ): ResponseBody

    // ── Subida de ROMs (chunked) ────────────────────────────────────────

    /** POST /api/roms/upload/start — cabeceras x-upload-*. */
    @POST("api/roms/upload/start")
    suspend fun startRomUpload(
        @Header("x-upload-platform") platformId: String,
        @Header("x-upload-filename") filename: String,
        @Header("x-upload-total-size") totalSize: Long,
        @Header("x-upload-total-chunks") totalChunks: Int,
        @Body target: UploadStartRequest? = null,
    ): UploadStartResponse

    /** PUT /api/roms/upload/{upload_id} — cabecera x-chunk-index. */
    @PUT("api/roms/upload/{upload_id}")
    suspend fun uploadRomChunk(
        @Path("upload_id") uploadId: String,
        @Header("x-chunk-index") chunkIndex: Int,
        @Body chunk: RequestBody,
    ): ResponseBody

    /** POST /api/roms/upload/{upload_id}/complete */
    @POST("api/roms/upload/{upload_id}/complete")
    suspend fun completeRomUpload(@Path("upload_id") uploadId: String): ResponseBody

    /** POST /api/roms/upload/{upload_id}/cancel */
    @POST("api/roms/upload/{upload_id}/cancel")
    suspend fun cancelRomUpload(@Path("upload_id") uploadId: String): ResponseBody

    /** POST /api/tasks/scan — escaneo rápido (202). */
    @POST("api/tasks/scan")
    suspend fun startScan(@Body payload: ScanRequest): ResponseBody

    // ── Buscar coincidencia (metadatos) ─────────────────────────────────

    /** GET /api/search/roms?rom_id&search_term&search_by=name|id */
    @GET("api/search/roms")
    suspend fun searchRomMetadata(
        @Query("rom_id") romId: Int,
        @Query("search_term") searchTerm: String,
        @Query("search_by") searchBy: String = "name",
    ): List<SearchRomDto>

    /** PUT /api/roms/{id} (multipart) — fija name/summary/ids y rematchea. */
    @Multipart
    @PUT("api/roms/{id}")
    suspend fun updateRomMetadata(
        @Path("id") romId: Int,
        @Part("name") name: RequestBody,
        @Part("summary") summary: RequestBody? = null,
        @Part("slug") slug: RequestBody? = null,
        @Part("fs_name") fsName: RequestBody? = null,
        @Part("igdb_id") igdbId: RequestBody? = null,
        @Part("ss_id") ssId: RequestBody? = null,
        @Part("moby_id") mobyId: RequestBody? = null,
    ): ResponseBody
}
