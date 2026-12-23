@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package es.davidadrianrg.atril.ui.focus

import android.view.KeyEvent
import android.view.View
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Foco visible inequívoco para Android (mando, teclado y toque):
 *  - borde de 2,5 dp con colorScheme.primary,
 *  - tinte sutil del contenido con el color primario,
 *  - escala ligera del elemento enfocado.
 * Además pide el foco al pulsar con el dedo (el toque sincroniza el foco)
 * y hace scroll automático para mantener visible el elemento enfocado.
 */
@Composable
fun Modifier.atrilFocusVisual(
    shape: Shape,
    borderWidth: Dp = 2.5.dp,
    scale: Float = 1.04f,
    tintAlpha: Float = 0.14f,
    focusRequester: FocusRequester? = null,
): Modifier = composed {
    val colors = MaterialTheme.colorScheme
    val ownRequester = remember { FocusRequester() }
    val requester = focusRequester ?: ownRequester
    var focused by remember { mutableStateOf(false) }
    val animatedScale by animateFloatAsState(
        targetValue = if (focused) scale else 1f,
        animationSpec = tween(durationMillis = 130),
        label = "atrilFocusScale",
    )
    val bringIntoView = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()

    this
        .focusRequester(requester)
        .bringIntoViewRequester(bringIntoView)
        .onFocusChanged { state ->
            val nowFocused = state.isFocused
            if (nowFocused && !focused) {
                scope.launch {
                    runCatching { bringIntoView.bringIntoView() }
                }
            }
            focused = nowFocused
        }
        .pointerInput(requester) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.type == PointerEventType.Press) {
                        // El toque con dedo sincroniza el foco con lo pulsado.
                        runCatching { requester.requestFocus() }
                    }
                }
            }
        }
        .graphicsLayer {
            scaleX = animatedScale
            scaleY = animatedScale
        }
        .then(
            if (focused) {
                Modifier.focusOverlay(shape, colors.primary, borderWidth, tintAlpha)
            } else {
                Modifier
            }
        )
}

private fun Modifier.focusOverlay(
    shape: Shape,
    color: Color,
    borderWidth: Dp,
    tintAlpha: Float,
): Modifier = drawWithContent {
    drawContent()
    val stroke = borderWidth.toPx()
    val alphaColor = color.copy(alpha = tintAlpha)
    when (val outline = shape.createOutline(size, layoutDirection, this)) {
        is Outline.Rounded -> {
            val path = Path().apply { addRoundRect(outline.roundRect) }
            clipPath(path) {
                drawRect(alphaColor)
            }
            drawPath(path, color, style = Stroke(width = stroke))
        }
        is Outline.Rectangle -> {
            drawRect(alphaColor)
            val half = stroke / 2f
            drawRect(
                color = color,
                topLeft = androidx.compose.ui.geometry.Offset(half, half),
                size = androidx.compose.ui.geometry.Size(
                    size.width - stroke,
                    size.height - stroke,
                ),
                style = Stroke(width = stroke),
            )
        }
        else -> {
            drawRect(alphaColor)
            drawRect(color, style = Stroke(width = stroke))
        }
    }
}

/** Espera a que el árbol esté compuesto y pide el foco sin fallar si aún no existe. */
suspend fun requestFocusWhenReady(requester: FocusRequester, attempts: Int = 10) {
    repeat(attempts) {
        withFrameNanos { }
        val requested = runCatching { requester.requestFocus() }.isSuccess
        if (requested) return
        delay(32)
    }
}

/** Foco inicial de una pantalla u hoja: se dispara una vez cuando la clave cambia. */
@Composable
fun InitialFocusEffect(requester: FocusRequester, key: Any?, enabled: Boolean = true) {
    LaunchedEffect(key, enabled) {
        if (enabled) requestFocusWhenReady(requester)
    }
}

/**
 * Mapa de botones (documentado también en README):
 *  - D-pad / stick (KEYCODE_DPAD_*): mueve el foco (arriba/abajo/izquierda/derecha).
 *  - A (KEYCODE_BUTTON_A) / Enter / DPAD_CENTER: activa el elemento enfocado.
 *  - B (KEYCODE_BUTTON_B) / Esc: vuelve o cierra la hoja/diálogo.
 *  - LB / RB (KEYCODE_BUTTON_L1 / R1): pestaña anterior / siguiente.
 *  - Start (KEYCODE_BUTTON_START): abre Ajustes (o vuelve a Estantería si ya estás en Ajustes).
 */
