@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package es.davidadrianrg.atril.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.foundation.Image
import coil.compose.AsyncImage
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import es.davidadrianrg.atril.AtrilApplication
import es.davidadrianrg.atril.core.i18n.tr
import es.davidadrianrg.atril.core.ui.DetailFormat
import es.davidadrianrg.atril.domain.model.DownloadStatus
import es.davidadrianrg.atril.domain.model.formatBytesForUi
import es.davidadrianrg.atril.domain.model.Platform
import es.davidadrianrg.atril.domain.model.Rom
import es.davidadrianrg.atril.domain.model.RomWithStatus
import es.davidadrianrg.atril.ui.focus.AtrilAlertDialog
import es.davidadrianrg.atril.ui.focus.InitialFocusEffect
import es.davidadrianrg.atril.ui.focus.atrilFocusVisual
import es.davidadrianrg.atril.ui.focus.gamepadNavigation
import es.davidadrianrg.atril.ui.focus.requestFocusWhenReady
import es.davidadrianrg.atril.ui.components.FilledTonalIconButton
import es.davidadrianrg.atril.ui.viewmodel.LibraryEvent
import es.davidadrianrg.atril.ui.viewmodel.LibraryViewModel
import es.davidadrianrg.atril.ui.viewmodel.RomSort

private enum class RomFilter(val labelKey: String) {
    ALL("library.filter.all"),
    MISSING("library.filter.missing"),
    DOWNLOADED("library.filter.downloaded"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen() {
    val context = LocalContext.current
    val container = (context.applicationContext as AtrilApplication).container
    val windowInfo = es.davidadrianrg.atril.ui.components.rememberWindowInfo()

    val viewModel: LibraryViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                LibraryViewModel(
                    romRepository = container.romRepository,
                    downloadManager = container.downloadManager,
                    aspectRatioCalculator = es.davidadrianrg.atril.util.CoverAspectRatioCalculator(
                        context = context.applicationContext,
                        imageLoader = coil.Coil.imageLoader(context.applicationContext),
                    ),
                )
            }
        }
    )

    val settings by container.settingsRepository.settings.collectAsState(
        initial = es.davidadrianrg.atril.data.local.ServerConfig("", "", "", 2)
    )
    val platforms by container.romRepository.getVisiblePlatforms().collectAsState(initial = emptyList())
    // La sección de sync del detalle de juego solo aparece si la función está
    // activada en Configuración.
    val saveSyncEnabled by container.settingsRepository.saveSyncEnabled.collectAsState(initial = false)
    val romsWithStatus by viewModel.romsWithStatus.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val selectedPlatformId by viewModel.selectedPlatformId.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(RomFilter.ALL) }
    var platformMenuExpanded by remember { mutableStateOf(false) }

    // ── Server-side search with debounce ──────────────────────────────
    LaunchedEffect(selectedPlatformId) {
        snapshotFlow { searchQuery }
            .debounce(400)
            .distinctUntilChanged()
            .collect { query ->
                if (selectedPlatformId != null) {
                    viewModel.searchRoms(query, settings.serverUrl, settings.apiKey)
                }
            }
    }

    // Bottom sheet state for long-press game details
    var selectedRom by remember { mutableStateOf<Rom?>(null) }

    val manualIds by viewModel.manualDownloadedIds.collectAsState()
    // ROM pendiente de confirmación de borrado
    var romToDelete by remember { mutableStateOf<Rom?>(null) }
    val sheetState = rememberModalBottomSheetState()
    // En pantallas compactas el sheet a media altura no deja ver los menús:
    // lo llevamos a pantalla completa con skipPartiallyExpanded.
    val isCompactSheet = es.davidadrianrg.atril.ui.components.rememberWindowInfo().isCompact

    // Snackbar for download feedback
    val snackbarHostState = remember { SnackbarHostState() }

    // Collect one-shot events
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is LibraryEvent.DownloadStarted -> {
                    snackbarHostState.showSnackbar(
                        message = tr("app.snackbar.downloading", event.romName),
                        duration = SnackbarDuration.Short,
                    )
                }
                is LibraryEvent.BatchDownloadStarted -> {
                    snackbarHostState.showSnackbar(
                        message = tr("app.snackbar.downloads_queued", event.count),
                        duration = SnackbarDuration.Short,
                    )
                }
                is LibraryEvent.DownloadDeleted -> {
                    snackbarHostState.showSnackbar(
                        message = tr("app.snackbar.deleted", event.romName),
                        duration = SnackbarDuration.Short,
                    )
                }
                is LibraryEvent.RomMoved -> {
                    snackbarHostState.showSnackbar(
                        message = tr("android.library.rom_moved", event.romName, event.targetPath),
                        duration = SnackbarDuration.Short,
                    )
                }
                is LibraryEvent.Error -> {
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = SnackbarDuration.Long,
                    )
                }
            }
        }
    }

    // Filter ROMs by download status only (search is server-side)
    val platformDownloaded by viewModel.platformDownloadedCards.collectAsState()
    val filteredRoms by remember(romsWithStatus, selectedFilter, platformDownloaded) {
        derivedStateOf {
            when (selectedFilter) {
                RomFilter.ALL -> romsWithStatus
                RomFilter.MISSING -> romsWithStatus.filter { it.status == DownloadStatus.NOT_DOWNLOADED }
                // Descargados de TODA la plataforma, no solo las páginas cargadas.
                RomFilter.DOWNLOADED -> platformDownloaded.ifEmpty {
                    romsWithStatus.filter { it.status == DownloadStatus.DOWNLOADED }
                }
            }
        }
    }

    // Foco con mando/teclado: foco inicial en la primera tarjeta y retorno a la
    // tarjeta que abrió la hoja de detalle al cerrarla.
    val cardFocusRequesters = remember { mutableMapOf<Int, FocusRequester>() }
    val platformSelectorRequester = remember { FocusRequester() }
    var initialFocusDone by remember { mutableStateOf(false) }
    var pendingGridFocus by remember { mutableStateOf(false) }
    var restoreFocusRomId by remember { mutableStateOf<Int?>(null) }
    val firstRomId = filteredRoms.firstOrNull()?.rom?.id
    // Sin plataforma elegida, el foco inicial cae en el selector de plataforma.
    LaunchedEffect(selectedPlatformId) {
        if (selectedPlatformId == null) {
            requestFocusWhenReady(platformSelectorRequester)
        }
    }
    LaunchedEffect(firstRomId, pendingGridFocus) {
        if (firstRomId != null && (!initialFocusDone || pendingGridFocus)) {
            if (pendingGridFocus) kotlinx.coroutines.delay(120)
            val requester = cardFocusRequesters.getOrPut(firstRomId) { FocusRequester() }
            requestFocusWhenReady(requester)
            initialFocusDone = true
            pendingGridFocus = false
        }
    }
    // Missing across the WHOLE platform (all server pages), not only the pages
    // scrolled so far. Fallback to the local list while the full fetch runs.
    val platformMissing by viewModel.platformMissingRoms.collectAsState()
    val localMissing = remember(filteredRoms) {
        filteredRoms.filter { it.status == DownloadStatus.NOT_DOWNLOADED }.map { it.rom }
    }
    val missingRoms: List<Rom> = platformMissing.ifEmpty { localMissing }

    LaunchedEffect(selectedPlatformId, settings.serverUrl, settings.apiKey) {
        if (selectedPlatformId != null) viewModel.loadAllPlatformRoms()
    }

    // State for the batch download confirmation dialog.
    var showBatchDialog by remember { mutableStateOf(false) }

    // State for the "upload game" dialog.
    var showUploadGame by remember { mutableStateOf(false) }

    /**
     * Destino inicial de los chips del diálogo batch: el default de la
     * plataforma seleccionada (si tiene) o "Interna" como antes.
     */
    val batchDefaultRoot: String? = remember(selectedPlatformId, settings.dualRomsPathsEnabled) {
        if (!settings.dualRomsPathsEnabled) return@remember null
        val platform = platforms.find { it.id == selectedPlatformId }
        when (platform?.downloadStorage) {
            es.davidadrianrg.atril.domain.model.PlatformDownloadStorage.INTERNAL -> null
            es.davidadrianrg.atril.domain.model.PlatformDownloadStorage.SD -> settings.secondaryRomsPath
            else -> null
        }
    }

    // ── Modo dos rutas: destino pendiente de elección ────────────────
    // ROM individual esperando que el usuario elija interna/SD.
    var romPendingDestination by remember { mutableStateOf<Rom?>(null) }
    // Destino elegido en el diálogo batch (null = interna; ruta = SD).
    var batchSelectedRoot by remember { mutableStateOf<String?>(null) }

    // Devuelve el foco a la tarjeta que abrió la hoja/diálogo cuando se cierran.
    LaunchedEffect(selectedRom?.id, romPendingDestination?.id, romToDelete?.id, restoreFocusRomId) {
        if (selectedRom == null && romPendingDestination == null && romToDelete == null &&
            restoreFocusRomId != null
        ) {
            val requester = restoreFocusRomId?.let { cardFocusRequesters[it] }
            if (requester != null) requestFocusWhenReady(requester)
            restoreFocusRomId = null
        }
    }

    // Al abrir el diálogo batch, arranca con el destino por defecto de la
    // plataforma (o Interna si la plataforma está en "Preguntar").
    LaunchedEffect(showBatchDialog) {
        if (showBatchDialog) {
            batchSelectedRoot = batchDefaultRoot
        }
    }

    /** Encola la descarga de un juego (con destino explícito o el principal). */
    val enqueueSingleDownload: (Rom, String?) -> Unit = { rom, rootPath ->
        if (settings.isConfigured) {
            // Grupo completo del juego: multi-disc llega de la API como varias
            // ROMs (mismo igdbId) y deben descargarse todas juntas.
            val group = romsWithStatus.firstOrNull { it.rom.id == rom.id }?.groupRomIds ?: listOf(rom.id)
            val groupRoms = romsWithStatus.map { it.rom }.filter { it.id in group }
            val romsToEnqueue = groupRoms.ifEmpty { listOf(rom) }
            romsToEnqueue.forEach { r ->
                container.downloadManager.enqueueDownload(
                    rom = r,
                    serverUrl = settings.serverUrl,
                    romsRootPath = rootPath,
                )
            }
            viewModel.onDownloadEnqueued(rom.name)
        }
    }

    /**
     * Inicia la descarga de un juego resolviendo el destino: si el modo dos
     * rutas está activo y la plataforma tiene un destino por defecto
     * (Interna/SD), descarga directo ahí; si no (Preguntar), abre el diálogo.
     */
    val startDownload: (Rom) -> Unit = { rom ->
        if (settings.isConfigured) {
            if (settings.dualRomsPathsEnabled) {
                val platform = platforms.find { it.id == rom.platformId }
                when (platform?.downloadStorage) {
                    es.davidadrianrg.atril.domain.model.PlatformDownloadStorage.INTERNAL ->
                        enqueueSingleDownload(rom, settings.romsRootPath)
                    es.davidadrianrg.atril.domain.model.PlatformDownloadStorage.SD ->
                        enqueueSingleDownload(rom, settings.secondaryRomsPath)
                    else -> romPendingDestination = rom
                }
            } else {
                enqueueSingleDownload(rom, null)
            }
        }
    }

    // Densidad de la rejilla adaptada al tamaño de ventana: en portátiles
    // compactos (4" 16:9/4:3) buscamos ~3 columnas en horizontal y 2 en
    // vertical; en móviles normales subimos el tamaño mínimo de tarjeta.
    val minCardSize = when {
        windowInfo.isCompactLandscape -> 96.dp
        windowInfo.isCompactPortrait -> 120.dp
        windowInfo.isLandscape -> 110.dp
        else -> 140.dp
    }

    val isLandscape = windowInfo.isLandscape

    // Aspect ratio de los covers segun la plataforma seleccionada
    val coverAspectRatio = remember(selectedPlatformId, platforms) {
        val platform = platforms.find { it.id == selectedPlatformId }
        platform?.measuredAspectRatio ?: parseAspectRatio(platform?.aspectRatio)
    }

    // Mide el aspect ratio real de los covers una vez por plataforma, reusando
    // las carátulas ya cargadas en la rejilla.
    LaunchedEffect(selectedPlatformId, romsWithStatus, platforms) {
        val platformId = selectedPlatformId ?: return@LaunchedEffect
        val platform = platforms.find { it.id == platformId } ?: return@LaunchedEffect
        val coverUrls = romsWithStatus.mapNotNull {
            it.rom.coverUrlLarge ?: it.rom.coverUrlSmall
        }
        viewModel.ensureAspectRatioMeasured(
            platformId = platformId,
            alreadyMeasured = platform.measuredAspectRatio != null,
            coverUrls = coverUrls,
        )
    }

    // ── Infinite scroll state ──────────────────────────────────────────
    val gridState = rememberLazyGridState()
    val isLoadingMore by viewModel.isLoadingMore.collectAsState()
    val hasMore by viewModel.hasMore.collectAsState()

    // Detect when user scrolls near the bottom -> trigger loadMore
    val reachedBottom by remember {
        derivedStateOf {
            val lastVisibleIndex = gridState.layoutInfo.visibleItemsInfo.maxOfOrNull { it.index } ?: -1
            val totalItems = filteredRoms.size
            totalItems > 0 && lastVisibleIndex >= totalItems - 8
        }
    }
    LaunchedEffect(reachedBottom, selectedPlatformId) {
        if (reachedBottom && hasMore && !isLoadingMore && selectedPlatformId != null) {
            viewModel.loadMore(settings.serverUrl, settings.apiKey)
        }
    }

    // Toolbar unificada: una sola fila en horizontal (portátiles) y hasta dos
    // en vertical, con alturas reducidas en ventanas compactas.
    val compact = windowInfo.isCompact
    val fieldShape = RoundedCornerShape(12.dp)

    val scope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf { gridState.firstVisibleItemIndex > 6 }
    }

    // Estado del header colapsable. La conexión nestedScroll se instala en la
    // Column que contiene TANTO el header como la rejilla: los deltas de
    // scroll de un contenedor lazy suben hacia sus ancestros, y la rejilla es
    // hermana del header, no su hija.
    val headerState = es.davidadrianrg.atril.ui.components.rememberCollapsingHeaderState()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            androidx.compose.animation.AnimatedVisibility(
                visible = showScrollToTop,
                enter = androidx.compose.animation.fadeIn() +
                    androidx.compose.animation.scaleIn(initialScale = 0.6f),
                exit = androidx.compose.animation.fadeOut() +
                    androidx.compose.animation.scaleOut(targetScale = 0.6f),
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        scope.launch { gridState.animateScrollToItem(0) }
                    },
                    modifier = Modifier.atrilFocusVisual(shape = CircleShape, scale = 1.08f),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = CircleShape,
                ) {
                    Icon(Icons.Filled.ExpandLess, contentDescription = tr("library.back_to_top"))
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp)
                .nestedScroll(headerState.connection),
        ) {
            // Header colapsable: en pantallas pequeñas recupera ~140dp para
            // la rejilla al hacer scroll hacia abajo. El contenido queda
            // anclado arriba, así que el selector de plataforma es lo último
            // en ocultarse (y siempre accesible tras expandir).
            es.davidadrianrg.atril.ui.components.CollapsingHeader(state = headerState) {
                Column {
            // ── Fila 1: plataforma + búsqueda + descargar faltantes ─────
            // Cabecera compacta: el selector de plataforma es un chip con
            // chevron (se ve que despliega), el buscador ocupa el resto de la
            // fila y el botón de faltantes la cierra. Ahorra una fila entera
            // de campos apilados y deja más altura útil a la rejilla.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (compact) 2.dp else 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExposedDropdownMenuBox(
                    expanded = platformMenuExpanded,
                    onExpandedChange = { platformMenuExpanded = it },
                    modifier = Modifier.widthIn(min = 128.dp, max = 220.dp),
                ) {
                    val selectorShape = RoundedCornerShape(50)
                    Surface(
                        shape = selectorShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        ),
                        modifier = Modifier
                            .height(if (compact) 50.dp else 56.dp)
                            .atrilFocusVisual(
                                shape = selectorShape,
                                scale = 1.02f,
                                focusRequester = platformSelectorRequester,
                            )
                            .focusable()
                            .menuAnchor()
                            .onPreviewKeyEvent { event ->
                                val code = event.nativeKeyEvent.keyCode
                                if (event.type == KeyEventType.KeyDown && (
                                        code == android.view.KeyEvent.KEYCODE_DPAD_CENTER ||
                                            code == android.view.KeyEvent.KEYCODE_ENTER ||
                                            code == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER
                                        )
                                ) {
                                    platformMenuExpanded = !platformMenuExpanded
                                    true
                                } else {
                                    false
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                start = if (compact) 12.dp else 14.dp,
                                end = 8.dp,
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = platforms.find { it.id == selectedPlatformId }?.name
                                    ?: tr("android.library.select_platform"),
                                style = if (compact) MaterialTheme.typography.labelMedium
                                        else MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Icon(
                                imageVector = if (platformMenuExpanded) Icons.Filled.ExpandLess
                                        else Icons.Filled.ExpandMore,
                                contentDescription = tr("android.library.select_platform"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .size(20.dp),
                            )
                        }
                    }
                    ExposedDropdownMenu(
                        expanded = platformMenuExpanded,
                        onDismissRequest = { platformMenuExpanded = false },
                    ) {
                        platforms.forEach { platform ->
                            DropdownMenuItem(
                                text = { Text("${platform.name} (${platform.romCount})") },
                                modifier = Modifier.atrilFocusVisual(
                                    shape = RoundedCornerShape(10.dp),
                                    scale = 1.02f,
                                ),
                                onClick = {
                                    searchQuery = ""
                                    viewModel.selectPlatform(platform.id, settings.serverUrl, settings.apiKey)
                                    platformMenuExpanded = false
                                    pendingGridFocus = true
                                },
                            )
                        }
                    }
                }

                // Búsqueda: ocupa el resto de la fila.
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = if (compact) tr("library.search_placeholder")
                                    else tr("android.library.search_all_placeholder"),
                            style = if (compact) MaterialTheme.typography.bodySmall
                                    else MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = tr("library.clear_search"),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = fieldShape,
                    textStyle = if (compact) MaterialTheme.typography.bodySmall
                            else MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .weight(1f)
                        .height(if (compact) 50.dp else 56.dp)
                        .atrilFocusVisual(shape = fieldShape, scale = 1.02f),
                )

                // Descargar faltantes (batch)
                if (selectedPlatformId != null && missingRoms.isNotEmpty()) {
                    FilledTonalIconButton(
                        onClick = { showBatchDialog = true },
                        size = if (compact) 50.dp else 56.dp,
                        badge = "${missingRoms.size}",
                    ) {
                        Icon(
                            Icons.Filled.DownloadDone,
                            contentDescription = tr("library.download_missing", missingRoms.size),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            // ── Fila 2: filtros + orden + región + aleatorio ────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RomFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        modifier = Modifier.atrilFocusVisual(
                            shape = RoundedCornerShape(50),
                            scale = 1.05f,
                        ),
                        label = {
                            Text(
                                tr(filter.labelKey),
                                style = if (compact) MaterialTheme.typography.labelSmall
                                        else MaterialTheme.typography.labelMedium,
                            )
                        },
                    )
                }
                Spacer(Modifier.weight(1f))

                val sort by viewModel.sort.collectAsState()
                val regionFilter by viewModel.regionFilter.collectAsState()
                val availableRegions by viewModel.availableRegions.collectAsState()

                // Juego aleatorio de la vista actual
                if (romsWithStatus.isNotEmpty()) {
                    IconButton(
                        onClick = { selectedRom = romsWithStatus.random().rom },
                        modifier = Modifier.atrilFocusVisual(shape = CircleShape, scale = 1.10f),
                    ) {
                        Icon(Icons.Filled.Casino, contentDescription = tr("library.random_game"))
                    }
                }

                // Subir juego al servidor
                IconButton(
                    onClick = { showUploadGame = true },
                    modifier = Modifier.atrilFocusVisual(shape = CircleShape, scale = 1.10f),
                ) {
                    Icon(Icons.Outlined.Upload, contentDescription = tr("library.upload.title"))
                }

                // Filtro por región
                if (availableRegions.isNotEmpty()) {
                    var regionMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(
                            onClick = { regionMenu = true },
                            modifier = Modifier.atrilFocusVisual(shape = CircleShape, scale = 1.10f),
                        ) {
                            Icon(
                                Icons.Filled.Public,
                                contentDescription = tr("library.filter_region"),
                                tint = if (regionFilter != null) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        DropdownMenu(expanded = regionMenu, onDismissRequest = { regionMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(tr("library.all_regions")) },
                                onClick = { viewModel.setRegionFilter(null); regionMenu = false },
                            )
                            availableRegions.forEach { r ->
                                DropdownMenuItem(
                                    text = { Text(if (r == regionFilter) "● $r" else r) },
                                    onClick = { viewModel.setRegionFilter(r); regionMenu = false },
                                )
                            }
                        }
                    }
                }

                // Orden
                var sortMenu by remember { mutableStateOf(false) }
                Box {
                    IconButton(
                        onClick = { sortMenu = true },
                        modifier = Modifier.atrilFocusVisual(shape = CircleShape, scale = 1.10f),
                    ) {
                        Icon(
                            Icons.Filled.Sort,
                            contentDescription = tr("android.library.sort"),
                            tint = if (sort != RomSort.NAME_ASC) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        RomSort.entries.forEach { s ->
                            DropdownMenuItem(
                                text = { Text(if (s == sort) "● " + tr(s.labelKey) else tr(s.labelKey)) },
                                onClick = { viewModel.setSort(s); sortMenu = false },
                            )
                        }
                    }
                }
            }
                }
            }

            // ── Grid of games ───────────────────────────────────────────
            if (isLoading && romsWithStatus.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator() }
                return@Column
            }

            if (selectedPlatformId == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        tr("android.library.select_platform_hint"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                return@Column
            }

            // ── Empty state ─────────────────────────────────────────────
            if (filteredRoms.isEmpty() && !isLoading && !isLoadingMore) {
                val (icon, title, message) = when {
                    searchQuery.isNotBlank() -> Triple(
                        Icons.Filled.Search,
                        tr("library.empty.no_results.title"),
                        tr("android.library.empty.no_results.description", searchQuery),
                    )
                    selectedFilter == RomFilter.MISSING -> Triple(
                        Icons.Outlined.DownloadDone,
                        tr("library.empty.all_downloaded.title"),
                        tr("android.library.empty.all_downloaded.description"),
                    )
                    selectedFilter == RomFilter.DOWNLOADED -> Triple(
                        Icons.Outlined.Download,
                        tr("library.empty.no_downloads.title"),
                        tr("android.library.empty.no_downloads.description"),
                    )
                    else -> Triple(
                        Icons.Outlined.SportsEsports,
                        tr("library.empty.no_games.title"),
                        tr("android.library.empty.no_games.description"),
                    )
                }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    es.davidadrianrg.atril.ui.components.EmptyState(
                        icon = icon,
                        title = title,
                        description = message,
                    )
                }
                return@Column
            }

            PullToRefreshBox(
                isRefreshing = isLoading && romsWithStatus.isNotEmpty(),
                onRefresh = {
                    if (selectedPlatformId != null) {
                        viewModel.refresh(settings.serverUrl, settings.apiKey)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = minCardSize),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    items(filteredRoms, key = { it.rom.id }) { romStatus ->
                        val cardRequester = cardFocusRequesters.getOrPut(romStatus.rom.id) {
                            FocusRequester()
                        }
                        RomCard(
                            romWithStatus = romStatus,
                            coverAspectRatio = coverAspectRatio,
                            focusRequester = cardRequester,
                            onDownload = { startDownload(romStatus.rom) },
                            onLongPress = { selectedRom = romStatus.rom },
                        )
                    }
                    // Loading more footer
                    if (isLoadingMore) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                            }
                        }
                    }
                }
            }
        }
    }

    // ── Bottom sheet: game details ─────────────────────────────────────
    if (selectedRom != null) {
        val rom = selectedRom!!
        val romStatus = romsWithStatus.firstOrNull { it.rom.id == rom.id }
        val isDownloaded = romStatus != null && romStatus.status == DownloadStatus.DOWNLOADED
        val isDownloading = romStatus != null && romStatus.status == DownloadStatus.DOWNLOADING
        val syncGroupIds = romStatus?.groupRomIds ?: listOf(rom.id)
        val retroArchBasePath by container.settingsRepository.retroArchBasePath.collectAsState(
            initial = es.davidadrianrg.atril.data.local.SettingsDataStore.DEFAULT_RETROARCH_PATH,
        )
        val syncConfig by viewModel.observeRomSyncConfig(rom.id)
            .collectAsState(initial = null)
        val isMovingRom by viewModel.isMovingRom.collectAsState()
        val movingProgress by viewModel.movingProgress.collectAsState()
        // Volumen actual del juego: true si su ruta local está bajo la ruta
        // secundaria (SD).
        val isOnSd = remember(syncConfig?.localPath, settings.secondaryRomsPath) {
            val p = syncConfig?.localPath ?: ""
            val sd = settings.secondaryRomsPath.trimEnd('/')
            p.isNotBlank() && sd.isNotBlank() && (p == sd || p.startsWith("$sd/"))
        }
        // Ruta de saves que hereda de la plataforma (la que se sobreescribe por juego)
        val platform = platforms.find { it.id == rom.platformId }
        val platformSavesPath = remember(platform, retroArchBasePath) {
            platform?.savesPathOverride?.takeIf { it.isNotBlank() }
                ?: es.davidadrianrg.atril.core.sync.platform.SaveHandlerRegistry.getDefaultSavesPath(
                    emulatorId = platform?.emulatorId
                        ?: es.davidadrianrg.atril.core.sync.platform.SaveHandlerRegistry
                            .getDefaultEmulator(rom.platformSlug).id,
                    platformSlug = rom.platformSlug,
                    retroArchBase = retroArchBasePath,
                )
        }
        ModalBottomSheet(
            onDismissRequest = {
                restoreFocusRomId = rom.id
                selectedRom = null
            },
            sheetState = if (isCompactSheet) {
                rememberModalBottomSheetState(skipPartiallyExpanded = true)
            } else {
                sheetState
            },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            RomDetailSheet(
                rom = rom,
                isDownloaded = isDownloaded,
                isDownloading = isDownloading,
                discCount = romStatus?.discCount ?: 1,
                syncEnabled = saveSyncEnabled,
                savesPathOverride = syncConfig?.savesPathOverride,
                excludedFromSync = syncConfig?.excludedFromSync ?: false,
                platformSavesPath = platformSavesPath,
                onSavesPathOverrideChange = { path -> viewModel.setRomSavesPathOverride(rom.id, path) },
                onExcludedFromSyncChange = { excluded -> viewModel.setRomExcludedFromSync(rom.id, excluded) },
                onDownload = {
                    startDownload(rom)
                    restoreFocusRomId = rom.id
                    selectedRom = null
                },
                onDelete = {
                    restoreFocusRomId = rom.id
                    romToDelete = selectedRom
                    selectedRom = null
                },
                onClose = {
                    restoreFocusRomId = rom.id
                    selectedRom = null
                },
                serverUrl = settings.serverUrl,
                apiKey = settings.apiKey,
                isManualDownloaded = romStatus?.groupRomIds?.all { it in manualIds } == true,
                onMarkDownloaded = {
                    viewModel.markDownloadedManually(rom, romStatus?.groupRomIds ?: listOf(rom.id))
                    restoreFocusRomId = rom.id
                    selectedRom = null
                },
                onUnmarkDownloaded = {
                    viewModel.unmarkDownloadedManually(rom, romStatus?.groupRomIds ?: listOf(rom.id))
                    restoreFocusRomId = rom.id
                    selectedRom = null
                },
                showMoveOption = settings.dualRomsPathsEnabled,
                isOnSd = isOnSd,
                isMoving = isMovingRom,
                moveProgress = movingProgress?.second,
                onMove = { toSd ->
                    val targetRoot = if (toSd) settings.secondaryRomsPath else settings.romsRootPath
                    viewModel.moveDownloadedRom(rom, targetRoot)
                },
            )
        }
    }

    // ── Batch download confirmation dialog ────────────────────────────────
    if (showUploadGame) {
        es.davidadrianrg.atril.ui.components.UploadGameDialog(
            platforms = platforms,
            serverUrl = settings.serverUrl,
            apiKey = settings.apiKey,
            onDismiss = { showUploadGame = false },
        )
    }

    if (showBatchDialog && missingRoms.isNotEmpty()) {
        val platformName = platforms.find { it.id == selectedPlatformId }?.name
            ?: tr("android.library.platform_fallback")
        AtrilAlertDialog(
            onDismissRequest = { showBatchDialog = false },
            icon = {
                Icon(
                    Icons.Filled.DownloadDone,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = { Text(tr("android.library.download_missing_title")) },
            text = {
                Column {
                    Text(
                        tr("android.library.batch.confirm", missingRoms.size, platformName),
                    )
                    if (settings.dualRomsPathsEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            tr("android.library.destination"),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = batchSelectedRoot == null,
                                onClick = { batchSelectedRoot = null },
                                modifier = Modifier.atrilFocusVisual(
                                    shape = RoundedCornerShape(50),
                                    scale = 1.05f,
                                ),
                                label = { Text(tr("android.library.storage_internal")) },
                            )
                            FilterChip(
                                selected = batchSelectedRoot != null,
                                onClick = { batchSelectedRoot = settings.secondaryRomsPath },
                                modifier = Modifier.atrilFocusVisual(
                                    shape = RoundedCornerShape(50),
                                    scale = 1.05f,
                                ),
                                label = { Text(tr("android.library.storage_sd")) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.enqueueBatchDownload(
                            roms = missingRoms,
                            serverUrl = settings.serverUrl,
                            romsRootPath = batchSelectedRoot,
                        )
                        showBatchDialog = false
                    },
                    modifier = Modifier.atrilFocusVisual(
                        shape = RoundedCornerShape(50),
                        scale = 1.05f,
                    ),
                ) {
                    Text(tr("common.download"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showBatchDialog = false },
                    modifier = Modifier.atrilFocusVisual(
                        shape = RoundedCornerShape(50),
                        scale = 1.05f,
                    ),
                ) {
                    Text(tr("common.cancel"))
                }
            },
        )
    }

    // ── Dual-path destination picker (single ROM) ─────────────────────────
    romPendingDestination?.let { rom ->
        AtrilAlertDialog(
            onDismissRequest = { romPendingDestination = null },
            icon = {
                Icon(
                    Icons.Filled.Folder,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = { Text(tr("android.library.where_to_download")) },
            text = {
                Column {
                    Text(rom.name, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        settings.romsRootPath,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        settings.secondaryRomsPath,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        enqueueSingleDownload(rom, null)
                        romPendingDestination = null
                    },
                    modifier = Modifier.atrilFocusVisual(
                        shape = RoundedCornerShape(50),
                        scale = 1.05f,
                    ),
                ) {
                    Text(tr("android.library.storage_internal_memory"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        enqueueSingleDownload(rom, settings.secondaryRomsPath)
                        romPendingDestination = null
                    },
                    modifier = Modifier.atrilFocusVisual(
                        shape = RoundedCornerShape(50),
                        scale = 1.05f,
                    ),
                ) {
                    Text(tr("android.library.storage_sd"))
                }
            },
        )
    }

    // ── Delete download confirmation dialog ───────────────────────────────
    romToDelete?.let { rom ->
        AtrilAlertDialog(
            onDismissRequest = { romToDelete = null },
            icon = {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = { Text(tr("game.delete_download")) },
            text = {
                val discs = romsWithStatus.firstOrNull { it.rom.id == rom.id }?.discCount ?: 1
                Text(
                    if (discs > 1) {
                        tr("android.library.delete_confirm_multi", rom.name, discs)
                    } else {
                        tr("android.library.delete_confirm_single", rom.name)
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val groupIds = romsWithStatus.firstOrNull { it.rom.id == rom.id }?.groupRomIds ?: listOf(rom.id)
                        viewModel.deleteDownloadedRom(rom, groupIds)
                        romToDelete = null
                    },
                    modifier = Modifier.atrilFocusVisual(
                        shape = RoundedCornerShape(50),
                        scale = 1.05f,
                    ),
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(tr("game.delete.confirm"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { romToDelete = null },
                    modifier = Modifier.atrilFocusVisual(
                        shape = RoundedCornerShape(50),
                        scale = 1.05f,
                    ),
                ) {
                    Text(tr("common.cancel"))
                }
            },
        )
    }
}

// ── Game card with long-press ──────────────────────────────────────────
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RomCard(
    romWithStatus: RomWithStatus,
    coverAspectRatio: Float,
    focusRequester: FocusRequester? = null,
    onDownload: (RomWithStatus) -> Unit,
    onLongPress: (RomWithStatus) -> Unit,
) {
    val context = LocalContext.current
    val coverUrl = romWithStatus.rom.coverUrlLarge ?: romWithStatus.rom.coverUrlSmall

    // El painter expone el tamaño intrínseco de la imagen una vez decodificada:
    // cada card adopta la proporción REAL de su cover (masonry), con la mediana
    // de la plataforma como placeholder mientras carga o si la decodificación falla.
    val painter = rememberAsyncImagePainter(
        model = ImageRequest.Builder(context)
            .data(coverUrl)
            .crossfade(true)
            .build(),
    )
    val intrinsic = painter.intrinsicSize
    val cardAspectRatio = if (intrinsic != Size.Unspecified && intrinsic.width > 0f && intrinsic.height > 0f) {
        intrinsic.width / intrinsic.height
    } else {
        coverAspectRatio
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(cardAspectRatio)
            .atrilFocusVisual(
                shape = RoundedCornerShape(12.dp),
                focusRequester = focusRequester,
            )
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.surfaceContainerHighest,
                    ),
                ),
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
            )
            .combinedClickable(
                onClick = { onLongPress(romWithStatus) },
                onLongClick = { onLongPress(romWithStatus) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Placeholder mientras decodifica el cover
        if (painter.state is coil.compose.AsyncImagePainter.State.Loading ||
            painter.state is coil.compose.AsyncImagePainter.State.Error
        ) {
            Icon(
                Icons.Outlined.SportsEsports,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(32.dp),
            )
        }
        Image(
            painter = painter,
            contentDescription = romWithStatus.rom.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Scrim degradado inferior para legibilidad del título
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.55f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.78f),
                    ),
                ),
        )

        // Título superpuesto en la parte inferior
        Text(
            text = romWithStatus.rom.name,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 8.dp, vertical = 8.dp),
        )

        // Badge de descargado
        if (romWithStatus.status == DownloadStatus.DOWNLOADED) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(26.dp)
                    .background(MaterialTheme.colorScheme.secondary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = tr("common.downloaded"),
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Badge multi-disc: nº de discos agrupados en esta card (esquina
        // superior izquierda). Los juegos de un disco no muestran nada.
        if (romWithStatus.discCount > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .background(
                        MaterialTheme.colorScheme.scrim.copy(alpha = 0.7f),
                        RoundedCornerShape(10.dp),
                    )
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    Icons.Outlined.Album,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    "${romWithStatus.discCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
        }

        // Botón de descarga (solo si no descargado)
        if (romWithStatus.status == DownloadStatus.NOT_DOWNLOADED) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(34.dp)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                        CircleShape,
                    )
                    .atrilFocusVisual(shape = CircleShape, scale = 1.15f)
                    .combinedClickable(onClick = { onDownload(romWithStatus) }),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Download,
                    contentDescription = tr("common.download"),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Overlay de descarga en curso
        if (romWithStatus.status == DownloadStatus.DOWNLOADING) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(30.dp),
                    strokeWidth = 3.dp,
                    color = Color.White,
                )
            }
        }
    }
}

/** Aspect ratio por defecto (2:3) cuando la plataforma no lo especifica. */
private const val DEFAULT_COVER_ASPECT_RATIO = 0.667f

/**
 * Parsea un string de aspect ratio como "2 / 3" o "3 / 4" a un Float.
 * Devuelve el ratio por defecto (2:3) si no se puede parsear.
 */
private fun parseAspectRatio(ratioStr: String?): Float {
    if (ratioStr.isNullOrBlank()) return DEFAULT_COVER_ASPECT_RATIO
    val parts = ratioStr.split("/").map { it.trim() }
    if (parts.size != 2) return DEFAULT_COVER_ASPECT_RATIO
    val w = parts[0].toFloatOrNull() ?: return DEFAULT_COVER_ASPECT_RATIO
    val h = parts[1].toFloatOrNull() ?: return DEFAULT_COVER_ASPECT_RATIO
    if (h <= 0f) return DEFAULT_COVER_ASPECT_RATIO
    return w / h
}


@Composable
internal fun RomDetailSheet(
    rom: Rom,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    discCount: Int = 1,
    syncEnabled: Boolean,
    savesPathOverride: String?,
    excludedFromSync: Boolean,
    platformSavesPath: String,
    onSavesPathOverrideChange: (String?) -> Unit,
    onExcludedFromSyncChange: (Boolean) -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    serverUrl: String = "",
    apiKey: String = "",
    isManualDownloaded: Boolean = false,
    onMarkDownloaded: () -> Unit = {},
    onUnmarkDownloaded: () -> Unit = {},
    showMoveOption: Boolean = false,
    isOnSd: Boolean = false,
    isMoving: Boolean = false,
    moveProgress: Pair<Long, Long>? = null,
    onMove: (toSd: Boolean) -> Unit = {},
) {
    var expanded by remember { mutableStateOf(false) }
    var showFolderPicker by remember { mutableStateOf(false) }
    var showMatchDialog by remember { mutableStateOf(false) }
    val initialFocusRequester = remember { FocusRequester() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 32.dp)
            .verticalScroll(rememberScrollState())
            .gamepadNavigation(onBack = onClose),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        InitialFocusEffect(initialFocusRequester, key = rom.id)
        // ── Cabecera: portada, título y chips (plataforma, región, estado) ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AsyncImage(
                model = rom.coverUrlLarge ?: rom.coverUrlSmall,
                contentDescription = rom.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 100.dp, height = 148.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = rom.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = rom.platformSlug.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    rom.regions.forEach { region -> DetailChip(region) }
                    rom.revision?.takeIf { it.isNotBlank() }?.let { DetailChip(tr("game.revision", it)) }
                    when {
                        isDownloaded -> DetailChip(
                            text = tr("game.detail.status.downloaded"),
                            container = MaterialTheme.colorScheme.secondaryContainer,
                            content = MaterialTheme.colorScheme.onSecondaryContainer,
                            icon = Icons.Filled.CheckCircle,
                        )
                        isDownloading -> DetailChip(
                            text = tr("game.detail.status.downloading"),
                            container = MaterialTheme.colorScheme.tertiaryContainer,
                            content = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        else -> DetailChip(
                            text = tr("game.detail.status.not_downloaded"),
                            container = MaterialTheme.colorScheme.surfaceContainerHigh,
                            content = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.atrilFocusVisual(
                    shape = CircleShape,
                    scale = 1.10f,
                    focusRequester = if (isDownloading) initialFocusRequester else null,
                ),
            ) {
                Icon(Icons.Filled.Close, contentDescription = tr("game.viewer.close"))
            }
        }

        // ── Acciones principales ───────────────────────────────────────
        DetailSection(
            title = tr("game.detail.section.actions"),
            icon = Icons.Outlined.Download,
        ) {
            when {
                isDownloaded -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            tr("common.downloaded"),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    if (showMoveOption) {
                        OutlinedButton(
                            onClick = { onMove(!isOnSd) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .atrilFocusVisual(
                                    shape = RoundedCornerShape(14.dp),
                                    focusRequester = initialFocusRequester,
                                ),
                            enabled = !isMoving,
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            if (isMoving) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.size(8.dp))
                            Text(
                                if (isMoving) tr("android.library.moving")
                                else if (isOnSd) tr("android.library.move_to_internal")
                                else tr("android.library.move_to_sd")
                            )
                        }
                        if (isMoving && moveProgress != null && moveProgress.second > 0L) {
                            val (copied, total) = moveProgress
                            val pct = (copied * 100f / total).coerceIn(0f, 100f)
                            LinearProgressIndicator(
                                progress = { pct / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    "${formatBytesForUi(copied)} / ${formatBytesForUi(total)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "${pct.toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .fillMaxWidth()
                            .atrilFocusVisual(
                                shape = RoundedCornerShape(14.dp),
                                focusRequester = if (!showMoveOption) initialFocusRequester else null,
                            ),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(tr("game.delete_download"))
                    }
                    if (isManualDownloaded) {
                        OutlinedButton(
                            onClick = onUnmarkDownloaded,
                            modifier = Modifier
                                .fillMaxWidth()
                                .atrilFocusVisual(shape = RoundedCornerShape(14.dp)),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(tr("library.unmark_downloaded"))
                        }
                    }
                }
                isDownloading -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.size(10.dp))
                        Text(
                            tr("android.library.downloading"),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                else -> {
                    Button(
                        onClick = onDownload,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .atrilFocusVisual(
                                shape = RoundedCornerShape(14.dp),
                                focusRequester = initialFocusRequester,
                            ),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(tr("common.download"))
                    }
                    OutlinedButton(
                        onClick = onMarkDownloaded,
                        modifier = Modifier
                            .fillMaxWidth()
                            .atrilFocusVisual(shape = RoundedCornerShape(14.dp)),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.DownloadDone, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(tr("library.mark_downloaded"))
                    }
                }
            }
        }

        // ── Sinopsis legible / colapsable ──────────────────────────────
        rom.summary?.takeIf { it.isNotBlank() }?.let { summary ->
            DetailSection(
                title = tr("game.detail.section.synopsis"),
                icon = Icons.Outlined.Description,
            ) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = if (expanded) Int.MAX_VALUE else 4,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (summary.length > 160) {
                    TextButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.atrilFocusVisual(
                            shape = RoundedCornerShape(50),
                            scale = 1.05f,
                        ),
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                    ) {
                        Icon(
                            if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.size(4.dp))
                        Text(
                            if (expanded) tr("game.summary.show_less") else tr("game.summary.show_more"),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }

        // ── Multimedia: capturas y tráiler ─────────────────────────────
        val hasMedia = rom.screenshots.isNotEmpty() || rom.youtubeVideoId != null
        if (hasMedia) {
            DetailSection(
                title = tr("game.media.title"),
                icon = Icons.Outlined.Image,
            ) {
                if (rom.screenshots.isNotEmpty()) {
                    var selectedShot by remember { mutableStateOf<Int?>(null) }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(rom.screenshots.size) { index ->
                            AsyncImage(
                                model = rom.screenshots[index],
                                contentDescription = tr("android.library.screenshot_n", index + 1),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 148.dp, height = 84.dp)
                                    .atrilFocusVisual(shape = RoundedCornerShape(10.dp))
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { selectedShot = index },
                            )
                        }
                    }
                    if (selectedShot != null) {
                        ScreenshotViewerDialog(
                            screenshots = rom.screenshots,
                            initialIndex = selectedShot!!,
                            onDismiss = { selectedShot = null },
                        )
                    }
                    if (rom.screenshots.size > 1) {
                        Text(
                            text = tr("android.library.screenshot_tap_hint"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                rom.youtubeVideoId?.takeIf { it.isNotBlank() }?.let { videoId ->
                    val context = LocalContext.current
                    FilledTonalButton(
                        onClick = { openTrailer(context, videoId) },
                        modifier = Modifier.atrilFocusVisual(shape = RoundedCornerShape(14.dp)),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.PlayCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(tr("game.media.watch_trailer"))
                    }
                }
            }
        }

        // ── Información del fichero ────────────────────────────────────
        DetailSection(
            title = tr("game.detail.section.info"),
            icon = Icons.Outlined.Info,
        ) {
            val rows = buildList {
                add(tr("game.info.file") to rom.fileName)
                add(tr("game.info.size") to DetailFormat.formatBytes(rom.fileSizeBytes))
                rom.fileNameNoTags?.let { add(tr("game.info.clean_name") to it) }
                rom.fileExtension?.let { add(tr("game.info.extension") to it) }
                if (rom.isMulti || discCount > 1) {
                    add(tr("game.info.multi_file") to tr("game.info.multi_file_value", rom.files.size.coerceAtLeast(discCount)))
                }
                rom.igdbId?.let { add(tr("game.detail.info.igdb") to it.toString()) }
            }
            rows.forEachIndexed { index, (label, value) ->
                DetailRow(label, value)
                if (index < rows.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
            }
        }

        // ── Ficheros multi-disco / versiones ───────────────────────────
        val listedFiles = rom.files.takeIf { it.isNotEmpty() && (rom.isMulti || it.size > 1 || discCount > 1) }
        if (!listedFiles.isNullOrEmpty()) {
            DetailSection(
                title = tr("game.detail.section.files"),
                icon = Icons.Outlined.Folder,
            ) {
                listedFiles.forEachIndexed { index, file ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            file.filename,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.size(12.dp))
                        Text(
                            DetailFormat.formatBytes(file.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (index < listedFiles.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                }
            }
        }

        // ── Etiquetas: idiomas y géneros ───────────────────────────────
        if (rom.languages.isNotEmpty() || rom.genres.isNotEmpty()) {
            DetailSection(
                title = tr("game.detail.section.tags"),
                icon = Icons.Outlined.Album,
            ) {
                if (rom.languages.isNotEmpty()) {
                    Text(
                        tr("game.detail.tags.languages"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rom.languages.forEach { lang -> DetailChip(lang) }
                    }
                }
                if (rom.genres.isNotEmpty()) {
                    Text(
                        tr("game.detail.tags.genres"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rom.genres.forEach { genre -> DetailChip(genre) }
                    }
                }
            }
        }

        // ── Guardados y estados en el servidor ─────────────────────────
        es.davidadrianrg.atril.ui.components.ServerAssetsSection(
            romId = rom.id,
            serverUrl = serverUrl,
            apiKey = apiKey,
        )

        // ── Configuración de sincronización de partidas ────────────────
        if (isDownloaded && syncEnabled) {
            DetailSection(
                title = tr("common.save_sync"),
                icon = Icons.Outlined.Sync,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            tr("game.sync.exclude"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            tr("android.library.sync_exclude_hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.size(12.dp))
                    Switch(
                        checked = excludedFromSync,
                        onCheckedChange = onExcludedFromSyncChange,
                        modifier = Modifier.atrilFocusVisual(shape = RoundedCornerShape(50), scale = 1.08f),
                    )
                }

                if (!excludedFromSync) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    val hasOverride = !savesPathOverride.isNullOrBlank()
                    val displayedPath = savesPathOverride?.takeIf { it.isNotBlank() } ?: platformSavesPath
                    var manualPath by remember(savesPathOverride, platformSavesPath) {
                        mutableStateOf(displayedPath)
                    }
                    Text(
                        tr("android.library.saves_location"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        if (hasOverride) tr("android.library.saves_path_custom")
                        else tr("android.library.saves_path_inherited"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    OutlinedTextField(
                        value = manualPath,
                        onValueChange = { manualPath = it },
                        label = { Text(tr("android.library.saves_path_label")) },
                        placeholder = { Text(tr("android.library.saves_path_placeholder")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        trailingIcon = {
                            IconButton(
                                onClick = { showFolderPicker = true },
                                modifier = Modifier.atrilFocusVisual(shape = CircleShape, scale = 1.10f),
                            ) {
                                Icon(
                                    Icons.Filled.Folder,
                                    contentDescription = tr("common.select_folder"),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = { showFolderPicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .atrilFocusVisual(shape = RoundedCornerShape(14.dp)),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(tr("common.select_folder"))
                        }
                        if (manualPath != displayedPath) {
                            Button(
                                onClick = { onSavesPathOverrideChange(manualPath.trim()) },
                                modifier = Modifier
                                    .weight(1f)
                                    .atrilFocusVisual(shape = RoundedCornerShape(14.dp)),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text(tr("game.sync.save_path"))
                            }
                        } else if (hasOverride) {
                            TextButton(
                                onClick = { onSavesPathOverrideChange(null) },
                                modifier = Modifier.atrilFocusVisual(
                                    shape = RoundedCornerShape(50),
                                    scale = 1.05f,
                                ),
                            ) {
                                Text(tr("game.sync.reset"))
                            }
                        }
                    }
                    Text(
                        tr("android.library.saves_path_hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // ── Historial de copias de seguridad (versionado de saves) ──
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                val sheetContext = LocalContext.current
                val restorer = remember {
                    (sheetContext.applicationContext as AtrilApplication)
                        .container.saveBackupRestorer
                }
                val backups = remember(rom.id) { restorer.versions(rom.id) }
                Text(
                    tr("game.backups.title", backups.size),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    tr("game.backups.hint"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (backups.isEmpty()) {
                    Text(
                        tr("game.detail.backups.empty"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val restoreScope = rememberCoroutineScope()
                    var restoring by remember { mutableStateOf(false) }
                    backups.take(5).forEach { v ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    v.fileName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${DetailFormat.formatDateTime(v.timestamp)} · ${DetailFormat.formatBytes(v.sizeBytes)}${
                                        if (v.fromServer) " · " + tr("game.backups.origin_romm") else ""
                                    }",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(
                                enabled = !restoring,
                                modifier = Modifier.atrilFocusVisual(
                                    shape = RoundedCornerShape(50),
                                    scale = 1.05f,
                                ),
                                onClick = {
                                    restoreScope.launch {
                                        restoring = true
                                        restorer.restore(v.romId, v.fileName, v.backupFile)
                                        restoring = false
                                    }
                                },
                            ) { Text(if (restoring) "…" else tr("game.backups.restore")) }
                        }
                    }
                }
            }
        }

        // ── Buscar coincidencia (si el escaneo no reconoció el juego) ──
        OutlinedButton(
            onClick = { showMatchDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .atrilFocusVisual(shape = RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(tr("library.match.title"))
        }
        if (showMatchDialog) {
            es.davidadrianrg.atril.ui.components.MatchRomDialog(
                romId = rom.id,
                initialName = rom.name,
                serverUrl = serverUrl,
                apiKey = apiKey,
                onDismiss = { showMatchDialog = false },
            )
        }
    }

    if (showFolderPicker) {
        es.davidadrianrg.atril.ui.components.FolderPickerDialog(
            initialPath = savesPathOverride?.takeIf { it.isNotBlank() } ?: platformSavesPath,
            onDismiss = { showFolderPicker = false },
            onSelect = { path ->
                onSavesPathOverrideChange(path)
                showFolderPicker = false
            },
        )
    }
}

/** Tarjeta de sección del detalle (M3, claro y oscuro). */
@Composable
private fun DetailSection(
    title: String,
    icon: ImageVector,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                trailing?.invoke()
            }
            content()
        }
    }
}

/** Chip compacto redondeado usado en cabecera y etiquetas del detalle. */
@Composable
private fun DetailChip(
    text: String,
    container: Color = MaterialTheme.colorScheme.secondaryContainer,
    content: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    icon: ImageVector? = null,
) {
    Surface(color = container, shape = RoundedCornerShape(999.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(14.dp))
                Spacer(Modifier.size(4.dp))
            }
            Text(text, style = MaterialTheme.typography.labelMedium, color = content)
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.4f).padding(start = 12.dp),
        )
    }
}

/**
 * Visor de capturas a pantalla completa: pager horizontal con zoom por doble
 * toque (pinch-zoom quedará para una iteración futura), contador "n / total",
 * cierre por botón o toque fuera. Las imágenes se cargan a resolución completa
 * desde el servidor de RomM (con la caché de disco de Coil).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScreenshotViewerDialog(
    screenshots: List<String>,
    initialIndex: Int,
    onDismiss: () -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = initialIndex) { screenshots.size }
    val closeRequester = remember { FocusRequester() }
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.95f))
                .gamepadNavigation(onBack = onDismiss),
        ) {
            InitialFocusEffect(closeRequester, key = initialIndex)
            HorizontalPager(state = pagerState) { page ->
                var zoomed by remember(page) { mutableStateOf(false) }
                AsyncImage(
                    model = screenshots[page],
                    contentDescription = tr("android.library.screenshot_n", page + 1),
                    contentScale = if (zoomed) ContentScale.FillBounds else ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .atrilFocusVisual(shape = RoundedCornerShape(0.dp), scale = 1.0f)
                        .combinedClickable(
                            onClick = { zoomed = !zoomed },
                            onLongClick = { zoomed = !zoomed },
                        ),
                )
            }
            // Contador de página
            Text(
                text = "${pagerState.currentPage + 1} / ${screenshots.size}",
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp),
            )
            // Botón cerrar
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .atrilFocusVisual(
                        shape = CircleShape,
                        scale = 1.10f,
                        focusRequester = closeRequester,
                    ),
            ) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = tr("game.viewer.close"),
                    tint = Color.White,
                )
            }
        }
    }
}

/** Abre el tráiler del juego en YouTube (app o navegador). */
private fun openTrailer(context: Context, videoId: String) {
    val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse("vnd.youtube:$videoId"))
    val webIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://www.youtube.com/watch?v=$videoId"),
    )
    runCatching {
        context.startActivity(appIntent)
    }.onFailure {
        runCatching { context.startActivity(webIntent) }
    }
}
/** Chip compacto para metadatos tipo idioma/género. */
@Composable
private fun AssistChipLike(text: String) {
    Box(
        modifier = Modifier
            .background(
                MaterialTheme.colorScheme.surfaceContainerHigh,
                RoundedCornerShape(8.dp),
            )
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                RoundedCornerShape(8.dp),
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "—"
    val units = arrayOf("B", "KB", "MB", "GB")
    var size = bytes.toDouble()
    var unitIndex = 0
    while (size >= 1024 && unitIndex < units.lastIndex) {
        size /= 1024
        unitIndex++
    }
    return if (unitIndex == 0) "${bytes}B" else String.format("%.1f %s", size, units[unitIndex])
}
