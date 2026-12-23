@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package es.davidadrianrg.atril.desktop

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Mismo lenguaje de foco que Android para teclado en escritorio: borde de
 * 2,5 dp con colorScheme.primary, tinte sutil del contenido y una escala
 * ligera. El clic con ratón también sincroniza el foco con lo pulsado y el
 * listado hace scroll automático para mantener visible el elemento enfocado.
 */
@Composable
fun Modifier.desktopFocusVisual(
    shape: Shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    borderWidth: Dp = 2.5.dp,
    scale: Float = 1.04f,
    tintAlpha: Float = 0.14f,
    focusRequester: FocusRequester? = null,
    observeDescendants: Boolean = false,
    interactionSource: InteractionSource? = null,
): Modifier = composed {
    val colors = MaterialTheme.colorScheme
    val ownRequester = remember { FocusRequester() }
    val requester = focusRequester ?: ownRequester
    var directFocused by remember { mutableStateOf(false) }
    val interactionFocusedState = if (interactionSource != null) {
        interactionSource.collectIsFocusedAsState()
    } else {
        null
    }
    val focused = directFocused || interactionFocusedState?.value == true
    val animatedScale by animateFloatAsState(
        targetValue = if (focused) scale else 1f,
        animationSpec = tween(durationMillis = 130),
        label = "desktopFocusScale",
    )
    val bringIntoView = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    androidx.compose.runtime.LaunchedEffect(focused) {
        if (focused) scope.launch { runCatching { bringIntoView.bringIntoView() } }
    }

    this
        .focusRequester(requester)
        .bringIntoViewRequester(bringIntoView)
        .onFocusChanged { state ->
            directFocused = if (observeDescendants) state.hasFocus else state.isFocused
        }
        .pointerInput(requester) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.type == PointerEventType.Press) {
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
                Modifier.desktopFocusOverlay(shape, colors.primary, borderWidth, tintAlpha)
            } else {
                Modifier
            }
        )
}

private fun Modifier.desktopFocusOverlay(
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
            clipPath(path) { drawRect(alphaColor) }
            drawPath(path, color, style = Stroke(width = stroke))
        }
        is Outline.Rectangle -> {
            drawRect(alphaColor)
            val half = stroke / 2f
            drawRect(
                color = color,
                topLeft = Offset(half, half),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(width = stroke),
            )
        }
        else -> {
            drawRect(alphaColor)
            drawRect(color, style = Stroke(width = stroke))
        }
    }
}
