package es.davidadrianrg.atril.data.sync

/**
 * Reglas puras de arranque para el sync de partidas. Con ajustes vacíos
 * (`saveSyncEnabled = false`, intervalo 0, vigilancia desactivada) no debe
 * programarse ningún trabajo ni arrancarse el servicio de vigilancia.
 */
internal object SyncStartupPolicy {

    fun shouldRestorePeriodicSync(saveSyncEnabled: Boolean, intervalMinutes: Int): Boolean =
        saveSyncEnabled && intervalMinutes > 0

    fun shouldRestoreSaveWatch(saveSyncEnabled: Boolean, watchEnabled: Boolean): Boolean =
        saveSyncEnabled && watchEnabled

    fun shouldScheduleForegroundFastSync(saveSyncEnabled: Boolean, intervalMinutes: Int): Boolean =
        saveSyncEnabled && intervalMinutes in 1..14
}
