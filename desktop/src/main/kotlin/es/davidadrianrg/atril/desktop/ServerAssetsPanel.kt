package es.davidadrianrg.atril.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import es.davidadrianrg.atril.core.i18n.tr
import es.davidadrianrg.atril.core.remote.dto.SaveDto
import es.davidadrianrg.atril.core.remote.dto.StateDto
import es.davidadrianrg.atril.core.ui.DetailFormat
import kotlinx.coroutines.launch
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

/** Guardados/estados del servidor para un juego + subida manual (desktop). */
@Composable
fun ServerAssetsPanel(romId: Int, state: DesktopAppState) {
    var saves by remember { mutableStateOf<List<SaveDto>>(emptyList()) }
    var states by remember { mutableStateOf<List<StateDto>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var uploading by remember { mutableStateOf(false) }
    var downloadingId by remember { mutableStateOf<Int?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun reload() {
        scope.launch {
            loading = true
            saves = state.serverSaves(romId)
            states = state.serverStates(romId)
            loading = false
        }
    }

    LaunchedEffect(romId) { reload() }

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
                    AppIcons.Save,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    tr("saves.server.title"),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (loading || uploading) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    TextButton(onClick = { reload() }) { Text(tr("saves.server.refresh")) }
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
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            save.fileName,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            listOfNotNull(save.emulator, formatDate(save.updatedAt)).joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (downloadingId == save.id) {
                        CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        TextButton(
                            enabled = downloadingId == null,
                            onClick = {
                                downloadingId = save.id
                                message = null
                                scope.launch {
                                    val result = state.downloadServerSave(romId, save.id, save.fileName)
                                    downloadingId = null
                                    message = result.fold(
                                        { tr("saves.server.download_ok") },
                                        { tr("saves.server.download_error", it.message ?: "") },
                                    )
                                }
                            },
                        ) { Text(tr("saves.server.download"), style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
            states.forEach { st ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            st.fileName,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            listOfNotNull(st.emulator, formatDate(st.updatedAt)).joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            tr("saves.server.state"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            FilledTonalButton(
                enabled = !uploading,
                shape = RoundedCornerShape(14.dp),
                onClick = {
                    val picked = pickFile(tr("saves.server.manual")) ?: return@FilledTonalButton
                    scope.launch {
                        uploading = true
                        val result = state.uploadServerSave(romId, picked)
                        uploading = false
                        message = result.fold(
                            { tr("saves.server.upload_ok") },
                            { tr("saves.server.upload_error", it.message ?: "") },
                        )
                        if (result.isSuccess) reload()
                    }
                },
            ) { Text(tr("saves.server.manual")) }
            Text(
                tr("saves.server.manual_hint"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/** "2026-09-25T16:24:05" → "2026-09-25 16:24". */
private fun formatDate(raw: String?): String = DetailFormat.formatServerDate(raw)

/** Selector de fichero AWT (modal, mismo look que el resto del desktop). */
internal fun pickFile(title: String): File? {
    val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD)
    dialog.isVisible = true
    val dir = dialog.directory ?: return null
    val name = dialog.file ?: return null
    return File(dir, name)
}
