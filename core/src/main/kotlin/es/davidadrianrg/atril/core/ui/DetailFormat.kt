package es.davidadrianrg.atril.core.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Compact formatting shared by the game detail view and file/backup lists on
 * Android and desktop, so sizes and dates read the same on both platforms.
 */
object DetailFormat {

    /** "—" for unknown/empty sizes, otherwise a compact human size ("1,2 GB"). */
    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "—"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var size = bytes.toDouble()
        var unit = 0
        while (size >= 1024.0 && unit < units.lastIndex) {
            size /= 1024.0
            unit++
        }
        return if (unit == 0) "${bytes}B" else String.format(Locale.US, "%.1f %s", size, units[unit])
    }

    /** Short date/time label ("23 dic 00:15") used for backups and sync entries. */
    fun formatDateTime(epochMillis: Long, locale: Locale = Locale.getDefault()): String {
        if (epochMillis <= 0L) return "—"
        return SimpleDateFormat("d MMM HH:mm", locale).format(Date(epochMillis))
    }

    /** "YYYY-MM-DDTHH:MM:SS" → "YYYY-MM-DD HH:MM" (server timestamps). */
    fun formatServerDate(raw: String?): String {
        val clean = raw?.replace('T', ' ')?.trim() ?: return ""
        return if (clean.length >= 16) clean.take(16) else clean
    }
}
