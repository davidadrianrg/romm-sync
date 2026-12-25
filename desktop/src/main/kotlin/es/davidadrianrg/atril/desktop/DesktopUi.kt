package es.davidadrianrg.atril.desktop

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import es.davidadrianrg.atril.core.i18n.I18n
import es.davidadrianrg.atril.core.i18n.tr
import es.davidadrianrg.atril.core.ui.ConfigCategory
import es.davidadrianrg.atril.desktop.desktopFocusVisual
import es.davidadrianrg.atril.core.library.ShelfLayout
import es.davidadrianrg.atril.core.remote.dto.PlatformDto
import es.davidadrianrg.atril.core.remote.dto.RomDto
import es.davidadrianrg.atril.core.sync.platform.SaveHandlerRegistry
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DesktopApp(state: DesktopAppState) {
    val langTag by state.language.collectAsState()
    // key(langTag) recrea el árbol al cambiar idioma: todos los tr() se reevalúan.
    key(langTag) {
        DesktopAppContent(state)
    }
}

@Composable
private fun DesktopAppContent(state: DesktopAppState) {
    val section by state.section.collectAsState()
    val snackbar by state.snackbar.collectAsState()

    LaunchedEffect(snackbar) {
        if (snackbar != null) {
            delay(2800)
            state.consumeSnackbar()
        }
    }

    val focusManager = LocalFocusManager.current
    Box(
        Modifier
            .fillMaxSize()
            .onKeyEvent { event ->
                // Flechas: mueven el foco como en Android. Al ir en burbujeo, los
                // campos de texto y sliders consumen antes sus propias flechas.
                if (event.type == KeyEventType.KeyDown) {
                    val direction = when (event.key) {
                        Key.DirectionUp -> FocusDirection.Up
                        Key.DirectionDown -> FocusDirection.Down
                        Key.DirectionLeft -> FocusDirection.Left
                        Key.DirectionRight -> FocusDirection.Right
                        else -> null
                    }
                    if (direction != null) {
                        focusManager.moveFocus(direction)
                        true
                    } else {
                        false
                    }
                } else {
                    false
                }
            },
    ) {
        Row(Modifier.fillMaxSize()) {
            AppNavigationRail(state, section)
            Surface(Modifier.weight(1f).fillMaxSize()) {
                when (section) {
                    Section.PLATFORMS -> PlatformsScreen(state)
                    Section.LIBRARY -> LibraryScreen(state)
                    Section.SHELF -> ShelfScreen(state)
                    Section.DOWNLOADS -> DownloadsScreen(state)
                    Section.SAVES -> SavesScreen(state)
                    Section.SETTINGS -> SettingsScreen(state)
                }
            }
        }
        // Snackbar flotante (feedback de acciones, igual que Android).
        snackbar?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shape = RoundedCornerShape(10.dp),
                shadowElevation = 8.dp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp),
            ) {
                Text(msg, Modifier.padding(horizontal = 16.dp, vertical = 12.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun AppNavigationRail(state: DesktopAppState, section: Section) {
    val tasks by state.tasks.collectAsState()
    val activeDownloads = tasks.count { it.active }

    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        header = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(12.dp))
                Image(
                    painter = painterResource("atril-icon.png"),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp).clip(CircleShape),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Atril",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
    ) {
        Spacer(Modifier.height(12.dp))
        DesktopNav.railSections.forEach { target ->
            val icon = when (target) {
                Section.SHELF -> AppIcons.Shelf
                Section.PLATFORMS -> AppIcons.Storage
                Section.LIBRARY -> AppIcons.Gamepad
                Section.DOWNLOADS -> AppIcons.Download
                Section.SAVES -> AppIcons.Sync
                Section.SETTINGS -> AppIcons.Settings
            }
            RailItem(
                state, target, section, icon, tr("nav.${target.name.lowercase()}"),
                badge = if (target == Section.DOWNLOADS) activeDownloads.takeIf { it > 0 } else null,
            )
        }
        Spacer(Modifier.weight(1f))
        Text(
            "v${DesktopConfig.appVersion}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp),
        )
    }
}

@Composable
private fun RailItem(
    state: DesktopAppState,
    target: Section,
    current: Section,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    badge: Int? = null,
) {
    val selected = current == target
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    NavigationRailItem(
        selected = selected,
        onClick = { state.navigate(target) },
        modifier = Modifier.desktopFocusVisual(
            shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
            scale = 1.03f,
            tintAlpha = 0.10f,
            observeDescendants = true,
            interactionSource = interaction,
        ),
        interactionSource = interaction,
        icon = {
            if (badge != null) {
                BadgedBox(badge = {
                    Badge(containerColor = MaterialTheme.colorScheme.error) { Text("$badge") }
                }) {
                    Icon(icon, contentDescription = label)
                }
            } else {
                Icon(icon, contentDescription = label)
            }
        },
        label = { Text(label, maxLines = 1) },
        alwaysShowLabel = true,
        colors = NavigationRailItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedTextColor = MaterialTheme.colorScheme.onSurface,
            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
}

// ═══════════════════════════════════════════════════════════════════════
// Plataformas
// ═══════════════════════════════════════════════════════════════════════

@Composable
fun PlatformsScreen(state: DesktopAppState) {
    val platforms by state.platforms.collectAsState()
    val hidden by state.hiddenPlatforms.collectAsState()
    val loading by state.loadingPlatforms.collectAsState()
    val connected by state.connected.collectAsState()
    val stats by state.localStats.collectAsState()

    LaunchedEffect(connected) {
        if (connected) state.refreshLocalStats()
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeader(
            tr("nav.platforms"),
            subtitle = tr("platforms.visible_count", platforms.size - hidden.size, platforms.size),
        ) {
            IconButton(onClick = state::refreshCurrentView, enabled = connected) {
                Icon(AppIcons.Refresh, contentDescription = tr("platforms.refresh"))
            }
            Spacer(Modifier.width(8.dp))
            val allOn = hidden.isEmpty()
            OutlinedButton(onClick = { state.toggleAllPlatforms(!allOn) }) {
                Text(if (allOn) tr("platforms.disable_all") else tr("platforms.enable_all"))
            }
        }
        Spacer(Modifier.height(12.dp))

        if (!connected && platforms.isEmpty()) {
            if (loading) {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                EmptyState(
                    icon = AppIcons.Storage,
                    title = tr("common.no_server_configured"),
                    description = tr("platforms.empty.no_server"),
                )
            }
        } else {
            // Stats locales de la biblioteca descargada
            val totalRoms = stats.values.sumOf { it.romCount }
            if (totalRoms > 0) {
                val totalBytes = stats.values.sumOf { it.totalBytes }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(tr("platforms.local_roms", totalRoms), style = MaterialTheme.typography.titleSmall)
                            Text(
                                tr("platforms.with_downloads", stats.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            formatBytes(totalBytes),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            if (loading && platforms.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                return@Column
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                val gridState = rememberLazyGridState()
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(260.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    gridItems(platforms, key = { it.id }) { p ->
                        PlatformConfigCard(p, hidden.contains(p.slug), stats[p.slug], state)
                    }
                }
                VerticalScrollbar(
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                    adapter = rememberScrollbarAdapter(gridState),
                )
            }
        }
    }
}

@Composable
private fun PlatformConfigCard(
    p: PlatformDto,
    hidden: Boolean,
    stat: PlatformLocalStat?,
    state: DesktopAppState,
) {
    var showConfig by remember { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (hidden) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        ),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(14.dp).fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Avatar: logo de la plataforma si el servidor lo sirve, si no
                // las 2 primeras letras del slug (como Android).
                Box(
                    Modifier.size(44.dp).background(
                        if (hidden) MaterialTheme.colorScheme.surfaceContainerHigh
                        else MaterialTheme.colorScheme.primaryContainer,
                        CircleShape,
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    val logoBitmap = p.logoUrl?.takeIf { it.isNotBlank() }?.let { produceCover(it) }
                    if (logoBitmap != null) {
                        androidx.compose.foundation.Image(
                            bitmap = logoBitmap,
                            contentDescription = null,
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.size(36.dp).background(
                                MaterialTheme.colorScheme.surfaceContainerHighest,
                                androidx.compose.foundation.shape.CircleShape,
                            ),
                        )
                    } else {
                        Text(
                            p.slug.take(2).uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (hidden) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        p.displayName ?: p.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (hidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    )
                    val subtitle = buildString {
                        append(p.slug)
                        append(" • ${p.romCount} ROMs")
                        stat?.let { append(" • "); append(tr("platforms.card.local_count", it.romCount)) }
                    }
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = !hidden, onCheckedChange = { state.togglePlatform(p.slug) })
            }
            Spacer(Modifier.height(6.dp))
            Row {
                TextButton(onClick = { showConfig = true }) {
                    Text(tr("platforms.card.configure"), style = MaterialTheme.typography.labelMedium)
                }
                stat?.takeIf { it.totalBytes > 0 }?.let {
                    Spacer(Modifier.weight(1f))
                    Text(
                        formatBytes(it.totalBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterVertically).padding(end = 4.dp),
                    )
                }
            }
        }
        if (showConfig) {
            PlatformConfigDialog(p, state) { showConfig = false }
        }
    }
}

@Composable
private fun PlatformConfigDialog(p: PlatformDto, state: DesktopAppState, onDismiss: () -> Unit) {
    val cfg = remember { state.platformConfig(p.slug) }
    var folder by remember { mutableStateOf(cfg.romsFolderOverride ?: p.slug) }
    var savesPath by remember { mutableStateOf(cfg.savesPathOverride ?: "") }
    var emulator by remember { mutableStateOf(cfg.emulatorId ?: "") }

    // Emuladores aplicables a desktop (se excluye el handler nativo Android).
    val emulators = remember(p.slug) {
        SaveHandlerRegistry.getAvailableEmulators(p.slug)
            .filter { it != SaveHandlerRegistry.EmulatorId.ANDROID_NATIVE }
    }
    val defaultEmu = remember(p.slug) { SaveHandlerRegistry.getDefaultEmulator(p.slug) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.setPlatformFolder(p.slug, folder)
                state.setPlatformSavesPath(p.slug, savesPath)
                state.setPlatformEmulator(p.slug, emulator)
                onDismiss()
            }) { Text(tr("common.save")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("common.cancel")) } },
        title = { Text(p.displayName ?: p.name) },
        text = {
            Column {
                OutlinedTextField(
                    folder,
                    { folder = it },
                    label = { Text(tr("platforms.config.roms_folder")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    savesPath,
                    { savesPath = it },
                    label = { Text(tr("platforms.config.saves_path")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Text(tr("platforms.config.sync_emulator"), style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = emulator.isBlank(),
                        onClick = { emulator = "" },
                        label = { Text(tr("platforms.config.emulator_auto", defaultEmu.displayName)) },
                    )
                    emulators.forEach { emu ->
                        FilterChip(
                            selected = emulator == emu.id,
                            onClick = { emulator = emu.id },
                            label = { Text(emu.displayName) },
                        )
                    }
                }
            }
        },
    )
}

// ═══════════════════════════════════════════════════════════════════════
// Biblioteca
// ═══════════════════════════════════════════════════════════════════════

@Composable
fun LibraryScreen(state: DesktopAppState) {
    val roms by state.roms.collectAsState()
    val loading by state.loadingRoms.collectAsState()
    val search by state.search.collectAsState()
    val filter by state.filter.collectAsState()
    val version by state.downloadedVersion.collectAsState()
    val connected by state.connected.collectAsState()
    val tasks by state.tasks.collectAsState()
    val sort by state.sort.collectAsState()
    val regionFilter by state.regionFilter.collectAsState()
    val games = remember(roms, search, filter, version, sort, regionFilter) { state.games() }
    val ratio = rememberMedianCoverRatio(remember(roms) { state.games() }, state.config.serverUrl)

    var showBatchDialog by remember { mutableStateOf(false) }
    var showUploadGame by remember { mutableStateOf(false) }
    val missingCount = remember(roms, version) { state.missingGames().size }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        // Fila 1: título + selector de plataforma + búsqueda + acciones.
        // Misma cabecera compacta que Android: un solo renglón con el chip
        // de plataforma (se abre como desplegable), el buscador ocupando el
        // resto y las acciones al final; los filtros quedan en su propia fila.
        var platMenu by remember { mutableStateOf(false) }
        val selSlug by state.selectedPlatformSlug.collectAsState()
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("nav.library"), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.width(12.dp))
            Box {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    ),
                    modifier = Modifier
                        .height(56.dp)
                        .desktopFocusVisual(shape = RoundedCornerShape(50), scale = 1.02f)
                        .clickable { platMenu = true },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            visiblePlatformsLabel(state, selSlug),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                DropdownMenu(expanded = platMenu, onDismissRequest = { platMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(tr("library.all_platforms")) },
                        onClick = {
                            state.selectPlatformBySlug(null)
                            state.setSearch("")
                            platMenu = false
                        },
                    )
                    state.visiblePlatforms().forEach { p ->
                        DropdownMenuItem(
                            text = { Text("${p.displayName ?: p.name} (${p.romCount})") },
                            onClick = {
                                state.selectPlatformBySlug(p.slug)
                                state.setSearch("")
                                platMenu = false
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            OutlinedTextField(
                value = search,
                onValueChange = state::setSearch,
                placeholder = { Text(tr("library.search_placeholder")) },
                leadingIcon = { Icon(AppIcons.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotBlank()) {
                        IconButton(onClick = { state.setSearch("") }) {
                            Icon(AppIcons.Close, contentDescription = tr("library.clear_search"))
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(6.dp))
            IconButton(onClick = state::refreshCurrentView, enabled = connected) {
                Icon(AppIcons.Refresh, contentDescription = tr("library.refresh"))
            }
            IconButton(onClick = { showUploadGame = true }, enabled = connected) {
                Icon(AppIcons.Upload, contentDescription = tr("library.upload.title"))
            }
            if (missingCount > 0) {
                Spacer(Modifier.width(6.dp))
                FilledTonalButton(onClick = { showBatchDialog = true }) {
                    Icon(AppIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("library.download_missing", missingCount))
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        // Fila 3: filtros + orden + región + aleatorio
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = filter == LibraryFilter.ALL,
                onClick = { state.setFilter(LibraryFilter.ALL) },
                modifier = Modifier.desktopFocusVisual(shape = RoundedCornerShape(50), scale = 1.05f),
                label = { Text(tr("library.filter.all")) },
            )
            Spacer(Modifier.width(8.dp))
            FilterChip(
                selected = filter == LibraryFilter.MISSING,
                onClick = { state.setFilter(LibraryFilter.MISSING) },
                modifier = Modifier.desktopFocusVisual(shape = RoundedCornerShape(50), scale = 1.05f),
                label = { Text(tr("library.filter.missing")) },
            )
            Spacer(Modifier.width(8.dp))
            FilterChip(
                selected = filter == LibraryFilter.DOWNLOADED,
                onClick = { state.setFilter(LibraryFilter.DOWNLOADED) },
                modifier = Modifier.desktopFocusVisual(shape = RoundedCornerShape(50), scale = 1.05f),
                label = { Text(tr("library.filter.downloaded")) },
            )
            Spacer(Modifier.weight(1f))

            // Juego aleatorio de la vista actual
            if (games.isNotEmpty()) {
                IconButton(onClick = { state.openGame(games.random()) }) {
                    Icon(AppIcons.Casino, contentDescription = tr("library.random_game"))
                }
            }

            // Filtro por región
            if (state.availableRegions().isNotEmpty()) {
                var regionMenu by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { regionMenu = true }) {
                        Icon(
                            AppIcons.Public,
                            contentDescription = tr("library.filter_region"),
                            tint = if (regionFilter != null) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DropdownMenu(expanded = regionMenu, onDismissRequest = { regionMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(tr("library.all_regions")) },
                            onClick = { state.setRegionFilter(null); regionMenu = false },
                        )
                        state.availableRegions().forEach { r ->
                            DropdownMenuItem(
                                text = { Text(if (r == regionFilter) "● $r" else "  $r") },
                                onClick = { state.setRegionFilter(r); regionMenu = false },
                            )
                        }
                    }
                }
            }

            // Orden
            var sortMenu by remember { mutableStateOf(false) }
            Box {
                TextButton(onClick = { sortMenu = true }) { Text(tr("library.sort_by", sort.label) + " ▾") }
                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                    LibrarySort.entries.forEach { s ->
                        DropdownMenuItem(
                            text = { Text(if (s == sort) "● ${s.label}" else "  ${s.label}") },
                            onClick = { state.setSort(s); sortMenu = false },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        val selectedGame by state.selectedGame.collectAsState()
        val g = selectedGame
        when {
            g != null -> GameDetailPanel(g, state)
            loading && roms.isEmpty() -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            games.isEmpty() -> {
                Box(Modifier.weight(1f)) {
                    LibraryEmptyState(state, search, filter, connected)
                }
            }
            else -> {
                // Carga incremental: lotes de 60 con detección de fin de scroll
                var visibleCount by remember { mutableStateOf(60) }
                val gridState = rememberLazyGridState()
                val endReached by remember {
                    derivedStateOf {
                        val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                        val total = gridState.layoutInfo.totalItemsCount
                        total > 0 && last >= total - 12
                    }
                }
                LaunchedEffect(endReached, games.size) {
                    if (endReached && visibleCount < games.size) {
                        visibleCount = minOf(visibleCount + 60, games.size)
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(150.dp),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        gridItems(games.take(visibleCount), key = { it.rep.id }) { card ->
                            GameCardItem(card, state, ratio, tasks)
                        }
                        if (visibleCount < games.size) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(Modifier.size(22.dp))
                                }
                            }
                        }
                    }
                    // Botón volver arriba (como el FAB de Android)
                    val showTop by remember {
                        derivedStateOf { gridState.firstVisibleItemIndex > 6 }
                    }
                    if (showTop) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showTop,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                        ) {
                            val scope = androidx.compose.runtime.rememberCoroutineScope()
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .desktopFocusVisual(shape = CircleShape, scale = 1.08f)
                                    .clickable {
                                        scope.launch { gridState.animateScrollToItem(0) }
                                    },
                            ) {
                                Icon(
                                    AppIcons.KeyboardArrowUp,
                                    contentDescription = tr("library.back_to_top"),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(10.dp).size(22.dp),
                                )
                            }
                        }
                    }
                    VerticalScrollbar(
                        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                        adapter = rememberScrollbarAdapter(gridState),
                    )
                }
            }
        }
    }

    if (showUploadGame) {
        UploadGameDialogDesktop(
            state = state,
            platforms = state.visiblePlatforms(),
            onDismiss = { showUploadGame = false },
        )
    }

    if (showBatchDialog) {
        AlertDialog(
            onDismissRequest = { showBatchDialog = false },
            icon = { Icon(AppIcons.DownloadDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(tr("library.batch.title", missingCount)) },
            text = {
                Text(
                    tr("library.batch.message"),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    state.enqueueMissing()
                    showBatchDialog = false
                }) { Text(tr("common.download")) }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDialog = false }) { Text(tr("common.cancel")) }
            },
        )
    }
}

@Composable
private fun LibraryEmptyState(state: DesktopAppState, search: String, filter: LibraryFilter, connected: Boolean) {
    val (title, desc) = when {
        !connected -> tr("common.no_server_configured") to tr("library.empty.no_server.description")
        search.isNotBlank() -> tr("library.empty.no_results.title") to tr("library.empty.no_results.description", search)
        filter == LibraryFilter.DOWNLOADED && state.missingGames().isNotEmpty() ->
            tr("library.empty.no_downloads.title") to tr("library.empty.no_downloads.description")
        filter == LibraryFilter.MISSING ->
            tr("library.empty.all_downloaded.title") to tr("library.empty.all_downloaded.description")
        else -> tr("library.empty.no_games.title") to tr("library.empty.no_games.description")
    }
    EmptyState(icon = AppIcons.Gamepad, title = title, description = desc)
}

/** Card de juego estilo Android: portada con scrim, título sobre la imagen y badges. */
@Composable
private fun GameCardItem(card: GameCard, state: DesktopAppState, ratio: Float, tasks: List<DesktopTask>) {
    val downloading = tasks.any { it.romId in card.groupRoms.map { r -> r.id } && it.active }
    Card(
        modifier = Modifier
            .padding(2.dp)
            .fillMaxWidth()
            .desktopFocusVisual(shape = RoundedCornerShape(12.dp))
            .clickable { state.openGame(card) },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box {
            CoverImage(
                coverUrl = card.rep.urlCover,
                pathCover = card.rep.pathCoverSmall ?: card.rep.pathCoverLarge,
                serverUrl = state.config.serverUrl,
                aspectRatio = ratio,
            )

            // Badge multi-disco (arriba-izquierda)
            if (card.discCount > 1) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Icon(
                        AppIcons.Album,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        tr("library.card.discs", card.discCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                    )
                }
            }

            // Estado arriba-derecha: descargado o botón de descarga
            when {
                card.downloaded -> Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp)
                        .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        AppIcons.CheckCircle,
                        contentDescription = tr("common.downloaded"),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                }
                downloading -> Unit
                else -> Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(30.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .desktopFocusVisual(shape = CircleShape, scale = 1.15f)
                        .clickable { state.enqueue(card) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        AppIcons.Download,
                        contentDescription = tr("common.download"),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Overlay de descarga en curso
            if (downloading) {
                Box(
                    Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(Modifier.size(30.dp), color = Color.White)
                }
            }

            // Título sobre scrim inferior (como Android)
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.55f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.78f),
                        ),
                    ),
            )
            Column(
                Modifier.align(Alignment.BottomStart).padding(10.dp),
            ) {
                Text(
                    card.rep.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    formatBytes(card.rep.fileSizeBytes),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.75f),
                )
            }
        }
    }
}

