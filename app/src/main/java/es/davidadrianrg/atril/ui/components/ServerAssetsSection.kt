package es.davidadrianrg.atril.ui.components

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import es.davidadrianrg.atril.core.i18n.tr
import es.davidadrianrg.atril.core.remote.NetworkModule
import es.davidadrianrg.atril.core.remote.dto.SaveDto
import es.davidadrianrg.atril.core.remote.dto.StateDto
import es.davidadrianrg.atril.core.upload.UploadParts
import es.davidadrianrg.atril.data.sync.ManualSaveDownloader
import es.davidadrianrg.atril.ui.focus.atrilFocusVisual
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

/**
 * Guardados y save states que YA están en el servidor para este juego, con su
 * fecha, más subida manual de un fichero (para juegos/plataformas que no se
 * pueden automatizar).
 */
@Composable
fun ServerAssetsSection(
    romId: Int,
    serverUrl: String,
    apiKey: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var saves by remember { mutableStateOf<List<SaveDto>>(emptyList()) }
    var states by remember { mutableStateOf<List<StateDto>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var uploading by remember { mutableStateOf(false) }
    var downloadingId by remember { mutableStateOf<Int?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    fun reload() {
        if (serverUrl.isBlank() || apiKey.isBlank()) return
        scope.launch {
            loading = true
            runCatching {
                val api = NetworkModule.createApiService(serverUrl, apiKey)
                saves = api.getSaves(romId)
                states = api.getStates(romId)
            }
            loading = false
        }
    }

    LaunchedEffect(romId, serverUrl, apiKey) { reload() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            uploading = true
            val result = runCatching {
                val name = displayName(context, uri) ?: "save_${System.currentTimeMillis()}.sav"
                val tmp = File(context.cacheDir, name)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tmp.outputStream().use { input.copyTo(it) }
                }
                val api = NetworkModule.createApiService(serverUrl, apiKey)
                api.uploadSave(
                    file = UploadParts.saveFile(tmp),
                    romId = romId,
                    emulator = null,
                    deviceId = null,
                    slot = es.davidadrianrg.atril.core.sync.SyncSlots.DEFAULT,
                    overwrite = true,
                )
                tmp.delete()
            }
            uploading = false
            message = result.fold(
                { tr("saves.server.upload_ok") },
                { tr("saves.server.upload_error", it.message ?: "") },
            )
            if (result.isSuccess) reload()
        }
    }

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
                    Icons.Filled.Save,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    tr("saves.server.title"),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (loading || uploading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(
                        onClick = { reload() },
                        modifier = Modifier.atrilFocusVisual(
                            shape = androidx.compose.foundation.shape.CircleShape,
                            scale = 1.10f,
                        ),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = tr("saves.server.refresh"))
                    }
                }
            }

        if (!loading && saves.isEmpty() && states.isEmpty()) {
            Text(
                tr("saves.server.none"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        saves.forEach { save ->
            AssetRow(
                label = tr("saves.server.save"),
                fileName = save.fileName,
                meta = listOfNotNull(save.emulator, formatServerDate(save.updatedAt)).joinToString(" · "),
                trailing = {
                    if (downloadingId == save.id) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        IconButton(
                            onClick = {
                                downloadingId = save.id
                                message = null
                                scope.launch {
                                    val result = ManualSaveDownloader(context)
                                        .download(romId, save.id, save.fileName)
                                    downloadingId = null
                                    message = result.fold(
                                        { tr("saves.server.download_ok") },
                                        { tr("saves.server.download_error", it.message ?: "") },
                                    )
                                }
                            },
                            enabled = downloadingId == null,
                            modifier = Modifier.atrilFocusVisual(
                                shape = androidx.compose.foundation.shape.CircleShape,
                                scale = 1.10f,
                            ),
                        ) {
                            Icon(
                                Icons.Filled.Download,
                                contentDescription = tr("saves.server.download"),
                            )
                        }
                    }
                },
            )
        }
        states.forEach { state ->
            AssetRow(
                label = tr("saves.server.state"),
                fileName = state.fileName,
                meta = listOfNotNull(state.emulator, formatServerDate(state.updatedAt)).joinToString(" · "),
            )
        }

        FilledTonalButton(
            onClick = { picker.launch(arrayOf("*/*")) },
            enabled = !uploading && serverUrl.isNotBlank() && apiKey.isNotBlank(),
            modifier = Modifier.atrilFocusVisual(shape = RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
        ) {
            Text(tr("saves.server.manual"))
        }
        Text(
            tr("saves.server.manual_hint"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (uploading) {
            Text(
                tr("saves.server.uploading"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        message?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
        }
    }
}

@Composable
private fun AssetRow(
    label: String,
    fileName: String,
    meta: String,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                fileName,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            Text(
                meta.ifBlank { label },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (trailing != null) {
            trailing()
        } else {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

/** "2026-09-25T16:24:05" → "2026-09-25 16:24". */
internal fun formatServerDate(raw: String?): String =
    es.davidadrianrg.atril.core.ui.DetailFormat.formatServerDate(raw)

internal fun displayName(context: Context, uri: Uri): String? =
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
