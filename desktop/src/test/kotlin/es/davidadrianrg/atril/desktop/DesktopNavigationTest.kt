package es.davidadrianrg.atril.desktop

import org.junit.Assert.assertEquals
import org.junit.Test

class DesktopNavigationTest {

    @Test
    fun `shelf is first in the desktop rail`() {
        assertEquals(Section.SHELF, DesktopNav.railSections.first())
        assertEquals(
            listOf(
                Section.SHELF,
                Section.PLATFORMS,
                Section.LIBRARY,
                Section.DOWNLOADS,
                Section.SAVES,
                Section.SETTINGS,
            ),
            DesktopNav.railSections,
        )
    }

    @Test
    fun `desktop starts on the shelf section`() {
        assertEquals(Section.SHELF, DesktopNav.initialSection)
    }

    @Test
    fun `section enum order matches the rail so keyboard shortcuts are coherent`() {
        assertEquals(DesktopNav.railSections, Section.entries.toList())
    }
}
