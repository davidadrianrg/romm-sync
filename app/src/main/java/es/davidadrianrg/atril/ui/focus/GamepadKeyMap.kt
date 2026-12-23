package es.davidadrianrg.atril.ui.focus

import android.view.KeyEvent

/** Acciones que el mando puede disparar sobre la navegación y el foco. */
enum class GamepadAction {
    UP,
    DOWN,
    LEFT,
    RIGHT,
    CONFIRM,
    BACK,
    PREVIOUS_TAB,
    NEXT_TAB,
    MENU,
}

/**
 * Mapa puro de códigos de tecla de mando/teclado a acciones de la app.
 * Se usa en las pruebas JVM para fijar el contrato del mapa de botones sin
 * depender de un dispositivo; los códigos son los nativos de Android.
 */
object GamepadKeyMap {
    fun actionFor(keyCode: Int): GamepadAction? = when (keyCode) {
        KeyEvent.KEYCODE_DPAD_UP -> GamepadAction.UP
        KeyEvent.KEYCODE_DPAD_DOWN -> GamepadAction.DOWN
        KeyEvent.KEYCODE_DPAD_LEFT -> GamepadAction.LEFT
        KeyEvent.KEYCODE_DPAD_RIGHT -> GamepadAction.RIGHT
        KeyEvent.KEYCODE_BUTTON_A,
        KeyEvent.KEYCODE_ENTER,
        KeyEvent.KEYCODE_DPAD_CENTER,
        KeyEvent.KEYCODE_NUMPAD_ENTER,
        -> GamepadAction.CONFIRM
        KeyEvent.KEYCODE_BUTTON_B,
        KeyEvent.KEYCODE_ESCAPE,
        -> GamepadAction.BACK
        KeyEvent.KEYCODE_BUTTON_L1 -> GamepadAction.PREVIOUS_TAB
        KeyEvent.KEYCODE_BUTTON_R1 -> GamepadAction.NEXT_TAB
        KeyEvent.KEYCODE_BUTTON_START,
        KeyEvent.KEYCODE_MENU,
        -> GamepadAction.MENU
        else -> null
    }

    /** Teclas que confirman/activan el elemento enfocado. */
    fun isConfirmKey(keyCode: Int): Boolean = actionFor(keyCode) == GamepadAction.CONFIRM

    /** Teclas de dirección física (D-pad, stick y flechas de teclado). */
    fun isDirectionalKey(keyCode: Int): Boolean = when (actionFor(keyCode)) {
        GamepadAction.UP,
        GamepadAction.DOWN,
        GamepadAction.LEFT,
        GamepadAction.RIGHT,
        -> true
        else -> false
    }
}
