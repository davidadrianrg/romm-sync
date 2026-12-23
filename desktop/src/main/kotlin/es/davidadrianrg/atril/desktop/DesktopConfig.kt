package es.davidadrianrg.atril.desktop

import java.io.File
import java.util.prefs.Preferences

/** Configuración persistente de la app desktop (java.util.prefs, sin Android). */
object DesktopConfig {
    private val prefs: Preferences = Preferences.userNodeForPackage(DesktopConfig::class.java).also { node ->
        // Al renombrar el paquete cambia el nodo de java.util.prefs; copiamos una
        // sola vez los ajustes de la app antigua para no perderlos al actualizar.
        if (node.keys().isEmpty()) {
            val legacy = Preferences.userRoot().node("/es/davidrg/rommsync/desktop")
            for (key in legacy.keys()) {
                runCatching { node.put(key, legacy.get(key, null) ?: "") }
            }
        }
    }

    var serverUrl: String
        get() = prefs.get("server_url", "")
        set(v) = prefs.put("server_url", v)

    var apiKey: String
        get() = prefs.get("api_key", "")
        set(v) = prefs.put("api_key", v)

    var romsRoot: String
        get() = prefs.get("roms_root", defaultRomsRoot())
        set(v) = prefs.put("roms_root", v)

    var deviceId: String?
        get() = prefs.get("device_id", null)
        set(v) = if (v == null) prefs.remove("device_id") else prefs.put("device_id", v)

    /** Stable id the RomM server lists under "connected devices" for the QR login. */
    val clientDeviceId: String
        get() = prefs.get("client_device_id", null) ?: ("atril-desktop-" + java.util.UUID.randomUUID())
            .also { prefs.put("client_device_id", it) }

    val configDir: File
        get() = legacyDir(".config")

    val cacheDir: File
        get() = legacyDir(".cache")

    /**
     * Directorio de datos bajo ~/.config o ~/.cache con el nombre nuevo. Si la
     * carpeta antigua existe y la nueva no, se renombra para conservar
     * biblioteca, hashes y copias de seguridad al actualizar.
     */
    private fun legacyDir(base: String): File {
        val home = File(System.getProperty("user.home"))
        val dir = File(home, "$base/atril")
        val legacy = File(home, "$base/romm-sync")
        if (!dir.exists() && legacy.exists()) legacy.renameTo(dir)
        dir.mkdirs()
        return dir
    }

    private fun defaultRomsRoot(): String =
        File(System.getProperty("user.home", "."), "ROMs").absolutePath

    /** Slugs de plataformas ocultas por el usuario (CSV). */
    var hiddenPlatforms: String
        get() = prefs.get("hidden_platforms", "")
        set(v) = prefs.put("hidden_platforms", v)

    /** Directorio de datos de ES-DE (donde vive gamelists/). */
    var esdeDataDir: String
        get() = prefs.get("esde_data_dir", File(System.getProperty("user.home", "."), "ES-DE").absolutePath)
        set(v) = prefs.put("esde_data_dir", v)

    /** Minutos entre sincronizaciones automáticas de saves (0 = desactivado). */
    var autoSyncMinutes: Int
        get() = prefs.getInt("auto_sync_minutes", 0)
        set(v) = prefs.putInt("auto_sync_minutes", v)

    /** Descargas simultáneas máximas (1-5, igual que Android). */
    var maxConcurrentDownloads: Int
        get() = prefs.getInt("max_concurrent_downloads", 2).coerceIn(1, 5)
        set(v) = prefs.putInt("max_concurrent_downloads", v.coerceIn(1, 5))

    /** Timestamp (epoch ms) de la última sincronización de saves completada. */
    var lastSyncAt: Long
        get() = prefs.getLong("last_sync_at", 0L)
        set(v) = prefs.putLong("last_sync_at", v)

    /** Resumen de la última sincronización de saves (legible, en español). */
    var lastSyncSummary: String
        get() = prefs.get("last_sync_summary", "")
        set(v) = prefs.put("last_sync_summary", v)

    /** Política de resolución de conflictos de saves (id de ConflictPolicy). */
    var conflictPolicy: String
        get() = prefs.get("conflict_policy", "ask")
        set(v) = prefs.put("conflict_policy", v)

    /** Copias de seguridad retenidas por fichero de save (1-50, por defecto 10). */
    var backupsKept: Int
        get() = prefs.getInt("backups_kept", 10).coerceIn(1, 50)
        set(v) = prefs.putInt("backups_kept", v.coerceIn(1, 50))

    /** Cerrar a la bandeja del sistema en vez de salir (sync en background). */
    var closeToTray: Boolean
        get() = prefs.getBoolean("close_to_tray", false)
        set(v) = prefs.putBoolean("close_to_tray", v)

    /** Versión de actualización omitida por el usuario ("" = ninguna). */
    var skippedVersion: String
        get() = prefs.get("skipped_version", "")
        set(v) = prefs.put("skipped_version", v)

    /** Idioma: "" = sistema, "en", "es". */
    var languageTag: String
        get() = prefs.get("language", "")
        set(v) = prefs.put("language", v)

    /** IDs marcados como descargados a mano (CSV), sin fichero gestionado. */
    var manualDownloaded: String
        get() = prefs.get("manual_downloaded", "")
        set(v) = prefs.put("manual_downloaded", v)

    /** Versión de la app desktop (para el comprobador de actualizaciones). */
    const val appVersion: String = "0.9.8"
}
