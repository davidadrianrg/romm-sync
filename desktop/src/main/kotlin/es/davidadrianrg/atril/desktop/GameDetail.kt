@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package es.davidadrianrg.atril.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import es.davidadrianrg.atril.core.i18n.tr
import es.davidadrianrg.atril.core.remote.dto.RomDto
import es.davidadrianrg.atril.core.ui.DetailFormat
import java.net.URI

/**
 * Detalle de juego en escritorio — misma jerarquía que el RomDetailSheet de
 * Android: cabecera con portada, título y chips; acciones destacadas; y
 * tarjetas de sección para sinopsis, multimedia, información, ficheros,
 * etiquetas, guardados del servidor y sincronización.
 */
@Composable
fun GameDetailPanel(card: GameCard, state: DesktopAppState) {
    val tasks by state.tasks.collectAsState()
    val romsVersion by state.downloadedVersion.collectAsState()
    val groupIds = card.groupRoms.map { it.id }
    val downloading = tasks.any { it.romId in groupIds && it.active }
    val rep = card.rep

    var expandedSummary by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showMatchDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = state::closeGame,
                modifier = Modifier.desktopFocusVisual(shape = RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(AppIcons.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("game.back"))
            }
        }

        // ── Cabecera: portada, título y chips ──────────────────────────
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Box(Modifier.width(200.dp)) {
                CoverImage(
                    coverUrl = rep.urlCover,
                    pathCover = rep.pathCoverLarge ?: rep.pathCoverSmall,
                    serverUrl = state.config.serverUrl,
                    aspectRatio = 2f / 3f,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    rep.name,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                rep.platformSlug?.let { slug ->
                    DetailChip(
                        text = slug.uppercase(),
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (rep.regions.isNotEmpty()) {
                        DetailChip(regionsLabel(rep))
                    }
                    rep.revision?.takeIf { it.isNotBlank() }?.let {
                        DetailChip(tr("game.revision", it))
                    }
                    releaseYear(rep)?.let { DetailChip("$it") }
                    when {
                        card.downloaded -> DetailChip(
                            text = tr("game.detail.status.downloaded"),
                            container = MaterialTheme.colorScheme.secondaryContainer,
                            content = MaterialTheme.colorScheme.onSecondaryContainer,
                            icon = AppIcons.Done,
                        )
                        downloading -> DetailChip(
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
                ratingRow(rep)
            }
        }

        // ── Acciones principales ───────────────────────────────────────
        GameDetailSection(
            title = tr("game.detail.section.actions"),
            icon = AppIcons.Download,
        ) {
            when {
                card.downloaded -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            AppIcons.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            tr("common.downloaded"),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.desktopFocusVisual(shape = RoundedCornerShape(14.dp)),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        ) {
                            Icon(AppIcons.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("game.delete_download"))
                        }
                        if (state.isManualDownloaded(card)) {
                            Spacer(Modifier.width(10.dp))
                            OutlinedButton(
                                onClick = { state.unmarkDownloadedManually(card) },
                                modifier = Modifier.desktopFocusVisual(shape = RoundedCornerShape(14.dp)),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text(tr("library.unmark_downloaded"))
                            }
                        }
                    }
                }
                downloading -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(tr("common.downloading"))
                    }
                }
                else -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = { state.enqueue(card) },
                            modifier = Modifier.desktopFocusVisual(shape = RoundedCornerShape(14.dp)),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(AppIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(tr("common.download"))
                        }
                        Spacer(Modifier.width(10.dp))
                        OutlinedButton(
                            onClick = { state.markDownloadedManually(card) },
                            modifier = Modifier.desktopFocusVisual(shape = RoundedCornerShape(14.dp)),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(tr("library.mark_downloaded"))
                        }
                    }
                }
            }
        }

        // ── Sinopsis legible / colapsable ──────────────────────────────
        rep.summary?.takeIf { it.isNotBlank() }?.let { summary ->
            GameDetailSection(
                title = tr("game.detail.section.synopsis"),
                icon = AppIcons.Album,
            ) {
                Text(
                    summary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = if (expandedSummary) Int.MAX_VALUE else 4,
                    overflow = TextOverflow.Ellipsis,
                )
                if (summary.length > 160) {
                    TextButton(
                        onClick = { expandedSummary = !expandedSummary },
                        modifier = Modifier.desktopFocusVisual(shape = RoundedCornerShape(50), scale = 1.05f),
                    ) {
                        Text(if (expandedSummary) tr("game.summary.show_less") else tr("game.summary.show_more"))
                    }
                }
            }
        }

        // ── Multimedia ──
        val screenshots = rep.mergedScreenshots
        if (screenshots.isNotEmpty() || rep.youtubeVideoId != null) {
            GameDetailSection(
                title = tr("game.media.title"),
                icon = AppIcons.Image,
            ) {
                if (screenshots.isNotEmpty()) {
                    var viewerIndex by remember { mutableStateOf<Int?>(null) }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(screenshots.size) { index ->
                            val url = resolveMediaUrl(null, screenshots[index], state.config.serverUrl)
                            ScreenshotThumb(url) { viewerIndex = index }
                        }
                    }
                    viewerIndex?.let { index ->
                        ScreenshotViewerDialog(
                            urls = screenshots.map { resolveMediaUrl(null, it, state.config.serverUrl) },
                            initialIndex = index,
                            onDismiss = { viewerIndex = null },
                        )
                    }
                }
                rep.youtubeVideoId?.let { videoId ->
                    OutlinedButton(
                        onClick = { openTrailer(videoId) },
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(AppIcons.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("game.media.watch_trailer"))
                    }
                }
            }
        }

        // ── Información del fichero ────────────────────────────────────
        GameDetailSection(
            title = tr("game.detail.section.info"),
            icon = AppIcons.Storage,
        ) {
            val rows = buildList {
                add(tr("game.info.file") to rep.fileName)
                add(tr("game.info.size") to DetailFormat.formatBytes(rep.fileSizeBytes))
                rep.fileNameNoTags?.let { add(tr("game.info.clean_name") to it) }
                rep.fileExtension?.let { add(tr("game.info.extension") to it) }
                if (card.discCount > 1) {
                    add(tr("game.info.multi_file") to tr("game.info.multi_file_value", card.discCount))
                }
                rep.igdbId?.let { add(tr("game.detail.info.igdb") to it.toString()) }
            }
            rows.forEachIndexed { index, (label, value) ->
                DetailRow(label, value)
                if (index < rows.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
            }
        }

        // ── Archivos de la entrada (multi-disc = varios files en una ROM) ──
        if (rep.multi || rep.hasMultipleFiles || rep.files.size > 1) {
            GameDetailSection(
                title = tr("game.detail.section.files"),
                icon = AppIcons.Folder,
            ) {
                val fileRows = rep.files.ifEmpty {
                    listOf(es.davidadrianrg.atril.core.remote.dto.RomFileDto(rep.fileName, rep.fileSizeBytes))
                }
                if (fileRows.isEmpty()) {
                    Text(
                        tr("game.detail.files.empty"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                fileRows.forEachIndexed { index, file ->
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            file.filename,
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            DetailFormat.formatBytes(file.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (index < fileRows.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                }
            }
        }

        // ── Etiquetas: idiomas y géneros ───────────────────────────────
        if (rep.languages.isNotEmpty() || rep.genres.isNotEmpty()) {
            GameDetailSection(
                title = tr("game.detail.section.tags"),
                icon = AppIcons.Casino,
            ) {
                if (rep.languages.isNotEmpty()) {
                    Text(
                        tr("game.detail.tags.languages"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rep.languages.take(8).forEach { DetailChip(it) }
                    }
                }
                if (rep.genres.isNotEmpty()) {
                    Text(
                        tr("game.detail.tags.genres"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rep.genres.take(8).forEach { DetailChip(it) }
                    }
                }
            }
        }

        // ── Guardados y estados en el servidor (tarjeta) ───────────────
        ServerAssetsPanel(rep.id, state)

        // ── Config de sync por juego (tarjeta) ─────────────────────────
        if (card.downloaded) {
            RomSyncConfigSection(card, state, romsVersion)
        }

        // ── Buscar coincidencia (si el escaneo no reconoció el juego) ──
        OutlinedButton(
            onClick = { showMatchDialog = true },
            modifier = Modifier.desktopFocusVisual(shape = RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
        ) {
            Text(tr("library.match.title"))
        }
        if (showMatchDialog) {
            MatchRomDialogDesktop(
                romId = rep.id,
                initialName = rep.name,
                state = state,
                onDismiss = { showMatchDialog = false },
            )
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            icon = { Icon(AppIcons.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(tr("game.delete.title", rep.name)) },
            text = {
                Text(
                    if (card.discCount > 1) {
                        tr("game.delete.message_multi_disc")
                    } else {
                        tr("game.delete.message_single")
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    state.deleteDownload(card)
                    state.closeGame()
                }) { Text(tr("game.delete.confirm"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text(tr("common.cancel")) } },
        )
    }
}

/** Tarjeta de sección del detalle (equivalente a DetailSection de Android). */
@Composable
private fun GameDetailSection(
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
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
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
            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(text, style = MaterialTheme.typography.labelMedium, color = content)
        }
    }
}

/** Sección "Sincronización de partidas" del detalle (exclusión + ruta + copias). */
@Composable
private fun RomSyncConfigSection(card: GameCard, state: DesktopAppState, romsVersion: Int) {
    val entry = remember(card, romsVersion) { state.romEntry(card.rep.id) } ?: return
    var excluded by remember(card, romsVersion) { mutableStateOf(entry.excludedFromSync) }
    var savesPath by remember(card, romsVersion) { mutableStateOf(entry.savesPathOverride ?: "") }

    GameDetailSection(
        title = tr("common.save_sync"),
        icon = AppIcons.Sync,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("game.sync.exclude"), style = MaterialTheme.typography.bodyMedium)
                Text(
                    tr("game.sync.exclude_hint"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = excluded, onCheckedChange = {
                excluded = it
                state.setRomExcluded(card.rep.id, it)
            })
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

        Text(
            if (entry.savesPathOverride.isNullOrBlank()) tr("game.sync.path_inherited")
            else tr("game.sync.path_custom"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                savesPath,
                { savesPath = it },
                label = { Text(tr("game.sync.path_label")) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = { pickDirectory(tr("game.sync.saves_folder"), savesPath)?.let { savesPath = it } }) {
                Icon(AppIcons.FolderOpen, contentDescription = tr("common.select_folder"))
            }
        }
        Row {
            TextButton(onClick = {
                state.setRomSavesPath(card.rep.id, savesPath)
                state.showSnackbar(tr("game.sync.path_saved"))
            }) { Text(tr("game.sync.save_path")) }
            if (!entry.savesPathOverride.isNullOrBlank() || savesPath.isNotBlank()) {
                TextButton(onClick = {
                    savesPath = ""
                    state.setRomSavesPath(card.rep.id, null)
                }) { Text(tr("game.sync.reset")) }
            }
        }

        // ── Historial de copias de seguridad (versionado de saves) ──
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        val versions = remember(card, romsVersion, state.downloadedVersion.collectAsState().value) {
            state.saveBackupVersions(card.rep.id)
        }
        Text(tr("game.backups.title", versions.size), style = MaterialTheme.typography.titleSmall)
        Text(
            tr("game.backups.hint"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (versions.isEmpty()) {
            Text(
                tr("game.detail.backups.empty"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        versions.take(10).forEach { v ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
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
                TextButton(onClick = { state.restoreSaveBackup(v) }) { Text(tr("game.backups.restore")) }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            label,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            Modifier.weight(1.4f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun ratingRow(rep: RomDto) {
    val rating = rep.igdbMetadata?.totalRating?.toDoubleOrNull()
    if (rating != null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                AppIcons.Star,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                String.format("%.0f", rating),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
    }
}

private fun releaseYear(rep: RomDto): Int? {
    val ts = rep.igdbMetadata?.firstReleaseDate ?: return null
    return if (ts > 0) java.time.Instant.ofEpochSecond(ts).atZone(java.time.ZoneOffset.UTC).year else null
}

private fun regionsLabel(rep: RomDto): String = rep.regions.joinToString("/")

/** Miniatura de screenshot 16:9; click → visor. */
@Composable
private fun ScreenshotThumb(url: String?, onClick: () -> Unit) {
    if (url == null) return
    Card(
        modifier = Modifier.width(160.dp).aspectRatio(16f / 9f).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val bitmap = produceCover(url)
            if (bitmap != null) {
                androidx.compose.foundation.Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CircularProgressIndicator(Modifier.size(18.dp))
            }
        }
    }
}

/**
 * Visor de screenshots a pantalla completa con pager horizontal, contador
 * n/total y zoom alternante al hacer click — paridad con el
 * ScreenshotViewerDialog de Android. En desktop el diálogo se dimensiona al
 * tamaño de la ventana principal (DialogProperties no tiene el flag Android
 * usePlatformDefaultSize).
 */
@Composable
fun ScreenshotViewerDialog(urls: List<String?>, initialIndex: Int, onDismiss: () -> Unit) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    // Sin LocalWindow en desktop: se dimensiona a la pantalla completa.
    val screen = remember { java.awt.Toolkit.getDefaultToolkit().screenSize }
    val wDp = with(density) { (screen.width * 0.92).toInt().toDp() }
    val hDp = with(density) { (screen.height * 0.92).toInt().toDp() }

    Dialog(onDismissRequest = onDismiss) {
        val nonNull = urls.filterNotNull()
        val pagerState = androidx.compose.foundation.pager.rememberPagerState(
            initialPage = initialIndex.coerceIn(0, (nonNull.size - 1).coerceAtLeast(0)),
        ) { nonNull.size }
        var zoomed by remember { mutableStateOf(false) }
        Box(Modifier.size(wDp, hDp).background(Color.Black.copy(alpha = 0.95f))) {
            androidx.compose.foundation.pager.HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val bitmap = produceCover(nonNull[page])
                if (bitmap != null) {
                    androidx.compose.foundation.Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        contentScale = if (zoomed) ContentScale.FillBounds else ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().clickable { zoomed = !zoomed },
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
            }
            Text(
                "${pagerState.currentPage + 1} / ${nonNull.size}",
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp),
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
            ) {
                Icon(AppIcons.Close, contentDescription = tr("game.viewer.close"), tint = Color.White)
            }
        }
    }
}

private fun openTrailer(videoId: String) {
    runCatching {
        java.awt.Desktop.getDesktop().browse(URI("https://www.youtube.com/watch?v=$videoId"))
    }
}
