package es.davidadrianrg.atril.core.library

import es.davidadrianrg.atril.domain.model.DownloadStatus
import es.davidadrianrg.atril.domain.model.IgdbMetadata
import es.davidadrianrg.atril.domain.model.Rom
import es.davidadrianrg.atril.domain.model.RomFile
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryQueryTest {

    private fun rom(
        id: Int,
        name: String,
        size: Long = 0L,
        regions: List<String> = emptyList(),
        year: Long? = null,
        rating: Double? = null,
        igdbId: Int? = null,
        files: List<String>? = null,
        platform: String = "snes",
    ) = Rom(
        id = id,
        name = name,
        fileName = "$name.rom",
        fileSizeBytes = size,
        platformId = 1,
        platformSlug = platform,
        coverUrlSmall = null,
        coverUrlLarge = null,
        files = (files ?: listOf("$name.rom")).map { RomFile(it, size) },
        isMulti = false,
        revision = null,
        regions = regions,
        igdbId = igdbId,
        igdbMetadata = if (year == null && rating == null) null
        else IgdbMetadata(totalRating = rating, firstReleaseDate = year),
    )

    // ── Agrupado multi-disco y estado ────────────────────────────────────

    private val disc1 = rom(
        id = 101,
        name = "Metal Gear Solid: The Twin Snakes",
        igdbId = 4006,
        files = listOf("Metal Gear Solid - The Twin Snakes (Europe) (Disc 1).rvz"),
    )
    private val disc2 = rom(
        id = 102,
        name = "Metal Gear Solid: The Twin Snakes",
        igdbId = 4006,
        files = listOf("Metal Gear Solid - The Twin Snakes (Europe) (Disc 2).rvz"),
    )
    private val complete = rom(
        id = 103,
        name = "Metal Gear Solid: The Twin Snakes",
        igdbId = 4006,
        files = listOf(
            "Metal Gear Solid - The Twin Snakes (Europe) (Disc 1).rvz",
            "Metal Gear Solid - The Twin Snakes (Europe) (Disc 2).rvz",
        ),
    )

    @Test
    fun `multi-disc entries collapse into one card with superset groupRomIds`() {
        val entries = LibraryQuery.group(
            listOf(disc1, disc2, complete),
            RomLibraryAdapter,
            downloadedIds = emptySet(),
        )
        assertEquals(1, entries.size)
        val entry = entries.single()
        assertEquals(103, entry.rom.id)
        assertEquals(2, entry.discCount)
        assertEquals(listOf(103), entry.groupRomIds)
        assertEquals(setOf(101, 102, 103), entry.allRomIds.toSet())
    }

    @Test
    fun `split discs without combined entry both belong to groupRomIds`() {
        val entry = LibraryQuery.group(listOf(disc1, disc2), RomLibraryAdapter, emptySet()).single()
        assertEquals(setOf(101, 102), entry.groupRomIds.toSet())
        assertEquals(2, entry.discCount)
    }

    @Test
    fun `status is DOWNLOADED only when every groupRomId is downloaded`() {
        val partial = LibraryQuery.group(listOf(disc1, disc2), RomLibraryAdapter, setOf(101)).single()
        assertEquals(DownloadStatus.NOT_DOWNLOADED, partial.status)

        val done = LibraryQuery.group(listOf(disc1, disc2), RomLibraryAdapter, setOf(101, 102)).single()
        assertEquals(DownloadStatus.DOWNLOADED, done.status)
    }

    @Test
    fun `status is DOWNLOADING when any groupRomId is downloading`() {
        val entry = LibraryQuery.group(
            listOf(disc1, disc2),
            RomLibraryAdapter,
            downloadedIds = emptySet(),
            downloadingIds = setOf(102),
        ).single()
        assertEquals(DownloadStatus.DOWNLOADING, entry.status)
    }

    @Test
    fun `status is NOT_DOWNLOADED without downloaded or downloading ids`() {
        val entry = LibraryQuery.group(listOf(disc1), RomLibraryAdapter, emptySet()).single()
        assertEquals(DownloadStatus.NOT_DOWNLOADED, entry.status)
    }

    // ── Filtro de región, búsqueda y estado ──────────────────────────────

    @Test
    fun `region filter is case-insensitive and keeps matching games`() {
        val usa = rom(1, "Chrono Trigger", regions = listOf("USA"))
        val eur = rom(2, "Terranigma", regions = listOf("Europe"))
        val entries = LibraryQuery.query(
            listOf(usa, eur),
            RomLibraryAdapter,
            downloadedIds = emptySet(),
            region = "europe",
        )
        assertEquals(listOf(2), entries.map { it.rom.id })
    }

    @Test
    fun `region filter excludes games without that region`() {
        val usa = rom(1, "Chrono Trigger", regions = listOf("USA"))
        val eur = rom(2, "Terranigma", regions = listOf("Europe"))
        val entries = LibraryQuery.query(
            listOf(usa, eur),
            RomLibraryAdapter,
            downloadedIds = emptySet(),
            region = "Japan",
        )
        assertEquals(emptyList<Int>(), entries.map { it.rom.id })
    }

    @Test
    fun `status filter separates downloaded from missing`() {
        val a = rom(1, "Alpha")
        val b = rom(2, "Beta")
        val roms = listOf(a, b)
        val missing = LibraryQuery.query(
            roms, RomLibraryAdapter, downloadedIds = setOf(1),
            filter = LibraryFilter.MISSING,
        )
        assertEquals(listOf(2), missing.map { it.rom.id })

        val downloaded = LibraryQuery.query(
            roms, RomLibraryAdapter, downloadedIds = setOf(1),
            filter = LibraryFilter.DOWNLOADED,
        )
        assertEquals(listOf(1), downloaded.map { it.rom.id })
    }

    @Test
    fun `search filters by name case-insensitively`() {
        val roms = listOf(rom(1, "Super Mario World"), rom(2, "Chrono Trigger"))
        val entries = LibraryQuery.query(
            roms, RomLibraryAdapter, emptySet(), search = "  mario ",
        )
        assertEquals(listOf(1), entries.map { it.rom.id })
    }

    // ── Los 8 órdenes ────────────────────────────────────────────────────

    private val sortable = listOf(
        rom(1, "Beta", size = 200, year = 1995, rating = 8.0),
        rom(2, "Alpha", size = 300, year = 1990, rating = 9.5),
        rom(3, "Gamma", size = 100, year = 2000, rating = 7.0),
    )

    private fun idsSorted(sort: LibrarySort): List<Int> =
        LibraryQuery.query(sortable, RomLibraryAdapter, emptySet(), sort = sort).map { it.rom.id }

    @Test
    fun `sort NAME_ASC and NAME_DESC`() {
        assertEquals(listOf(2, 1, 3), idsSorted(LibrarySort.NAME_ASC))
        assertEquals(listOf(3, 1, 2), idsSorted(LibrarySort.NAME_DESC))
    }

    @Test
    fun `sort SIZE_DESC and SIZE_ASC`() {
        assertEquals(listOf(2, 1, 3), idsSorted(LibrarySort.SIZE_DESC))
        assertEquals(listOf(3, 1, 2), idsSorted(LibrarySort.SIZE_ASC))
    }

    @Test
    fun `sort YEAR_DESC and YEAR_ASC`() {
        assertEquals(listOf(3, 1, 2), idsSorted(LibrarySort.YEAR_DESC))
        assertEquals(listOf(2, 1, 3), idsSorted(LibrarySort.YEAR_ASC))
    }

    @Test
    fun `sort RATING_DESC and RATING_ASC`() {
        assertEquals(listOf(2, 1, 3), idsSorted(LibrarySort.RATING_DESC))
        assertEquals(listOf(3, 1, 2), idsSorted(LibrarySort.RATING_ASC))
    }

    @Test
    fun `missing metadata sorts last in YEAR_ASC and first in YEAR_DESC`() {
        val noYear = rom(4, "Delta", year = null)
        val withYear = rom(5, "Epsilon", year = 1999)
        val asc = LibraryQuery.query(
            listOf(noYear, withYear), RomLibraryAdapter, emptySet(), sort = LibrarySort.YEAR_ASC,
        ).map { it.rom.id }
        assertEquals(listOf(5, 4), asc)

        val desc = LibraryQuery.query(
            listOf(noYear, withYear), RomLibraryAdapter, emptySet(), sort = LibrarySort.YEAR_DESC,
        ).map { it.rom.id }
        assertEquals(listOf(5, 4), desc)
    }

    @Test
    fun `apply filters and sorts already grouped entries without regrouping`() {
        val entries = LibraryQuery.group(sortable, RomLibraryAdapter, downloadedIds = setOf(2))
        val result = LibraryQuery.apply(
            entries,
            RomLibraryAdapter,
            sort = LibrarySort.NAME_ASC,
            filter = LibraryFilter.MISSING,
        )
        assertEquals(listOf(1, 3), result.map { it.rom.id })
    }
}
