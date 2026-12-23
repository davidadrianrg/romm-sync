@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package es.davidadrianrg.atril.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.QrCode
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import es.davidadrianrg.atril.AtrilApplication
import es.davidadrianrg.atril.core.i18n.tr
import es.davidadrianrg.atril.core.ui.ConfigCategory
import es.davidadrianrg.atril.data.update.UpdateCheckResult
import es.davidadrianrg.atril.data.update.UpdateDownloadState
import es.davidadrianrg.atril.ui.components.FolderPickerDialog
import es.davidadrianrg.atril.ui.focus.InitialFocusEffect
import es.davidadrianrg.atril.ui.focus.atrilFocusVisual
import es.davidadrianrg.atril.ui.focus.requestFocusWhenReady
import es.davidadrianrg.atril.ui.viewmodel.ConfigViewModel
import es.davidadrianrg.atril.ui.viewmodel.LibraryScanState
import es.davidadrianrg.atril.util.hasAllFilesAccess
import es.davidadrianrg.atril.util.rememberNotificationPermissionState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigScreen() {
    val context = LocalContext.current
    val container = (context.applicationContext as AtrilApplication).container

    val viewModel: ConfigViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                ConfigViewModel(
                    container.settingsRepository,
                    container.romRepository,
                    container.saveSyncManager,
                    container.appUpdateChecker,
                    container.apkInstallHelper,
                )
            }
        }
    )

    val settings by viewModel.settings.collectAsState()
    val scanState by viewModel.scanState.collectAsState()
    val updateCheckState by viewModel.updateCheckState.collectAsState()
    val updateDownloadState by viewModel.updateDownloadState.collectAsState()
    val isChecking by viewModel.isCheckingUpdate.collectAsState()
    val installFeedback by viewModel.installFeedback.collectAsState()
    val compact = es.davidadrianrg.atril.ui.components.rememberWindowInfo().isCompact
    rememberNotificationPermissionState()

    var serverUrl by remember { mutableStateOf("") }
    var showQrDialog by remember { mutableStateOf(false) }
    val qrState by viewModel.qrLogin.collectAsState()

    // ── Hub de Configuración: null = tarjetas, si no subpágina ──────────
    var page by rememberSaveable { mutableStateOf<String?>(null) }
    val currentCategory = page?.let { id -> ConfigCategory.entries.firstOrNull { it.id == id } }
    var lastOpenedCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    val hubFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val backFocusRequester = remember { FocusRequester() }

    // B/Esc/Back en una subpágina vuelve al hub y recupera el foco en la
    // tarjeta que la abrió; al entrar, el foco inicial cae en la primera
    // tarjeta del hub o en el botón Volver de la subpágina.
    BackHandler(enabled = page != null) { page = null }
    LaunchedEffect(page) {
        if (page == null) {
            val targetId = lastOpenedCategoryId
                ?: ConfigCategory.entries.firstOrNull { it.androidVisible }?.id
            if (targetId != null) {
                val requester = hubFocusRequesters.getOrPut(targetId) { FocusRequester() }
                requestFocusWhenReady(requester)
            }
        } else {
            requestFocusWhenReady(backFocusRequester)
        }
    }

    // Estados compartidos entre el resumen del hub y las subpáginas.
    var saveSyncEnabledLocal by remember { mutableStateOf<Boolean?>(null) }
    val saveSyncEnabled by container.settingsRepository.saveSyncEnabled.collectAsState(initial = false)
    var esdeEnabledLocal by remember { mutableStateOf<Boolean?>(null) }
    val esdeEnabled by container.settingsRepository.esdeExportEnabled.collectAsState(initial = false)
    val languageTag by viewModel.language.collectAsState(initial = "")

    // ── Folder picker dialog state ───────────────────────────────────────
    var showRomsPicker by remember { mutableStateOf(false) }
    var showSecondaryRomsPicker by remember { mutableStateOf(false) }
    var showEsdePicker by remember { mutableStateOf(false) }

    LaunchedEffect(settings.serverUrl) {
        if (serverUrl.isEmpty() && settings.serverUrl.isNotEmpty()) serverUrl = settings.serverUrl
    }

    val esdeDataDir by container.settingsRepository.esdeDataDir.collectAsState(
        initial = es.davidadrianrg.atril.data.local.SettingsDataStore.DEFAULT_ESDE_DATA_DIR,
    )

    fun open(category: ConfigCategory) {
        lastOpenedCategoryId = category.id
        page = category.id
    }

    fun summaryFor(category: ConfigCategory): String = when (category) {
        ConfigCategory.CONNECTION ->
            if (settings.isConfigured) tr("config.hub.status.connected", serverUrl.ifBlank { settings.serverUrl })
            else tr("config.hub.status.not_connected")
        ConfigCategory.LIBRARY ->
            settings.romsRootPath.ifBlank { tr(category.subtitleKey) }
        ConfigCategory.DOWNLOADS ->
            tr("config.hub.status.downloads_parallel", settings.maxConcurrentDownloads)
        ConfigCategory.SAVE_SYNC ->
            if (saveSyncEnabledLocal ?: saveSyncEnabled) tr("config.hub.status.sync_on")
            else tr("config.hub.status.sync_off")
        ConfigCategory.ESDE ->
            if (esdeEnabledLocal ?: esdeEnabled) tr("config.hub.status.esde_on")
            else tr("config.hub.status.esde_off")
        ConfigCategory.LANGUAGE -> when (languageTag) {
            "" -> tr("config.language.system")
            "en" -> tr("config.language.en")
            else -> tr("config.language.es")
        }
        ConfigCategory.UPDATES -> tr("config.hub.status.version", viewModel.currentVersion)
        else -> tr(category.subtitleKey)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        currentCategory?.let { tr(it.titleKey) } ?: tr("nav.config"),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    if (currentCategory != null) {
                        IconButton(
                            onClick = { page = null },
                            modifier = Modifier.atrilFocusVisual(
                                shape = CircleShape,
                                scale = 1.10f,
                                focusRequester = backFocusRequester,
                            ),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = tr("config.hub.back"),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        }
    ) { padding ->
        if (currentCategory == null) {
            // ── Hub: tarjetas de categorías ─────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!hasAllFilesAccess()) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Spacer(modifier = Modifier.size(10.dp))
                                Text(
                                    tr("android.config.storage_permission_title"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                tr("android.config.storage_permission_message"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            FilledTonalButton(
                                onClick = { es.davidadrianrg.atril.util.requestAllFilesAccess(context) },
                                modifier = Modifier.atrilFocusVisual(
                                    shape = RoundedCornerShape(50),
                                    scale = 1.04f,
                                ),
                            ) {
                                Text(tr("android.config.grant_permission"))
                            }
                        }
                    }
                }

                ConfigCategory.entries.filter { it.androidVisible }.forEach { category ->
                    ConfigHubCard(
                        focusRequester = hubFocusRequesters.getOrPut(category.id) {
                            FocusRequester()
                        },
                        icon = when (category) {
                            ConfigCategory.CONNECTION -> Icons.Outlined.Dns
                            ConfigCategory.LIBRARY -> Icons.Outlined.Folder
                            ConfigCategory.DOWNLOADS -> Icons.Outlined.DownloadForOffline
                            ConfigCategory.SAVE_SYNC -> Icons.Outlined.Sync
                            ConfigCategory.ESDE -> Icons.Outlined.Folder
                            ConfigCategory.LANGUAGE -> Icons.Outlined.Language
                            else -> Icons.Outlined.SystemUpdateAlt
                        },
                        title = tr(category.titleKey),
                        subtitle = tr(category.subtitleKey),
                        status = summaryFor(category),
                        highlight = when (category) {
                            ConfigCategory.CONNECTION -> settings.isConfigured
                            ConfigCategory.SAVE_SYNC -> saveSyncEnabledLocal ?: saveSyncEnabled
                            ConfigCategory.ESDE -> esdeEnabledLocal ?: esdeEnabled
                            else -> false
                        },
                        onClick = { open(category) },
                    )
                }

                if (settings.isConfigured) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = tr("android.config.server_configured"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
        } else {
            // ── Subpágina de la categoría seleccionada ──────────────────
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (currentCategory) {
                    ConfigCategory.CONNECTION -> {
                        SettingsSection(
                            icon = Icons.Outlined.Dns,
                            title = tr("settings.server.title"),
                        ) {
                            OutlinedTextField(
                                value = serverUrl,
                                onValueChange = { serverUrl = it },
                                label = { Text(tr("settings.server.url")) },
                                placeholder = { Text(tr("settings.server.url_placeholder")) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri,
                                ),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { showQrDialog = true; viewModel.startQrLogin(serverUrl) },
                                enabled = serverUrl.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .atrilFocusVisual(shape = RoundedCornerShape(14.dp)),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.QrCode,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(tr("romm.connect_qr"))
                            }
                            Text(
                                tr("romm.qr.hint"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                            if (settings.isConfigured) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        tr("android.config.server_configured"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                androidx.compose.material3.OutlinedButton(
                                    onClick = { viewModel.disconnectRomM(); serverUrl = "" },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .atrilFocusVisual(shape = RoundedCornerShape(14.dp)),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error,
                                    ),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error),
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
                        SettingsSection(
                            icon = Icons.Outlined.Folder,
                            title = tr("settings.roms.title"),
                        ) {
                            OutlinedTextField(
                                value = settings.romsRootPath,
                                onValueChange = { viewModel.setRomsRootPath(it) },
                                label = { Text(tr("android.config.roms_root_path_label")) },
                                placeholder = { Text("/storage/emulated/0/ROMs") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FilledTonalButton(
                                onClick = { showRomsPicker = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .atrilFocusVisual(shape = RoundedCornerShape(14.dp)),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(
                                    Icons.Filled.Folder,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(tr("common.select_folder"))
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        tr("android.config.dual_paths_title"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        tr("android.config.dual_paths_hint"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.size(12.dp))
                                Switch(
                                    checked = settings.dualRomsPathsEnabled,
                                    onCheckedChange = { viewModel.setDualRomsPathsEnabled(it) },
                                    modifier = Modifier.atrilFocusVisual(
                                        shape = RoundedCornerShape(50),
                                        scale = 1.08f,
                                    ),
                                )
                            }

                            if (settings.dualRomsPathsEnabled) {
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = settings.secondaryRomsPath,
                                    onValueChange = { viewModel.setSecondaryRomsPath(it) },
                                    label = { Text(tr("android.config.secondary_path_label")) },
                                    placeholder = { Text("/storage/emulated/1/ROMs") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                FilledTonalButton(
                                    onClick = { showSecondaryRomsPicker = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .atrilFocusVisual(shape = RoundedCornerShape(14.dp)),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Icon(
                                        Icons.Filled.Folder,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(tr("android.config.select_sd_folder"))
                                }
                            }
                        }

                        SettingsSection(
                            icon = Icons.Outlined.Search,
                            title = tr("common.scan_library"),
                        ) {
                            Text(
                                tr("android.config.scan_hint"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            val isScanning = scanState is LibraryScanState.Scanning
                            FilledTonalButton(
                                onClick = { viewModel.scanLibrary(serverUrl, settings.apiKey) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .atrilFocusVisual(shape = RoundedCornerShape(14.dp)),
                                enabled = settings.isConfigured && !isScanning,
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                if (isScanning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(
                                        Icons.Filled.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(tr("settings.scan.scan_now"))
                            }

                            when (val s = scanState) {
                                is LibraryScanState.Scanning -> {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        s.platformName?.let { tr("android.config.scanning", it) } ?: tr("android.config.scan_preparing"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                is LibraryScanState.Done -> {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        if (s.detected > 0) {
                                            if (s.detected == 1) {
                                                tr("android.config.scan_done_single", s.detected, s.scanned)
                                            } else {
                                                tr("android.config.scan_done_plural", s.detected, s.scanned)
                                            }
                                        } else {
                                            tr("android.config.scan_done_none", s.scanned)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                                is LibraryScanState.Error -> {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        tr("common.error_detail", s.message),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                                LibraryScanState.Idle -> {}
                            }

                            if (!settings.isConfigured) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    tr("android.config.scan_needs_server"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }

                    ConfigCategory.DOWNLOADS -> {
                        SettingsSection(
                            icon = Icons.Outlined.DownloadForOffline,
                            title = tr("settings.downloads.title"),
                        ) {
                            Text(
                                if (settings.maxConcurrentDownloads == 1) {
                                    tr("android.config.downloads_parallel_one", settings.maxConcurrentDownloads)
                                } else {
                                    tr("android.config.downloads_parallel_many", settings.maxConcurrentDownloads)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Slider(
                                value = settings.maxConcurrentDownloads.toFloat(),
                                onValueChange = { viewModel.setMaxConcurrentDownloads(it.toInt()) },
                                valueRange = 1f..5f,
                                steps = 3,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tr("android.config.wifi_only_downloads"), style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        tr("android.config.wifi_only_downloads_hint"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Switch(
                                    checked = settings.wifiOnlyDownloads,
                                    onCheckedChange = { viewModel.setWifiOnlyDownloads(it) },
                                    modifier = Modifier.atrilFocusVisual(
                                        shape = RoundedCornerShape(50),
                                        scale = 1.08f,
                                    ),
                                )
                            }
                        }
                    }

                    ConfigCategory.SAVE_SYNC -> {
                        SettingsSection(
                            icon = Icons.Outlined.Sync,
                            title = tr("common.save_sync"),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tr("window.tray.sync_saves"), style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        tr("android.config.sync_saves_hint"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Switch(
                                    checked = saveSyncEnabledLocal ?: saveSyncEnabled,
                                    onCheckedChange = { enabled ->
                                        saveSyncEnabledLocal = enabled
                                        viewModel.setSaveSyncEnabled(enabled)
                                    },
                                    modifier = Modifier.atrilFocusVisual(
                                        shape = RoundedCornerShape(50),
                                        scale = 1.08f,
                                    ),
                                )
                            }

                            if (saveSyncEnabledLocal ?: saveSyncEnabled) {
                                Spacer(modifier = Modifier.height(12.dp))

                                val syncWifiOnly by viewModel.syncWifiOnly.collectAsState()
                                val syncChargingOnly by viewModel.syncChargingOnly.collectAsState()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tr("android.config.sync_wifi_only_label"), style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            tr("android.config.sync_wifi_only_hint"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Switch(
                                        checked = syncWifiOnly,
                                        onCheckedChange = { viewModel.setSyncConstraints(wifiOnly = it) },
                                        modifier = Modifier.atrilFocusVisual(
                                            shape = RoundedCornerShape(50),
                                            scale = 1.08f,
                                        ),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tr("android.config.sync_charging_only_label"), style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            tr("android.config.sync_charging_only_hint"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Switch(
                                        checked = syncChargingOnly,
                                        onCheckedChange = { viewModel.setSyncConstraints(chargingOnly = it) },
                                        modifier = Modifier.atrilFocusVisual(
                                            shape = RoundedCornerShape(50),
                                            scale = 1.08f,
                                        ),
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                val conflictPolicy by viewModel.conflictPolicy.collectAsState()
                                Text(tr("android.config.conflict_policy_prompt"), style = MaterialTheme.typography.bodyMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                androidx.compose.foundation.layout.FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    es.davidadrianrg.atril.core.sync.ConflictPolicy.entries.forEach { p ->
                                        FilterChip(
                                            selected = conflictPolicy == p.id,
                                            onClick = { viewModel.setConflictPolicy(p.id) },
                                            modifier = Modifier.atrilFocusVisual(
                                                shape = RoundedCornerShape(50),
                                                scale = 1.05f,
                                            ),
                                            label = { Text(p.displayName, style = MaterialTheme.typography.labelSmall) },
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                val backupKept by viewModel.backupKept.collectAsState()
                                Text(tr("android.config.backups_kept_prompt"), style = MaterialTheme.typography.bodyMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                androidx.compose.foundation.layout.FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    listOf(3, 5, 10, 20).forEach { n ->
                                        FilterChip(
                                            selected = backupKept == n,
                                            onClick = { viewModel.setBackupKept(n) },
                                            modifier = Modifier.atrilFocusVisual(
                                                shape = RoundedCornerShape(50),
                                                scale = 1.05f,
                                            ),
                                            label = { Text(n.toString(), style = MaterialTheme.typography.labelSmall) },
                                        )
                                    }
                                }
                                Text(
                                    tr("android.config.sync_backup_hint"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    ConfigCategory.ESDE -> {
                        SettingsSection(
                            icon = Icons.Outlined.Folder,
                            title = tr("settings.esde.title"),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tr("android.config.use_esde"), style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        tr("android.config.use_esde_hint"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Switch(
                                    checked = esdeEnabledLocal ?: esdeEnabled,
                                    onCheckedChange = { enabled ->
                                        esdeEnabledLocal = enabled
                                        viewModel.setEsdeExportEnabled(enabled)
                                    },
                                    modifier = Modifier.atrilFocusVisual(
                                        shape = RoundedCornerShape(50),
                                        scale = 1.08f,
                                    ),
                                )
                            }
                            if (esdeEnabledLocal ?: esdeEnabled) {
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = esdeDataDir,
                                    onValueChange = { viewModel.setEsdeDataPath(it) },
                                    label = { Text(tr("android.config.esde_data_dir_label")) },
                                    placeholder = { Text("/storage/emulated/0/ES-DE") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                FilledTonalButton(
                                    onClick = { showEsdePicker = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .atrilFocusVisual(shape = RoundedCornerShape(14.dp)),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Icon(
                                        Icons.Filled.Folder,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(tr("common.select_folder"))
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    tr("android.config.esde_data_hint"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    ConfigCategory.LANGUAGE -> {
                        SettingsSection(
                            icon = Icons.Outlined.Language,
                            title = tr("config.language.title"),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "" to tr("config.language.system"),
                                    "en" to tr("config.language.en"),
                                    "es" to tr("config.language.es"),
                                ).forEach { (tag, label) ->
                                    FilterChip(
                                        selected = languageTag == tag,
                                        onClick = { viewModel.setLanguage(tag) },
                                        modifier = Modifier.atrilFocusVisual(
                                            shape = RoundedCornerShape(50),
                                            scale = 1.05f,
                                        ),
                                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                tr("config.language.hint"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    ConfigCategory.UPDATES -> {
                        SettingsSection(
                            icon = Icons.Outlined.SystemUpdateAlt,
                            title = tr("settings.updates.title"),
                        ) {
                            Text(
                                tr("android.config.installed_version", viewModel.currentVersion),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            FilledTonalButton(
                                onClick = { viewModel.checkForUpdates() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .atrilFocusVisual(shape = RoundedCornerShape(14.dp)),
                                enabled = !isChecking,
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                if (isChecking) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(
                                        Icons.Outlined.SystemUpdateAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(tr("settings.updates.check"))
                            }

                            when (val r = updateCheckState) {
                                is UpdateCheckResult.UpdateAvailable -> {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        tr("android.config.update_available", r.latestVersion),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        tr("android.config.update_size", "%.1f".format(r.apkSize / 1024f / 1024f)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))

                                    if (r.releaseNotes.isNotBlank()) {
                                        var showNotes by remember { mutableStateOf(false) }
                                        TextButton(
                                            onClick = { showNotes = !showNotes },
                                            modifier = Modifier.atrilFocusVisual(
                                                shape = RoundedCornerShape(50),
                                                scale = 1.05f,
                                            ),
                                        ) {
                                            Text(if (showNotes) tr("settings.updates.hide_notes") else tr("settings.updates.show_notes"))
                                        }
                                        if (showNotes) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                shape = MaterialTheme.shapes.medium,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Text(
                                                    r.releaseNotes,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    modifier = Modifier
                                                        .padding(12.dp)
                                                        .heightIn(max = 260.dp)
                                                        .verticalScroll(rememberScrollState()),
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }

                                    val skipped by viewModel.skippedVersion.collectAsState()
                                    if (r.latestVersion == skipped) {
                                        Text(
                                            tr("android.config.version_skipped", r.latestVersion),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        FilledTonalButton(
                                            onClick = { viewModel.recheckSkippedVersion() },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .atrilFocusVisual(shape = RoundedCornerShape(14.dp)),
                                            shape = RoundedCornerShape(14.dp),
                                        ) { Text(tr("android.config.reoffer_version")) }
                                    } else {
                                        TextButton(
                                            onClick = { viewModel.skipCurrentVersion() },
                                            modifier = Modifier.atrilFocusVisual(
                                                shape = RoundedCornerShape(50),
                                                scale = 1.05f,
                                            ),
                                        ) {
                                            Text(tr("settings.updates.skip_version"))
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))

                                    when (val d = updateDownloadState) {
                                        is UpdateDownloadState.Downloading -> {
                                            LinearProgressIndicator(
                                                progress = { d.progress },
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                tr("android.config.update_downloading_progress", "%.0f".format(d.progress * 100)),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        is UpdateDownloadState.ReadyToInstall -> {
                                            Button(
                                                onClick = { viewModel.installUpdate() },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .atrilFocusVisual(shape = RoundedCornerShape(14.dp)),
                                                shape = RoundedCornerShape(14.dp),
                                            ) {
                                                Icon(
                                                    Icons.Outlined.SystemUpdateAlt,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(modifier = Modifier.size(6.dp))
                                                Text(tr("android.config.update_install_now"))
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                installFeedback
                                                    ?: tr("android.config.update_install_hint"),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (installFeedback != null) MaterialTheme.colorScheme.error
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        is UpdateDownloadState.Error -> {
                                            Text(
                                                tr("common.error_detail", d.message),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            FilledTonalButton(
                                                onClick = { viewModel.downloadUpdate() },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .atrilFocusVisual(shape = RoundedCornerShape(14.dp)),
                                                shape = RoundedCornerShape(14.dp),
                                            ) {
                                                Text(tr("android.config.update_retry_download"))
                                            }
                                        }
                                        UpdateDownloadState.Idle -> {
                                            FilledTonalButton(
                                                onClick = { viewModel.downloadUpdate() },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .atrilFocusVisual(shape = RoundedCornerShape(14.dp)),
                                                shape = RoundedCornerShape(14.dp),
                                            ) {
                                                Icon(
                                                    Icons.Outlined.DownloadForOffline,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(modifier = Modifier.size(6.dp))
                                                Text(tr("android.config.update_download", r.latestVersion))
                                            }
                                        }
                                    }
                                }
                                is UpdateCheckResult.Error -> {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        tr("common.error_detail", r.message),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                                UpdateCheckResult.UpToDate -> {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(
                                            tr("android.config.update_up_to_date"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                    }
                                }
                                null -> {}
                            }
                        }
                    }

                    else -> {}
                }
            }
        }
    }

    // ── Login con QR ─────────────────────────────────────────────────────
    if (showQrDialog) {
        QrLoginDialog(
            state = qrState,
            onRetry = { viewModel.startQrLogin(serverUrl) },
            onClose = { viewModel.cancelQrLogin(); showQrDialog = false },
        )
        LaunchedEffect(qrState) {
            if (qrState is es.davidadrianrg.atril.core.auth.QrLoginState.Success) {
                kotlinx.coroutines.delay(1200)
                viewModel.cancelQrLogin()
                showQrDialog = false
            }
        }
    }

    // ── Folder picker dialogs ───────────────────────────────────────────
    if (showRomsPicker) {
        FolderPickerDialog(
            initialPath = settings.romsRootPath.ifBlank {
                es.davidadrianrg.atril.data.local.SettingsDataStore.DEFAULT_ROMS_PATH
            },
            onDismiss = { showRomsPicker = false },
            onSelect = { path ->
                viewModel.setRomsRootPath(path)
                showRomsPicker = false
            },
        )
    }
    if (showEsdePicker) {
        FolderPickerDialog(
            initialPath = esdeDataDir.ifBlank {
                es.davidadrianrg.atril.data.local.SettingsDataStore.DEFAULT_ESDE_DATA_DIR
            },
            onDismiss = { showEsdePicker = false },
            onSelect = { path ->
                viewModel.setEsdeDataPath(path)
                showEsdePicker = false
            },
        )
    }
    if (showSecondaryRomsPicker) {
        FolderPickerDialog(
            initialPath = settings.secondaryRomsPath.ifBlank {
                es.davidadrianrg.atril.data.local.SettingsDataStore.DEFAULT_SECONDARY_ROMS_PATH
            },
            onDismiss = { showSecondaryRomsPicker = false },
            onSelect = { path ->
                viewModel.setSecondaryRomsPath(path)
                showSecondaryRomsPicker = false
            },
        )
    }
}

/** Tarjeta del hub de Configuración (estilo uniSave): icono, título, resumen y estado actual. */
@Composable
private fun ConfigHubCard(
    focusRequester: FocusRequester?,
    icon: ImageVector,
    title: String,
    subtitle: String,
    status: String,
    highlight: Boolean = false,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .atrilFocusVisual(shape = RoundedCornerShape(20.dp), focusRequester = focusRequester)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = if (highlight) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        status,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (highlight) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = tr("config.hub.open"),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsSection(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}
