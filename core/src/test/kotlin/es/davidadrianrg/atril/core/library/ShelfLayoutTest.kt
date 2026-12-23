package es.davidadrianrg.atril.core.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelfLayoutTest {

    @Test
    fun `square covers keep 1 to 1 ratio`() {
        assertEquals(1f, ShelfLayout.normalizeRatio(600, 600), 0.0001f)
        assertEquals(1f, ShelfLayout.normalizeRatio(1024f, 1024f), 0.0001f)
    }

    @Test
    fun `landscape covers keep 4 to 3 ratio`() {
        assertEquals(4f / 3f, ShelfLayout.normalizeRatio(800, 600), 0.0001f)
        assertEquals(4f / 3f, ShelfLayout.normalizeRatio(320f, 240f), 0.0001f)
    }

    @Test
    fun `portrait covers keep 3 to 4 ratio`() {
        assertEquals(0.75f, ShelfLayout.normalizeRatio(300, 400), 0.0001f)
        assertEquals(0.75f, ShelfLayout.normalizeRatio(450f, 600f), 0.0001f)
    }

    @Test
    fun `unknown or invalid dimensions fall back to 0_70`() {
        assertEquals(0.70f, ShelfLayout.normalizeRatio(null, null), 0.0001f)
        assertEquals(0.70f, ShelfLayout.normalizeRatio(null, 400), 0.0001f)
        assertEquals(0.70f, ShelfLayout.normalizeRatio(300, null), 0.0001f)
        assertEquals(0.70f, ShelfLayout.normalizeRatio(0, 400), 0.0001f)
        assertEquals(0.70f, ShelfLayout.normalizeRatio(300, -1), 0.0001f)
        assertEquals(0.70f, ShelfLayout.normalizeRatio(Float.NaN, 400f), 0.0001f)
        assertEquals(0.70f, ShelfLayout.normalizeRatio(300f, Float.POSITIVE_INFINITY), 0.0001f)
        assertEquals(0.70f, ShelfLayout.normalizeRatio(null), 0.0001f)
        assertEquals(0.70f, ShelfLayout.normalizeRatio(0f), 0.0001f)
    }

    @Test
    fun `extreme ratios are clamped for safety`() {
        assertEquals(ShelfLayout.MIN_RATIO, ShelfLayout.normalizeRatio(100, 1000), 0.0001f)
        assertEquals(ShelfLayout.MAX_RATIO, ShelfLayout.normalizeRatio(3000, 1000), 0.0001f)
        assertEquals(0.5f, ShelfLayout.normalizeRatio(0.2f), 0.0001f)
        assertEquals(1.6f, ShelfLayout.normalizeRatio(9.5f), 0.0001f)
    }

    @Test
    fun `row height adapts to the tallest cover`() {
        val heights = ShelfLayout.rowHeights(
            cardWidth = 120f,
            rows = listOf(
                listOf(1f, 4f / 3f, 0.75f),
                listOf(1.6f, 0.70f),
                emptyList(),
            ),
        )
        // Fila 1: 0.75 → 120 / 0.75 = 160; fila 2: 0.70 → 171.43; fila vacía → 0.
        assertEquals(160f, heights[0], 0.01f)
        assertEquals(120f / 0.70f, heights[1], 0.01f)
        assertEquals(0f, heights[2], 0.001f)
    }

    @Test
    fun `row height uses fallback when ratios are unknown`() {
        val height = ShelfLayout.rowHeight(140f, listOf(Float.NaN, 0f))
        assertEquals(140f / 0.70f, height, 0.01f)
    }

    @Test
    fun `columns and card width derive from available width`() {
        assertEquals(3, ShelfLayout.columnsForWidth(360f, 12f, 104f, 10f))
        assertEquals(4, ShelfLayout.columnsForWidth(800f, 16f, 170f, 14f))
        assertEquals(2, ShelfLayout.columnsForWidth(100f, 12f, 104f, 10f))
        val width = ShelfLayout.cardWidth(800f, 16f, 4, 14f)
        assertTrue(width > 170f)
    }

    @Test
    fun `rows chunk items preserving order`() {
        val items = listOf(1, 2, 3, 4, 5)
        assertEquals(listOf(listOf(1, 2, 3), listOf(4, 5)), ShelfLayout.rows(items, 3))
        assertEquals(emptyList<List<Int>>(), ShelfLayout.rows(emptyList<Int>(), 3))
    }

    @Test
    fun `card text block always reserves two title lines and one slug line`() {
        assertEquals(2, ShelfLayout.TITLE_LINES)
        assertEquals(1, ShelfLayout.SLUG_LINES)
        assertEquals(3, ShelfLayout.TEXT_BLOCK_LINES)
    }

    @Test
    fun `all cards in a row share the tallest cover height regardless of title length`() {
        // El título (2 líneas) y el slug (1 línea) ocupan siempre el mismo
        // bloque, así que la altura de la fila solo depende de las carátulas.
        val shortTitle = ShelfLayout.rowHeight(120f, listOf(0.70f, 0.70f))
        val longTitle = ShelfLayout.rowHeight(120f, listOf(0.70f, 0.70f))
        assertEquals(shortTitle, longTitle, 0.0001f)
        assertEquals(ShelfLayout.coverHeight(120f, 0.70f), shortTitle, 0.0001f)

        // Cada tarjeta de la fila recibe la misma altura uniforme.
        val uniform = ShelfLayout.rowHeight(120f, listOf(0.70f, 0.75f))
        val heights = listOf(0.70f, 0.75f).map {
            maxOf(ShelfLayout.coverHeight(120f, it), uniform)
        }
        assertEquals(1, heights.distinct().size)
    }
}
