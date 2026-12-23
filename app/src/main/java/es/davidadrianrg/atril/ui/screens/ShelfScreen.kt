package es.davidadrianrg.atril.ui.screens

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import es.davidadrianrg.atril.AtrilApplication
import es.davidadrianrg.atril.core.i18n.tr
import es.davidadrianrg.atril.core.library.ShelfLayout
import es.davidadrianrg.atril.data.local.ServerConfig
import es.davidadrianrg.atril.ui.focus.InitialFocusEffect
import es.davidadrianrg.atril.ui.focus.atrilFocusVisual
import es.davidadrianrg.atril.ui.focus.requestFocusWhenReady
import es.davidadrianrg.atril.ui.viewmodel.ShelfItem
import es.davidadrianrg.atril.ui.viewmodel.ShelfViewModel

/**
 * Estantería: todos los juegos descargados, agrupados por juego y apoyados
 * sobre baldas con los colores del tema Material 3 (claro y oscuro). Cada
 * carátula conserva su proporción real y se muestra completa; el detalle se
 * abre dentro de la propia pestaña (no navega a Biblioteca).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShelfScreen() {
    val context = LocalContext.current
    val container = (context.applicationContext as AtrilApplication).container
    val viewModel: ShelfViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                ShelfViewModel(
                    romRepository = container.romRepository,
                    romDao = container.romDao,
                    libraryStore = container.libraryStore,
                    settingsRepository = container.settingsRepository,
                )
            }
        }
    )

    val items by viewModel.items.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val settings by container.settingsRepository.settings.collectAsState(
        initial = ServerConfig("", "", "", 2)
    )
    val saveSyncEnabled by container.settingsRepository.saveSyncEnabled
        .collectAsState(initial = false)

    var selectedRomId by remember { mutableStateOf<Int?>(null) }
    var pendingDelete by remember { mutableStateOf<ShelfItem?>(null) }
    var platformFilter by remember { mutableStateOf<String?>(null) }
    // Ratios ya medidos por URL: al hacer scroll y volver a una tarjeta no
    // se recoloca con el ratio de respaldo.
    val ratioCache = remember { mutableStateMapOf<String, Float>() }
    val selected = items.firstOrNull { it.rom.id == selectedRomId }

    val platformsInShelf = remember(items) {
        items.map { it.rom.platformSlug to it.platformLabel }
            .distinctBy { it.first }
            .sortedBy { it.second }
    }
    LaunchedEffect(platformsInShelf) {
        if (platformFilter != null && platformsInShelf.none { it.first == platformFilter }) {
            platformFilter = null
        }
    }
    val visibleItems = items.filter {
        platformFilter == null || it.rom.platformSlug == platformFilter
    }

    // Foco con mando/teclado: un FocusRequester por tarjeta para poder
    // enfocar la primera al entrar y devolver el foco a la que abrió la hoja.
    val focusRequesters = remember { mutableMapOf<Int, FocusRequester>() }
    val initialFocusDone = remember { mutableStateOf(false) }
    var restoreFocusRomId by remember { mutableStateOf<Int?>(null) }
    val firstVisibleId = visibleItems.firstOrNull()?.rom?.id
    LaunchedEffect(firstVisibleId) {
        if (!initialFocusDone.value && firstVisibleId != null) {
            val requester = focusRequesters.getOrPut(firstVisibleId) { FocusRequester() }
            requestFocusWhenReady(requester)
            initialFocusDone.value = true
        }
    }
    LaunchedEffect(selectedRomId, pendingDelete, restoreFocusRomId) {
        if (selectedRomId == null && pendingDelete == null && restoreFocusRomId != null) {
            val id = restoreFocusRomId
            val requester = id?.let { focusRequesters[it] }
            if (requester != null) {
                requestFocusWhenReady(requester)
            }
            restoreFocusRomId = null
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                ),
            ),
    ) {
        Column(Modifier.fillMaxSize()) {
            ShelfHeader(count = visibleItems.size)

            if (platformsInShelf.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    item {
                        FilterChip(
                            selected = platformFilter == null,
                            onClick = { platformFilter = null },
                            modifier = Modifier.atrilFocusVisual(
                                shape = RoundedCornerShape(50),
                                scale = 1.05f,
                            ),
                            label = {
                                Text(
                                    tr("shelf.filter.all"),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                        )
                    }
                    items(platformsInShelf, key = { it.first }) { (slug, label) ->
                        FilterChip(
                            selected = platformFilter == slug,
                            onClick = { platformFilter = slug },
                            modifier = Modifier.atrilFocusVisual(
                                shape = RoundedCornerShape(50),
                                scale = 1.05f,
                            ),
                            label = {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            when {
                loading && items.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator() }

                items.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        tr("shelf.empty"),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                else -> BoxWithConstraints(Modifier.fillMaxSize()) {
                    val horizontalPadding = 12.dp
                    val spacing = 10.dp
                    val columns = ShelfLayout.columnsForWidth(
                        availableWidthDp = maxWidth.value,
                        horizontalPaddingDp = horizontalPadding.value,
                        minCardWidthDp = 104f,
                        spacingDp = spacing.value,
                        minColumns = 2,
                    )
                    val rows = ShelfLayout.rows(visibleItems, columns)
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = horizontalPadding,
                            end = horizontalPadding,
                            top = 4.dp,
                            bottom = 28.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(rows, key = { row -> row.first().rom.id }) { rowItems ->
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                    horizontalArrangement = Arrangement.spacedBy(spacing),
                                    verticalAlignment = Alignment.Bottom,
                                ) {
                                    rowItems.forEach { item ->
                                        val cardRequester = focusRequesters.getOrPut(item.rom.id) {
                                            FocusRequester()
                                        }
                                        ShelfCard(
                                            item = item,
                                            ratioCache = ratioCache,
                                            focusRequester = cardRequester,
                                            modifier = Modifier.weight(1f),
                                            onClick = { selectedRomId = item.rom.id },
                                        )
                                    }
                                    repeat(columns - rowItems.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                ShelfPlank()
                            }
                        }
                    }
                }
            }
        }
    }

    // ── Detalle del juego dentro de la propia estantería ──────────────
    selected?.let { item ->
        ModalBottomSheet(
            onDismissRequest = {
                restoreFocusRomId = item.rom.id
                selectedRomId = null
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            RomDetailSheet(
                rom = item.rom,
                isDownloaded = true,
                isDownloading = false,
                discCount = item.discCount,
                syncEnabled = saveSyncEnabled,
                savesPathOverride = item.savesPathOverride,
                excludedFromSync = item.excludedFromSync,
                platformSavesPath = item.platformSavesPath,
                onSavesPathOverrideChange = { path ->
                    viewModel.setSavesPathOverride(item.rom.id, path)
                },
                onExcludedFromSyncChange = { excluded ->
                    viewModel.setExcludedFromSync(item.rom.id, excluded)
                },
                onDownload = {},
                onDelete = { pendingDelete = item },
                onClose = {
                    restoreFocusRomId = item.rom.id
                    selectedRomId = null
                },
                serverUrl = settings.serverUrl,
                apiKey = settings.apiKey,
                isManualDownloaded = item.isManualDownloaded,
            )
        }
    }

    // ── Confirmación de borrado ───────────────────────────────────────
    pendingDelete?.let { item ->
        es.davidadrianrg.atril.ui.focus.AtrilAlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(tr("common.delete")) },
            text = {
                Text(
                    tr(
                        "android.library.delete_confirm_multi",
                        item.rom.name,
                        item.discCount.toString(),
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(item)
                        pendingDelete = null
                        restoreFocusRomId = item.rom.id
                        selectedRomId = null
                    },
                    modifier = Modifier.atrilFocusVisual(shape = RoundedCornerShape(50), scale = 1.05f),
                ) { Text(tr("common.delete")) }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDelete = null },
                    modifier = Modifier.atrilFocusVisual(shape = RoundedCornerShape(50), scale = 1.05f),
                ) { Text(tr("common.cancel")) }
            },
        )
    }
}

@Composable
private fun ShelfHeader(count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                tr("nav.shelf"),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                tr("shelf.subtitle"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (count > 0) {
            Text(
                tr("shelf.count", count.toString()),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

/** Balda con los tokens del tema: superficie elevada + borde inferior. */
@Composable
private fun ShelfPlank() {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(colors.outlineVariant),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.surfaceContainerHighest,
                            colors.surfaceContainerHigh,
                            colors.surfaceContainerLow,
                        ),
                    ),
                ),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(colors.outline.copy(alpha = 0.45f)),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShelfCard(
    item: ShelfItem,
    ratioCache: MutableMap<String, Float>,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val cover = item.rom.coverUrlLarge ?: item.rom.coverUrlSmall
    val request = remember(cover, context) {
        cover?.let {
            ImageRequest.Builder(context)
                .data(it.replace(" ", "%20"))
                .crossfade(true)
                .build()
        }
    }
    val painter = rememberAsyncImagePainter(model = request)
    val state = painter.state
    val intrinsic = painter.intrinsicSize
    val measuredRatio = if (state is AsyncImagePainter.State.Success) {
        ShelfLayout.normalizeRatio(intrinsic.width, intrinsic.height)
    } else {
        null
    }
    val ratio = measuredRatio
        ?: cover?.let { ratioCache[it] }
        ?: ShelfLayout.FALLBACK_RATIO
    LaunchedEffect(cover, measuredRatio) {
        if (cover != null && measuredRatio != null) {
            ratioCache[cover] = measuredRatio
        }
    }
    val showImage = cover != null && state is AsyncImagePainter.State.Success
    // Bloque de texto de altura fija: 2 líneas de título + 1 línea de slug.
    // Se fija en dp (no solo con minLines) para que la altura intrínseca de
    // la tarjeta sea exacta y todas las tarjetas de la fila midan igual.
    val titleLineHeight = with(LocalDensity.current) {
        MaterialTheme.typography.labelMedium.lineHeight.toDp()
    }
    val titleBlockHeight = titleLineHeight * ShelfLayout.TITLE_LINES.toFloat()
    val slugLineHeight = with(LocalDensity.current) {
        MaterialTheme.typography.labelSmall.lineHeight.toDp()
    }
    val slugBlockHeight = slugLineHeight + 2.dp

    Card(
        modifier = modifier
            .fillMaxHeight()
            .atrilFocusVisual(
                shape = MaterialTheme.shapes.medium,
                focusRequester = focusRequester,
            )
            .combinedClickable(onClick = onClick, onLongClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight().padding(6.dp)) {
            // Empuja el contenido hacia abajo: todas las tarjetas de la fila
            // miden igual y carátula + texto quedan apoyados en la balda.
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(ratio)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                // El painter debe estar adjunto a un Image para que Coil
                // arranque la carga (aunque aún esté en Loading).
                if (cover != null) {
                    Image(
                        painter = painter,
                        contentDescription = item.rom.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (!showImage) {
                    // Placeholder con el nombre mientras carga, si falla o si no hay carátula.
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            item.rom.name,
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

            Spacer(Modifier.height(6.dp))

            Text(
                item.rom.name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                // Bloque fijo de 2 líneas: un título corto no encoge la tarjeta.
                maxLines = ShelfLayout.TITLE_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().height(titleBlockHeight),
            )

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth().height(slugBlockHeight),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    item.platformLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = ShelfLayout.SLUG_LINES,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                )
                if (item.discCount > 1) {
                    Text(
                        "×${item.discCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(MaterialTheme.colorScheme.tertiaryContainer)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
                if (item.isManualDownloaded) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.tertiary),
                    )
                }
            }
        }
    }
}
