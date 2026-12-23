package es.davidadrianrg.atril.core.sync

import es.davidadrianrg.atril.core.i18n.tr

/**
 * Política de resolución de conflictos de saves (copia local vs servidor
 * cambiaron ambas desde el último sync):
 * - ASK: comportamiento clásico — se encolan y el usuario decide en la UI.
 * - PREFER_LOCAL: se sube la versión local con overwrite automáticamente.
 * - PREFER_SERVER: se descarga la versión del servidor automáticamente
 *   (con backup previo de la copia local).
 * - PREFER_NEWEST: gana el que tenga la modificación más reciente (local por
 *   mtime del fichero; servidor por `server_updated_at` del negotiate). Si no
 *   se puede determinar la fecha del servidor, el conflicto queda pendiente.
 */
enum class ConflictPolicy(val id: String) {
    ASK("ask"),
    PREFER_LOCAL("local"),
    PREFER_SERVER("server"),
    PREFER_NEWEST("newest"),
    ;

    val displayName: String get() = tr("conflict_policy.$id")

    companion object {
        fun fromId(id: String?): ConflictPolicy =
            entries.firstOrNull { it.id == id } ?: ASK
    }
}