private fun visiblePlatformsLabel(state: DesktopAppState, selSlug: String?): String {
    if (selSlug == null) return tr("library.all_platforms") + " ▾"
    val p = state.visiblePlatforms().firstOrNull { it.slug == selSlug }
    return (p?.displayName ?: p?.name ?: selSlug) + " ▾"
}

// ═══════════════════════════════════════════════════════════════════════
// Descargas
// ═══════════════════════════════════════════════════════════════════════

@Composable
fun DownloadsScreen(state: DesktopAppState) {
    val tasks by state.tasks.collectAsState()
    val active = tasks.count { it.active }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeader(
            tr("nav.downloads"),
            subtitle = if (active > 0) tr("downloads.in_progress", active) else tr("downloads.in_list", tasks.size),
        ) {
            if (tasks.any { !it.active }) {
                TextButton(onClick = state::clearFinished) { Text(tr("downloads.clear_finished")) }
            }
            if (active > 0) {
                Spacer(Modifier.width(4.dp))
                TextButton(
                    onClick = state::cancelAll,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(tr("downloads.cancel_all")) }
            }
        }
        Spacer(Modifier.height(12.dp))

        if (tasks.isEmpty()) {
            EmptyState(
                icon = AppIcons.Download,
                title = tr("downloads.empty.title"),
                description = tr("downloads.empty.description"),
            )
        } else {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                val listState = rememberLazyListState()
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                    items(tasks, key = { it.romId }) { t ->
                        DownloadCard(t, state)
                    }
                }
                VerticalScrollbar(
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                    adapter = rememberScrollbarAdapter(listState),
                )
            }
        }
    }
}