@Composable
fun Modifier.gamepadNavigation(
    onBack: (() -> Unit)? = null,
    onPreviousTab: (() -> Unit)? = null,
    onNextTab: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null,
    directional: Boolean = true,
): Modifier {
    val focusManager = LocalFocusManager.current
    val view = LocalView.current
    val backDispatcher = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current
        ?.onBackPressedDispatcher
    return this
        .onPreviewKeyEvent { event ->
            val code = event.nativeKeyEvent.keyCode
            val down = event.type == KeyEventType.KeyDown
            when {
                code == KeyEvent.KEYCODE_BUTTON_B || code == KeyEvent.KEYCODE_ESCAPE -> {
                    if (down) {
                        if (onBack != null) onBack.invoke()
                        else backDispatcher?.onBackPressed()
                    }
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_L1 && onPreviousTab != null -> {
                    if (down) onPreviousTab.invoke()
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_R1 && onNextTab != null -> {
                    if (down) onNextTab.invoke()
                    true
                }
                (code == KeyEvent.KEYCODE_BUTTON_START || code == KeyEvent.KEYCODE_MENU) &&
                    onMenu != null -> {
                    if (down) onMenu.invoke()
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_A -> {
                    if (down) {
                        // Los botones Compose ya reaccionan a DPAD_CENTER/Enter;
                        // traducimos A para que active exactamente el foco actual.
                        dispatchConfirmToView(view)
                    }
                    true
                }
                else -> false
            }
        }
        .then(
            if (directional) {
                Modifier.onKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown || event.isCtrlPressed) return@onKeyEvent false
                    val direction = when (event.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_UP -> FocusDirection.Up
                        KeyEvent.KEYCODE_DPAD_DOWN -> FocusDirection.Down
                        KeyEvent.KEYCODE_DPAD_LEFT -> FocusDirection.Left
                        KeyEvent.KEYCODE_DPAD_RIGHT -> FocusDirection.Right
                        else -> null
                    }
                    if (direction != null) {
                        focusManager.moveFocus(direction)
                        true
                    } else {
                        false
                    }
                }
            } else {
                Modifier
            }
        )
}

private fun dispatchConfirmToView(view: View) {
    val down = KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER)
    val up = KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER)
    view.dispatchKeyEvent(down)
    view.dispatchKeyEvent(up)
}

/** Captura la vista y el FocusManager de la ventana del diálogo (el diálogo es otra ventana). */
@Composable
private fun CaptureDialogLocals(
    onView: (View) -> Unit,
    onFocusManager: (FocusManager) -> Unit,
) {
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    androidx.compose.runtime.SideEffect {
        onView(view)
        onFocusManager(focusManager)
    }
}

/**
 * AlertDialog con navegación de mando: captura los locals de la ventana del
 * diálogo para que A/Enter/DPAD_CENTER actúen sobre el foco, B/Esc cierren y
 * D-pad/teclas de dirección muevan el foco dentro del diálogo. El foco inicial
 * cae en el primer elemento enfocable (el botón de confirmación).
 */
@Composable
fun AtrilAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
) {
    var dialogView by remember { mutableStateOf<View?>(null) }
    var dialogFocusManager by remember { mutableStateOf<FocusManager?>(null) }
    LaunchedEffect(dialogFocusManager) {
        val fm = dialogFocusManager ?: return@LaunchedEffect
        withFrameNanos { }
        // Mueve el foco al primer elemento enfocable del diálogo.
        runCatching { fm.moveFocus(FocusDirection.Next) }
    }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            CaptureDialogLocals(
                onView = { dialogView = it },
                onFocusManager = { dialogFocusManager = it },
            )
            confirmButton()
        },
        modifier = modifier
            .onPreviewKeyEvent { event ->
                val code = event.nativeKeyEvent.keyCode
                val down = event.type == KeyEventType.KeyDown
                when {
                    code == KeyEvent.KEYCODE_BUTTON_B || code == KeyEvent.KEYCODE_ESCAPE -> {
                        if (down) onDismissRequest()
                        true
                    }
                    code == KeyEvent.KEYCODE_BUTTON_A -> {
                        if (down) dialogView?.let { dispatchConfirmToView(it) }
                        true
                    }
                    else -> false
                }
            }
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val direction = when (event.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP -> FocusDirection.Up
                    KeyEvent.KEYCODE_DPAD_DOWN -> FocusDirection.Down
                    KeyEvent.KEYCODE_DPAD_LEFT -> FocusDirection.Left
                    KeyEvent.KEYCODE_DPAD_RIGHT -> FocusDirection.Right
                    else -> null
                }
                if (direction != null) {
                    dialogFocusManager?.moveFocus(direction)
                    true
                } else {
                    false
                }
            },
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        properties = properties,
    )
}
