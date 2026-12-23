package es.davidadrianrg.atril.core.library

/**
 * Lógica pura de maquetación de la Estantería, compartida por Android y
 * escritorio.
 *
 * Cada carátula se dimensiona con su proporción real (ancho/alto); el ratio
 * se normaliza con un clamp de seguridad y se cae a [FALLBACK_RATIO] cuando
 * la imagen no existe o aún no se conocen sus dimensiones. Inspirado en el
 * concepto de shelf del frontend Jump (solo comportamiento, sin código).
 */
object ShelfLayout {

    /** Proporción de respaldo (retrato ~10:14) cuando no hay carátula medida. */
    const val FALLBACK_RATIO = 0.70f

    /** Clamp de seguridad para carátulas extremadamente altas/anchas. */
    const val MIN_RATIO = 0.5f
    const val MAX_RATIO = 1.6f

    /** Ratio ancho/alto a partir de dimensiones en píxeles (Int, Float…). */
    fun normalizeRatio(width: Number?, height: Number?): Float {
        if (width == null || height == null) return FALLBACK_RATIO
        val w = width.toFloat()
        val h = height.toFloat()
        if (!w.isFinite() || !h.isFinite() || w <= 0f || h <= 0f) {
            return FALLBACK_RATIO
        }
        return clampRatio(w / h)
    }

    /** Normaliza un ratio ya calculado; inválido o desconocido → fallback. */
    fun normalizeRatio(raw: Float?): Float {
        if (raw == null || !raw.isFinite() || raw <= 0f) return FALLBACK_RATIO
        return clampRatio(raw)
    }

    /** Aplica el clamp de seguridad a un ratio válido. */
    fun clampRatio(raw: Float): Float =
        if (!raw.isFinite() || raw <= 0f) FALLBACK_RATIO else raw.coerceIn(MIN_RATIO, MAX_RATIO)

    /** Alto de la carátula (en dp) para un ancho de tarjeta y un ratio dados. */
    fun coverHeight(cardWidth: Float, ratio: Float): Float {
        if (!cardWidth.isFinite() || cardWidth <= 0f) return 0f
        return cardWidth / normalizeRatio(ratio)
    }

    /** Alto de fila: se adapta a la carátula más alta de la fila. */
    fun rowHeight(cardWidth: Float, ratios: List<Float>): Float =
        ratios.maxOfOrNull { coverHeight(cardWidth, it) } ?: 0f

    /** Líneas reservadas para el título en cada tarjeta (siempre 2). */
    const val TITLE_LINES = 2

    /** Líneas reservadas para el slug/plataforma en cada tarjeta (siempre 1). */
    const val SLUG_LINES = 1

    /** Líneas totales del bloque de texto que reserva cada tarjeta. */
    const val TEXT_BLOCK_LINES = TITLE_LINES + SLUG_LINES

    /** Alto de cada fila para una lista de ratios agrupada en columnas. */
    fun rowHeights(cardWidth: Float, rows: List<List<Float>>): List<Float> =
        rows.map { rowHeight(cardWidth, it) }

    /**
     * Nº de columnas que caben en el ancho disponible respetando el padding
     * horizontal, el hueco entre tarjetas y un ancho mínimo por tarjeta.
     */
    fun columnsForWidth(
        availableWidthDp: Float,
        horizontalPaddingDp: Float,
        minCardWidthDp: Float,
        spacingDp: Float,
        minColumns: Int = 2,
    ): Int {
        val floor = minColumns.coerceAtLeast(1)
        val usable = availableWidthDp - 2f * horizontalPaddingDp
        if (!usable.isFinite() || usable <= 0f || minCardWidthDp <= 0f) return floor
        val fits = ((usable + spacingDp) / (minCardWidthDp + spacingDp)).toInt()
        return fits.coerceAtLeast(floor)
    }

    /** Ancho de cada tarjeta (en dp) una vez fijadas las columnas. */
    fun cardWidth(
        availableWidthDp: Float,
        horizontalPaddingDp: Float,
        columns: Int,
        spacingDp: Float,
    ): Float {
        val usable = availableWidthDp - 2f * horizontalPaddingDp
        if (!usable.isFinite() || usable <= 0f) return 0f
        val n = columns.coerceAtLeast(1)
        return ((usable - spacingDp * (n - 1)) / n).coerceAtLeast(0f)
    }

    /** Agrupa los elementos en filas de como máximo [columns] elementos. */
    fun <T> rows(items: List<T>, columns: Int): List<List<T>> {
        if (items.isEmpty()) return emptyList()
        return items.chunked(columns.coerceAtLeast(1))
    }
}
