package es.davidadrianrg.atril.desktop

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import es.davidadrianrg.atril.core.library.ShelfLayout
import es.davidadrianrg.atril.core.remote.RomBrowse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileInputStream

/**
 * Portada con caché de disco (CoverCache) y decodificación en IO.
 * El ratio se recibe como parámetro: la biblioteca usa la MEDIANA de las
 * portadas de la vista para un grid uniforme (igual que Android; ver
 * references/compose-ui-notes.md — nunca sizing por card).
 */
@Composable
fun CoverImage(
    coverUrl: String?,
    pathCover: String?,
    serverUrl: String,
    aspectRatio: Float = 2f / 3f,
    contentScale: ContentScale = ContentScale.Crop,
) {
    // Las rutas de RomM pueden contener espacios («007 - Nightfire»): se
    // codifican para que la descarga de la portada no falle.
    val url = resolveMediaUrl(coverUrl, pathCover, serverUrl)?.replace(" ", "%20")
    if (url != null) {
        val bitmap = produceCover(url)
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = contentScale,
                modifier = Modifier.fillMaxWidth().aspectRatio(aspectRatio),
            )
        } else {
            CoverPlaceholder(aspectRatio)
        }
    } else {
        CoverPlaceholder(aspectRatio)
    }
}

/** Resuelve una URL absoluta o una ruta relativa del servidor RomM. */
fun resolveMediaUrl(absoluteUrl: String?, relativePath: String?, serverUrl: String): String? =
    RomBrowse.resolveMediaUrl(absoluteUrl, relativePath, serverUrl)

@Composable
private fun CoverPlaceholder(aspectRatio: Float) {
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            AppIcons.Gamepad,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(32.dp),
        )
    }
}

/** Estado medido de una portada de la Estantería. */
data class ShelfCoverState(
    val bitmap: ImageBitmap?,
    val ratio: Float,
)

/**
 * Mide el ratio real de la portada de la Estantería (ancho/alto intrínseco
 * del bitmap decodificado). Guarda el resultado en [ratioCache] por URL para
 * que al hacer scroll y volver a la tarjeta no se vea el tamaño de respaldo.
 */
@Composable
fun rememberShelfCover(
    coverUrl: String?,
    pathCover: String?,
    serverUrl: String,
    ratioCache: MutableMap<String, Float>,
): ShelfCoverState {
    val url = resolveMediaUrl(coverUrl, pathCover, serverUrl)?.replace(" ", "%20")
    val bitmap = if (url != null) produceCover(url) else null
    val measured = bitmap?.let { ShelfLayout.normalizeRatio(it.width, it.height) }
    val ratio = measured ?: url?.let { ratioCache[it] } ?: ShelfLayout.FALLBACK_RATIO
    LaunchedEffect(url, measured) {
        if (url != null && measured != null) ratioCache[url] = measured
    }
    return ShelfCoverState(bitmap = bitmap, ratio = ratio)
}

/**
 * Portada de la Estantería a su proporción real, mostrada completa
 * (ContentScale.Fit) y con placeholder + nombre si aún no hay imagen.
 */
@Composable
fun ShelfCoverImage(
    cover: ShelfCoverState,
    gameName: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(cover.ratio)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        val bitmap = cover.bitmap
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = gameName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                gameName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(8.dp),
            )
        }
    }
}

@Composable
fun produceCover(url: String): ImageBitmap? {
    // Carga async: caché LRU en disco (CoverCache) + decodificación en IO.
    val bitmap by produceState<ImageBitmap?>(null, url) {
        withContext(Dispatchers.IO) {
            val cached = CoverCache.fetch(url)
            if (cached != null) {
                runCatching {
                    FileInputStream(cached).use { input -> value = loadImageBitmap(input) }
                }
            }
        }
    }
    return bitmap
}

/**
 * Ratio (w/h) mediano de las portadas de una lista de juegos: se decodifican
 * en IO las primeras [sample] portadas (vía caché de disco) y se calcula la
 * mediana. Mientras no haya muestra suficiente devuelve el default 2:3.
 */
@Composable
fun rememberMedianCoverRatio(cards: List<GameCard>, serverUrl: String, sample: Int = 24): Float {
    val ratio by produceState(2f / 3f, cards, serverUrl) {
        val urls = cards.take(sample).mapNotNull { resolveMediaUrl(it.rep.urlCover, it.rep.pathCoverLarge, serverUrl) }
        if (urls.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                val ratios = urls.mapNotNull { url ->
                    runCatching {
                        CoverCache.fetch(url)?.let { f ->
                            FileInputStream(f).use { loadImageBitmap(it) }.let { bmp ->
                                if (bmp.height > 0) bmp.width.toFloat() / bmp.height.toFloat() else null
                            }
                        }
                    }.getOrNull()
                }
                if (ratios.isNotEmpty()) {
                    val sorted = ratios.sorted()
                    value = sorted[sorted.size / 2].coerceIn(0.5f, 1.2f)
                }
            }
        }
    }
    return ratio
}
