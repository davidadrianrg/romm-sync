package es.davidadrianrg.atril.data.sync

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import es.davidadrianrg.atril.core.i18n.tr

/**
 * Tile de Ajustes Rápidos "Sincronizar saves": dispara un ciclo de sync
 * único (WorkManager) sin abrir la app. El propio worker guarda de seguridad
 * (save sync desactivado → no-op), así que el tile es siempre seguro.
 */
class SyncTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            // Tile.setSubtitle existe desde API 29
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = tr("android.tile.sync")
            }
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        SaveSyncManager(applicationContext).triggerSync()
    }
}
