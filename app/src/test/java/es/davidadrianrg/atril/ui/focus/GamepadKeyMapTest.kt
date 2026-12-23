package es.davidadrianrg.atril.ui.focus

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GamepadKeyMapTest {

    @Test
    fun `dpad moves focus in the four directions`() {
        assertEquals(GamepadAction.UP, GamepadKeyMap.actionFor(KeyEvent.KEYCODE_DPAD_UP))
        assertEquals(GamepadAction.DOWN, GamepadKeyMap.actionFor(KeyEvent.KEYCODE_DPAD_DOWN))
        assertEquals(GamepadAction.LEFT, GamepadKeyMap.actionFor(KeyEvent.KEYCODE_DPAD_LEFT))
        assertEquals(GamepadAction.RIGHT, GamepadKeyMap.actionFor(KeyEvent.KEYCODE_DPAD_RIGHT))
        assertTrue(GamepadKeyMap.isDirectionalKey(KeyEvent.KEYCODE_DPAD_UP))
        assertTrue(GamepadKeyMap.isDirectionalKey(KeyEvent.KEYCODE_DPAD_DOWN))
        assertTrue(GamepadKeyMap.isDirectionalKey(KeyEvent.KEYCODE_DPAD_LEFT))
        assertTrue(GamepadKeyMap.isDirectionalKey(KeyEvent.KEYCODE_DPAD_RIGHT))
    }

    @Test
    fun `A enter and dpad center confirm the focused element`() {
        listOf(
            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER,
        ).forEach { code ->
            assertEquals(GamepadAction.CONFIRM, GamepadKeyMap.actionFor(code))
            assertTrue(GamepadKeyMap.isConfirmKey(code))
        }
    }

    @Test
    fun `B and Escape go back`() {
        assertEquals(GamepadAction.BACK, GamepadKeyMap.actionFor(KeyEvent.KEYCODE_BUTTON_B))
        assertEquals(GamepadAction.BACK, GamepadKeyMap.actionFor(KeyEvent.KEYCODE_ESCAPE))
        assertFalse(GamepadKeyMap.isConfirmKey(KeyEvent.KEYCODE_BUTTON_B))
    }

    @Test
    fun `bumpers switch tabs and Start opens the menu`() {
        assertEquals(GamepadAction.PREVIOUS_TAB, GamepadKeyMap.actionFor(KeyEvent.KEYCODE_BUTTON_L1))
        assertEquals(GamepadAction.NEXT_TAB, GamepadKeyMap.actionFor(KeyEvent.KEYCODE_BUTTON_R1))
        assertEquals(GamepadAction.MENU, GamepadKeyMap.actionFor(KeyEvent.KEYCODE_BUTTON_START))
        assertEquals(GamepadAction.MENU, GamepadKeyMap.actionFor(KeyEvent.KEYCODE_MENU))
        assertNull(GamepadKeyMap.actionFor(KeyEvent.KEYCODE_VOLUME_UP))
        assertFalse(GamepadKeyMap.isDirectionalKey(KeyEvent.KEYCODE_BUTTON_A))
    }
}