@Composable
private fun DownloadCard(t: DesktopTask, state: DesktopAppState) {
    Card(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(t.status)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(t.name, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        (t.platformSlug ?: "").uppercase(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                when {
                    t.active -> IconButton(onClick = { state.cancelDownload(t.romId) }) {
                        Icon(
                            AppIcons.Close,
                            contentDescription = tr("common.cancel"),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                    t.status == "error" -> TextButton(onClick = { state.retryDownload(t.romId) }) {
                        Icon(AppIcons.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("downloads.retry"))
                    }
                }
            }

            if (t.status == "running") {
                Spacer(Modifier.height(8.dp))
                if (t.totalBytes > 0) {
                    val progress by animateFloatAsState(
                        targetValue = (t.bytesRead.toFloat() / t.totalBytes).coerceIn(0f, 1f),
                        label = "downloadProgress",
                    )
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(4.dp))
                    Row {
                        Text(
                            "${formatBytes(t.bytesRead)} / ${formatBytes(t.totalBytes)}" +
                                if (t.speedBps > 0) " · ${formatSpeed(t.speedBps)}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    // Zip en streaming: total desconocido, pero bytes + velocidad sí.
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (t.bytesRead > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            tr("downloads.bytes_downloaded", formatBytes(t.bytesRead)) +
                                if (t.speedBps > 0) " · ${formatSpeed(t.speedBps)}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            when (t.status) {
                "done" -> Text(
                    tr("common.download_completed"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                "error" -> Text(
                    t.message ?: tr("common.error"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StatusBadge(status: String) {
    val (bg, icon, tint) = when (status) {
        "running" -> Triple(MaterialTheme.colorScheme.primaryContainer, AppIcons.Download, MaterialTheme.colorScheme.onPrimaryContainer)
        "queued" -> Triple(MaterialTheme.colorScheme.surfaceContainerHighest, AppIcons.Schedule, MaterialTheme.colorScheme.onSurfaceVariant)
        "done" -> Triple(MaterialTheme.colorScheme.secondaryContainer, AppIcons.CheckCircle, MaterialTheme.colorScheme.onSecondaryContainer)
        else -> Triple(MaterialTheme.colorScheme.errorContainer, AppIcons.ErrorOutline, MaterialTheme.colorScheme.onErrorContainer)
    }
    Box(
        Modifier.size(40.dp).background(bg, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (status == "running") {
            CircularProgressIndicator(Modifier.size(20.dp), color = tint)
        } else {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════
// Saves
// ═══════════════════════════════════════════════════════════════════════

@Composable
fun SavesScreen(state: DesktopAppState) {
    val syncing by state.syncing.collectAsState()
    val syncStatus by state.syncStatus.collectAsState()
    val lastSync by state.lastSync.collectAsState()
    val failed by state.lastFailed.collectAsState()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(tr("nav.saves"), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        SyncStatusCard(syncing, syncStatus, lastSync)
        Spacer(Modifier.height(12.dp))

        Button(
            onClick = state::syncSaves,
            enabled = !syncing,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            if (syncing) {
                CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(10.dp))
            }
            Text(if (syncing) tr("saves.sync_button.syncing") else tr("saves.sync_button.sync_now"))
        }
        if (syncing) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = state::cancelSync,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(AppIcons.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("common.cancel"))
            }
        }
        Spacer(Modifier.height(16.dp))

        // ── Fallos del último ciclo ──
        if (failed.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        tr("saves.failed.title", failed.size),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Spacer(Modifier.height(6.dp))
                    failed.take(20).forEach { f ->
                        Text(
                            "${f.romName} — ${f.fileName} (${f.action}): ${f.reason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                    if (failed.size > 20) {
                        Text(
                            tr("saves.failed.more", failed.size - 20),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        // ── Comprobar cambios ──
        val scanning by state.scanningSaves.collectAsState()
        val report by state.pendingReport.collectAsState()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("saves.pending.title"), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            FilledTonalButton(onClick = state::scanSaves, enabled = !scanning) {
                if (scanning) {
                    CircularProgressIndicator(Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(if (scanning) tr("saves.pending.checking") else tr("common.check_changes"))
            }
        }
        Spacer(Modifier.height(8.dp))
        report?.let { r ->
            if (r.error != null) {
                Text(r.error, color = MaterialTheme.colorScheme.error)
            } else if (r.uploads.isEmpty() && r.downloads.isEmpty() && r.conflicts.isEmpty()) {
                Text(
                    tr("saves.pending.none"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                if (r.uploads.isNotEmpty()) {
                    Text(tr("saves.pending.uploads", r.uploads.size), style = MaterialTheme.typography.titleSmall)
                    r.uploads.forEach {
                        Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                AppIcons.Upload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("${it.romName} — ${it.fileName}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (r.downloads.isNotEmpty()) {
                    Text(tr("saves.pending.downloads", r.downloads.size), style = MaterialTheme.typography.titleSmall)
                    r.downloads.forEach {
                        Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                AppIcons.Download,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("${it.romName} — ${it.fileName}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (r.conflicts.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(
                                tr("saves.conflicts.title", r.conflicts.size),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                tr("saves.conflicts.description"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Spacer(Modifier.height(8.dp))
                            r.conflicts.forEach { c ->
                                Column(Modifier.padding(vertical = 6.dp)) {
                                    Text(
                                        c.romName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                    Text(
                                        c.fileName + (c.serverUpdatedAt?.let { " · " + tr("saves.conflicts.server_time", it) } ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        FilledTonalButton(
                                            onClick = { state.resolveConflict(c.romId, c.fileName, "local") },
                                            enabled = !syncing,
                                        ) {
                                            Icon(AppIcons.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(tr("saves.conflicts.keep_local"))
                                        }
                                        FilledTonalButton(
                                            onClick = { state.resolveConflict(c.romId, c.fileName, "server") },
                                            enabled = !syncing,
                                        ) {
                                            Icon(AppIcons.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(tr("saves.conflicts.keep_server"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── Sincronización automática (chips como Android) ──
        Spacer(Modifier.height(20.dp))
        Text(tr("saves.auto_sync.title"), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        val autoMin by state.autoSyncMinutes.collectAsState()
        Text(
            if (autoMin == 0) tr("saves.auto_sync.disabled") else tr("saves.auto_sync.every_minutes", autoMin),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 1, 5, 15).forEach { m ->
                FilterChip(
                    selected = autoMin == m,
                    onClick = { state.setAutoSyncMinutes(m) },
                    label = { Text(if (m == 0) tr("saves.auto_sync.off_chip") else "$m m") },
                )
            }
        }
    }
}

@Composable
private fun SyncStatusCard(
    syncing: Boolean,
    syncStatus: String?,
    lastSync: LastSyncInfo,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            when {
                syncing -> {
                    CircularProgressIndicator(Modifier.size(40.dp))
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(tr("saves.status.syncing"), style = MaterialTheme.typography.titleMedium)
                        Text(
                            syncStatus ?: tr("saves.status.connecting"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                lastSync.exists -> {
                    Icon(
                        AppIcons.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(tr("saves.status.last_sync"), style = MaterialTheme.typography.titleMedium)
                        Text(
                            formatTimestamp(lastSync.at),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (lastSync.summary.isNotBlank()) {
                            Text(
                                tr("saves.status.result", lastSync.summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                else -> {
                    Icon(
                        AppIcons.Sync,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(tr("saves.status.never_synced"), style = MaterialTheme.typography.titleMedium)
                        Text(
                            tr("saves.status.never_synced_hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════
// Ajustes
// ═══════════════════════════════════════════════════════════════════════

@Composable
fun SettingsScreen(state: DesktopAppState) {
    val serverUrl = remember { mutableStateOf(state.config.serverUrl) }
    val romsRoot = remember { mutableStateOf(state.config.romsRoot) }
    val connected by state.connected.collectAsState()
    val qrState by state.qrLogin.collectAsState()
    var showQrDialog by remember { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf<String?>(null) }
    val currentCategory = page?.let { id -> ConfigCategory.entries.firstOrNull { it.id == id } }

    val langTag by state.language.collectAsState()
    val maxDowns by state.maxConcurrentDownloads.collectAsState()
    val scanState by state.scanState.collectAsState()
    val policy by state.conflictPolicy.collectAsState()
    val updState by state.updateState.collectAsState()
    var esdeDir by remember { mutableStateOf(state.config.esdeDataDir) }
    val esdeRunning by state.esdeRunning.collectAsState()
    val esdeStatus by state.esdeStatus.collectAsState()
    var backupsKept by remember { mutableStateOf(DesktopConfig.backupsKept) }
    var closeToTray by remember { mutableStateOf(DesktopConfig.closeToTray) }

    fun summaryFor(category: ConfigCategory): String? = when (category) {
        ConfigCategory.CONNECTION ->
            if (connected) tr("config.hub.status.connected", serverUrl.value)
            else tr("config.hub.status.not_connected")
        ConfigCategory.LIBRARY ->
            romsRoot.value.ifBlank { tr(category.subtitleKey) }
        ConfigCategory.DOWNLOADS ->
            tr("config.hub.status.downloads_parallel", maxDowns)
        ConfigCategory.SAVE_SYNC ->
            policy.displayName
        ConfigCategory.ESDE ->
            esdeDir.ifBlank { tr(category.subtitleKey) }
        ConfigCategory.LANGUAGE -> when (langTag) {
            "" -> tr("config.language.system")
            "en" -> tr("config.language.en")
            else -> tr("config.language.es")
        }
        ConfigCategory.UPDATES ->
            tr("config.hub.status.version", updState.info?.currentVersion ?: DesktopConfig.appVersion)
        ConfigCategory.SYSTEM ->
            if (closeToTray) tr("config.hub.status.sync_on") else tr("config.hub.status.sync_off")
        ConfigCategory.ABOUT ->
            tr("config.hub.status.version", DesktopConfig.appVersion)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).widthIn(max = SettingsMaxWidth),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (currentCategory == null) {
            // ── Hub de Ajustes: tarjetas por categoría ──────────────────
            Text(tr("nav.settings"), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(2.dp))
            ConfigCategory.entries.forEach { category ->
                SettingsHubCard(
                    icon = when (category) {
                        ConfigCategory.CONNECTION -> AppIcons.Storage
                        ConfigCategory.LIBRARY -> AppIcons.Folder
                        ConfigCategory.DOWNLOADS -> AppIcons.Download
                        ConfigCategory.SAVE_SYNC -> AppIcons.Sync
                        ConfigCategory.ESDE -> AppIcons.Image
                        ConfigCategory.LANGUAGE -> AppIcons.Language
                        ConfigCategory.UPDATES -> AppIcons.Refresh
                        ConfigCategory.SYSTEM -> AppIcons.Settings
                        ConfigCategory.ABOUT -> AppIcons.Gamepad
                    },
                    title = tr(category.titleKey),
                    subtitle = tr(category.subtitleKey),
                    status = summaryFor(category),
                    highlight = when (category) {
                        ConfigCategory.CONNECTION -> connected
                        ConfigCategory.SYSTEM -> closeToTray
                        else -> false
                    },
                    onClick = { page = category.id },
                )
            }
        } else {
            // ── Subpágina de la categoría ───────────────────────────────
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = { page = null },
                    modifier = Modifier.desktopFocusVisual(shape = RoundedCornerShape(12.dp)),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(AppIcons.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("config.hub.back"))
                }
                Spacer(Modifier.width(12.dp))
                Text(tr(currentCategory.titleKey), style = MaterialTheme.typography.headlineSmall)
            }

            when (currentCategory) {
                ConfigCategory.CONNECTION -> {
                    SettingsSection(icon = AppIcons.Storage, title = tr("settings.server.title")) {
                        OutlinedTextField(
                            serverUrl.value,
                            { serverUrl.value = it },
                            label = { Text(tr("settings.server.url")) },
                            placeholder = { Text(tr("settings.server.url_placeholder")) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = { showQrDialog = true; state.startQrLogin(serverUrl.value) },
                                enabled = serverUrl.value.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                            ) { Text(tr("romm.connect_qr")) }
                            Spacer(Modifier.width(12.dp))
                            if (connected) {
                                Icon(
                                    AppIcons.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(tr("settings.server.connected"), color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                        Text(
                            tr("romm.qr.hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        if (connected) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    state.config.romsRoot = romsRoot.value
                                    state.disconnectRomM()
                                    serverUrl.value = ""
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error,
                                ),
                            ) { Text(tr("romm.disconnect")) }
                            Text(
                                tr("romm.disconnect_hint"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }

                ConfigCategory.LIBRARY -> {
                    SettingsSection(icon = AppIcons.Folder, title = tr("settings.roms.title")) {
                        OutlinedTextField(
                            romsRoot.value,
                            { romsRoot.value = it },
                            label = { Text(tr("common.roms_root_folder")) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        Row {
                            OutlinedButton(onClick = {
                                pickDirectory(tr("common.roms_root_folder"), romsRoot.value)?.let { romsRoot.value = it }
                            }) {
                                Icon(AppIcons.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("common.select_folder"))
                            }
                            Spacer(Modifier.width(12.dp))
                            Button(onClick = { state.config.romsRoot = romsRoot.value }) { Text(tr("common.save")) }
                        }
                        Text(
                            tr("settings.roms.hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    SettingsSection(icon = AppIcons.Search, title = tr("common.scan_library")) {
                        Text(
                            tr("settings.scan.description"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = state::scanLibrary,
                                enabled = connected && scanState !is DesktopAppState.ScanState.Running,
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                if (scanState is DesktopAppState.ScanState.Running) {
                                    CircularProgressIndicator(Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(tr("settings.scan.scan_now"))
                            }
                            Spacer(Modifier.width(12.dp))
                            when (val s = scanState) {
                                is DesktopAppState.ScanState.Running -> Text(
                                    s.status,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                is DesktopAppState.ScanState.Done -> Text(
                                    s.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                                DesktopAppState.ScanState.Idle -> Unit
                            }
                        }
                    }
                }

                ConfigCategory.DOWNLOADS -> {
                    SettingsSection(icon = AppIcons.Download, title = tr("settings.downloads.title")) {
                        Text(
                            tr("settings.downloads.parallel", maxDowns),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Slider(
                            value = maxDowns.toFloat(),
                            onValueChange = { state.setMaxConcurrentDownloads(it.toInt()) },
                            valueRange = 1f..5f,
                            steps = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                ConfigCategory.SAVE_SYNC -> {
                    SettingsSection(icon = AppIcons.Sync, title = tr("settings.saves.title")) {
                        Text(
                            tr("settings.saves.conflict_policy_prompt"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            es.davidadrianrg.atril.core.sync.ConflictPolicy.entries.forEach { p ->
                                FilterChip(
                                    selected = policy == p,
                                    onClick = { state.setConflictPolicy(p) },
                                    label = { Text(p.displayName) },
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            tr("settings.saves.backups_kept_prompt"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3, 5, 10, 20).forEach { n ->
                                FilterChip(
                                    selected = backupsKept == n,
                                    onClick = {
                                        state.setBackupsKept(n)
                                        backupsKept = DesktopConfig.backupsKept
                                    },
                                    label = { Text(n.toString()) },
                                )
                            }
                        }
                        Text(
                            tr("settings.saves.backup_hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                ConfigCategory.ESDE -> {
                    SettingsSection(icon = AppIcons.Image, title = tr("settings.esde.title")) {
                        OutlinedTextField(
                            esdeDir,
                            { esdeDir = it },
                            label = { Text(tr("common.esde_data_folder")) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        Row {
                            OutlinedButton(onClick = {
                                pickDirectory(tr("common.esde_data_folder"), esdeDir)?.let { esdeDir = it }
                            }) {
                                Icon(AppIcons.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("common.select_folder"))
                            }
                            Spacer(Modifier.width(12.dp))
                            Button(
                                onClick = {
                                    state.config.esdeDataDir = esdeDir
                                    state.exportEsde()
                                },
                                enabled = !esdeRunning,
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                if (esdeRunning) {
                                    CircularProgressIndicator(Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(tr("settings.esde.export"))
                            }
                        }
                        esdeStatus?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            tr("settings.esde.hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                ConfigCategory.LANGUAGE -> {
                    SettingsSection(icon = AppIcons.Language, title = tr("config.language.title")) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "" to tr("config.language.system"),
                                "en" to tr("config.language.en"),
                                "es" to tr("config.language.es"),
                            ).forEach { (tag, label) ->
                                FilterChip(
                                    selected = langTag == tag,
                                    onClick = { state.setLanguage(tag) },
                                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            tr("config.language.hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                ConfigCategory.UPDATES -> {
                    SettingsSection(icon = AppIcons.Refresh, title = tr("settings.updates.title")) {
                        val upd = updState
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = state::checkUpdate, enabled = !upd.checking && !upd.downloading) {
                                if (upd.checking) {
                                    CircularProgressIndicator(Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(tr("settings.updates.check"))
                            }
                            if (upd.info?.available == true && upd.info.downloadUrl != null && !upd.installed) {
                                Spacer(Modifier.width(10.dp))
                                Button(onClick = state::installUpdate, enabled = !upd.downloading) {
                                    if (upd.downloading) {
                                        CircularProgressIndicator(Modifier.size(14.dp))
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Text(
                                        if (upd.downloading) {
                                            tr("common.downloading")
                                        } else {
                                            tr("settings.updates.download_install", upd.info.latestVersion)
                                        },
                                    )
                                }
                            }
                            if (upd.restartAvailable) {
                                Spacer(Modifier.width(10.dp))
                                Button(onClick = state::restartApp) { Text(tr("settings.updates.restart_now")) }
                            }
                        }
                        if (upd.downloading && upd.totalBytes > 0) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { (upd.downloadedBytes.toFloat() / upd.totalBytes).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                "${formatBytes(upd.downloadedBytes)} / ${formatBytes(upd.totalBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (upd.info?.available == true && !upd.downloading) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                tr("settings.updates.available", upd.info.latestVersion, upd.info.currentVersion),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (upd.info.releaseNotes.isNotBlank()) {
                                var showNotes by remember { mutableStateOf(false) }
                                TextButton(onClick = { showNotes = !showNotes }) {
                                    Text(if (showNotes) tr("settings.updates.hide_notes") else tr("settings.updates.show_notes"))
                                }
                                if (showNotes) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Text(
                                            upd.info.releaseNotes,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier
                                                .padding(12.dp)
                                                .heightIn(max = 260.dp)
                                                .verticalScroll(rememberScrollState()),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            TextButton(onClick = state::skipUpdateVersion) { Text(tr("settings.updates.skip_version")) }
                        }
                        if (upd.info?.available == true && upd.info.latestVersion == state.config.skippedVersion) {
                            TextButton(onClick = state::recheckSkippedUpdate) { Text(tr("settings.updates.recheck")) }
                        }
                        upd.message?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                ConfigCategory.SYSTEM -> {
                    SettingsSection(icon = AppIcons.Settings, title = tr("settings.system.title")) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(tr("settings.system.close_to_tray"), style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    tr("settings.system.close_to_tray_hint"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(checked = closeToTray, onCheckedChange = {
                                closeToTray = it
                                DesktopConfig.closeToTray = it
                            })
                        }
                    }
                }

                ConfigCategory.ABOUT -> {
                    SettingsSection(icon = AppIcons.Gamepad, title = tr("settings.about.title")) {
                        Text(
                            tr("settings.about.version", DesktopConfig.appVersion),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            tr("settings.about.shortcuts"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (showQrDialog) {
        QrLoginDialog(
            state = qrState,
            onRetry = { state.startQrLogin(serverUrl.value) },
            onClose = { state.cancelQrLogin(); showQrDialog = false },
        )
        LaunchedEffect(qrState) {
            if (qrState is es.davidadrianrg.atril.core.auth.QrLoginState.Success) {
                delay(1200)
                state.cancelQrLogin()
                showQrDialog = false
            }
        }
    }
}



// ── Estantería (desktop) ─────────────────────────────────────────────

/**
 * Estantería (escritorio): todos los juegos descargados sobre baldas con los
 * colores del tema Material 3. Cada carátula usa su proporción real y se ve
 * completa; el detalle se abre dentro de la propia sección, igual que Android.
 */
@Composable
fun ShelfScreen(state: DesktopAppState) {
    var items by remember { mutableStateOf<List<Pair<DesktopLibrary.RomEntry, RomDto>>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    val selectedGame by state.selectedGame.collectAsState()
    var detailDto by remember { mutableStateOf<RomDto?>(null) }
    var platformFilter by remember { mutableStateOf<String?>(null) }
    val ratioCache = remember { mutableStateMapOf<String, Float>() }

    // El botón "Volver" de GameDetailPanel limpia selectedGame: cerramos el detalle.
    LaunchedEffect(selectedGame) {
        if (selectedGame == null) detailDto = null
    }

    LaunchedEffect(Unit) {
        val entries = state.library.roms()
        // Metadatos por plataforma (misma fuente que la Biblioteca).
        val platformMeta = entries.map { it.platformSlug }.distinct().associateWith { slug ->
            runCatching { state.fetchPlatformRomMeta(slug) }.getOrDefault(emptyMap())
        }
        val loaded = entries.map { entry ->
            val dto = platformMeta[entry.platformSlug]?.get(entry.romId)
                ?: state.fetchRomMeta(entry.romId)
                ?: RomDto(
                    id = entry.romId,
                    name = entry.name,
                    fileName = entry.fileName,
                    platformId = 0,
                    platformSlug = entry.platformSlug,
                )
            entry to dto
        }
        items = loaded.sortedBy { it.second.name.lowercase() }
        loading = false
    }

    val platformsInShelf = remember(items) {
        items.map { (entry, dto) -> (dto.platformSlug ?: entry.platformSlug) to shelfPlatformLabel(state, dto, entry) }
            .distinctBy { it.first }
            .sortedBy { it.second }
    }
    LaunchedEffect(platformsInShelf) {
        if (platformFilter != null && platformsInShelf.none { it.first == platformFilter }) {
            platformFilter = null
        }
    }
    val visibleItems = items.filter { (entry, dto) ->
        platformFilter == null || (dto.platformSlug ?: entry.platformSlug) == platformFilter
    }

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(
                    MaterialTheme.colorScheme.background,
                    MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ),
        ),
    ) {
        val dto = detailDto
        if (dto != null) {
            GameDetailPanel(GameCard(dto, 1, listOf(dto), true), state)
        } else {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            tr("nav.shelf"),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            tr("shelf.subtitle"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (visibleItems.isNotEmpty() || items.isNotEmpty()) {
                        Text(
                            tr("shelf.count", visibleItems.size.toString()),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                if (platformsInShelf.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = platformFilter == null,
                            onClick = { platformFilter = null },
                            modifier = Modifier.desktopFocusVisual(shape = RoundedCornerShape(50), scale = 1.05f),
                            label = { Text(tr("shelf.filter.all")) },
                        )
                        platformsInShelf.forEach { (slug, label) ->
                            FilterChip(
                                selected = platformFilter == slug,
                                onClick = { platformFilter = slug },
                                modifier = Modifier.desktopFocusVisual(shape = RoundedCornerShape(50), scale = 1.05f),
                                label = { Text(label) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                when {
                    loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    items.isEmpty() -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text(
                            tr("shelf.empty"),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    else -> BoxWithConstraints(Modifier.fillMaxSize()) {
                        val horizontalPadding = 16.dp
                        val spacing = 14.dp
                        val columns = ShelfLayout.columnsForWidth(
                            availableWidthDp = maxWidth.value,
                            horizontalPaddingDp = horizontalPadding.value,
                            minCardWidthDp = 170f,
                            spacingDp = spacing.value,
                            minColumns = 2,
                        )
                        val rows = ShelfLayout.rows(visibleItems, columns)
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = horizontalPadding,
                                end = horizontalPadding,
                                bottom = 28.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(rows, key = { row -> row.first().first.romId }) { rowItems ->
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                        horizontalArrangement = Arrangement.spacedBy(spacing),
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        rowItems.forEach { (entry, romDto) ->
                                            DesktopShelfCard(
                                                entry = entry,
                                                dto = romDto,
                                                state = state,
                                                ratioCache = ratioCache,
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    state.openGame(GameCard(romDto, 1, listOf(romDto), true))
                                                    detailDto = romDto
                                                },
                                            )
                                        }
                                        repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    DesktopShelfPlank()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopShelfPlank() {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(colors.outlineVariant))
        Box(
            Modifier.fillMaxWidth().height(10.dp).background(
                Brush.verticalGradient(
                    listOf(
                        colors.surfaceContainerHighest,
                        colors.surfaceContainerHigh,
                        colors.surfaceContainerLow,
                    ),
                ),
            ),
        )
        Box(Modifier.fillMaxWidth().height(2.dp).background(colors.outline.copy(alpha = 0.45f)))
    }
}

private fun shelfPlatformLabel(state: DesktopAppState, dto: RomDto, entry: DesktopLibrary.RomEntry): String {
    val slug = dto.platformSlug ?: entry.platformSlug
    return state.platforms.value.firstOrNull { it.slug == slug }?.name ?: slug.uppercase()
}

@Composable
private fun DesktopShelfCard(
    entry: DesktopLibrary.RomEntry,
    dto: RomDto,
    state: DesktopAppState,
    ratioCache: MutableMap<String, Float>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val platformLabel = shelfPlatformLabel(state, dto, entry)
    val cover = rememberShelfCover(
        coverUrl = dto.urlCover,
        pathCover = dto.pathCoverLarge ?: dto.pathCoverSmall,
        serverUrl = state.config.serverUrl,
        ratioCache = ratioCache,
    )
    // Bloque de texto de altura fija: 2 líneas de título + 1 línea de slug.
    val titleLineHeight = with(LocalDensity.current) {
        MaterialTheme.typography.labelMedium.lineHeight.toDp()
    }
    val titleBlockHeight = titleLineHeight * ShelfLayout.TITLE_LINES.toFloat()
    val slugLineHeight = with(LocalDensity.current) {
        MaterialTheme.typography.labelSmall.lineHeight.toDp()
    }
    val slugBlockHeight = slugLineHeight + 4.dp

    Card(
        modifier = modifier
            .fillMaxHeight()
            .desktopFocusVisual(shape = MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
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
        Column(Modifier.fillMaxWidth().fillMaxHeight().padding(8.dp)) {
            // Todas las tarjetas de la fila miden igual: el hueco sobrante va
            // arriba y carátula + texto quedan apoyados en la balda.
            Spacer(Modifier.weight(1f))
            ShelfCoverImage(cover = cover, gameName = dto.name, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(8.dp))

            Text(
                dto.name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = ShelfLayout.TITLE_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().height(titleBlockHeight),
            )

            Spacer(Modifier.height(4.dp))

            Text(
                platformLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = ShelfLayout.SLUG_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .height(slugBlockHeight)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}
