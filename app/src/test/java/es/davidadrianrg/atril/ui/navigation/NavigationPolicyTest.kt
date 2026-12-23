package es.davidadrianrg.atril.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationPolicyTest {

    @Test
    fun `shelf is the first item in the bottom navigation`() {
        assertEquals(Screen.Shelf, bottomNavItems.first())
        assertEquals(
            listOf(
                Screen.Shelf,
                Screen.Library,
                Screen.Platforms,
                Screen.Downloads,
                Screen.Sync,
                Screen.Config,
            ),
            bottomNavItems,
        )
    }

    @Test
    fun `shelf is the start destination after onboarding`() {
        assertEquals(Screen.Shelf.route, startDestinationFor(needsOnboarding = false))
        assertEquals(Screen.Config.route, startDestinationFor(needsOnboarding = true))
    }

    @Test
    fun `sync tab is hidden when save sync is disabled`() {
        assertTrue(visibleNavItems(saveSyncEnabled = true).contains(Screen.Sync))
        val disabled = visibleNavItems(saveSyncEnabled = false)
        assertFalse(disabled.contains(Screen.Sync))
        assertEquals(bottomNavItems.size - 1, disabled.size)
        assertEquals(Screen.Shelf, disabled.first())
    }
}
