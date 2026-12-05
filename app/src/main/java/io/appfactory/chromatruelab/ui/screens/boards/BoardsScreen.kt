package io.appfactory.chromatruelab.ui.screens.boards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.chromatruelab.R
import io.appfactory.chromatruelab.data.local.ProjectBoardEntity
import io.appfactory.chromatruelab.data.local.SwatchEntity
import io.appfactory.chromatruelab.domain.model.MatchGrade
import io.appfactory.chromatruelab.platform.AccountState
import io.appfactory.chromatruelab.platform.AppTier
import io.appfactory.chromatruelab.platform.CloudSyncStatus
import io.appfactory.chromatruelab.ui.components.DeltaEBadge
import io.appfactory.chromatruelab.ui.components.ProInstrumentBadge
import io.appfactory.chromatruelab.ui.components.ProPreviewBottomSheet
import io.appfactory.chromatruelab.ui.components.SwatchChipSquare
import io.appfactory.chromatruelab.ui.theme.ChromaTabularMetricStyle

@Composable
fun BoardsScreen(
    viewModel: BoardsViewModel,
    snackbarHostState: SnackbarHostState,
    onInspectSwatch: () -> Unit,
    onNavigateToStudio: () -> Unit = {},
    onNavigateToAuth: () -> Unit = {},
    onNavigateToPlans: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.updateSheetOrStatus(clearStatus = true)
        }
    }

    BoardsListContent(
        state = state,
        viewModel = viewModel,
        onInspectSwatch = onInspectSwatch,
        onNavigateToStudio = onNavigateToStudio,
        onNavigateToAuth = onNavigateToAuth,
        modifier = modifier,
    )

    state.showProSheetFor?.let { title ->
        ProPreviewBottomSheet(
            featureTitle = title,
            onViewPlans = {
                viewModel.updateSheetOrStatus(proTitle = null)
                onNavigateToPlans()
            },
            onDismiss = { viewModel.updateSheetOrStatus(proTitle = null) },
        )
    }
}

@Composable
private fun BoardsListContent(
    state: BoardsUiState,
    viewModel: BoardsViewModel,
    onInspectSwatch: () -> Unit,
    onNavigateToStudio: () -> Unit,
    onNavigateToAuth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().imePadding().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchQueryChanged,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                label = { Text(stringResource(R.string.boards_search_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("boards_search_input"),
            )
        }
        item {
            SwatchBackupSyncCard(
                state = state,
                onNavigateToAuth = onNavigateToAuth,
                onSyncNow = viewModel::syncCloudNow,
            )
        }
        item {
            val proExportFeature = stringResource(R.string.boards_pro_feature_export)
            ExportStudioCard(
                tier = state.tier,
                onExport = { fmt -> viewModel.exportSwatches(fmt, null) },
                onPreviewPro = {
                    viewModel.updateSheetOrStatus(proTitle = proExportFeature)
                },
            )
        }
        item {
            CreateBoardCard(onCreate = { name -> viewModel.createBoardFromLatest(name, "") })
        }
        if (state.boards.isNotEmpty()) {
            item {
                Text(
                    stringResource(R.string.boards_section_projects_format, state.boards.size),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(state.boards, key = { "board_${it.id}" }) { board ->
                BoardCard(
                    board = board,
                    onExportPdf = { viewModel.exportSwatches(ExportFormat.PDF_PRINT, board) },
                    onExportSvg = { viewModel.exportSwatches(ExportFormat.SVG, board) },
                    onDelete = { viewModel.deleteBoard(board.id) },
                )
            }
        }
        item {
            Text(
                stringResource(R.string.boards_section_swatches_format, state.swatches.size),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        if (state.swatches.isEmpty()) {
            item {
                EmptySwatchesCard(
                    searchQuery = state.searchQuery,
                    onNavigateToStudio = onNavigateToStudio,
                )
            }
        } else {
            items(state.swatches, key = { "swatch_${it.id}" }) { swatch ->
                SavedSwatchRow(
                    swatch = swatch,
                    onInspect = {
                        viewModel.inspectSwatch(swatch)
                        onInspectSwatch()
                    },
                    onTogglePin = { viewModel.toggleWidgetPin(swatch) },
                    onDelete = { viewModel.deleteSwatch(swatch.id) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SwatchBackupSyncCard(
    state: BoardsUiState,
    onNavigateToAuth: () -> Unit,
    onSyncNow: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f, fill = false),
            ) {
                val leadIcon =
                    if (state.authCapabilities.isSignInSupported) {
                        Icons.Outlined.CloudSync
                    } else {
                        Icons.Outlined.FolderOpen
                    }
                Icon(leadIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val title =
                        stringResource(
                            if (state.authCapabilities.isSignInSupported) {
                                R.string.boards_backup_cloud_title
                            } else {
                                R.string.boards_backup_local_title
                            },
                        )
                    val subtitle = backupCardSubtitle(state)
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (state.authCapabilities.isSignInSupported) {
                val signedIn = state.accountState is AccountState.SignedIn
                val isSyncing = state.syncState.status == CloudSyncStatus.SYNCING
                OutlinedButton(
                    onClick = if (signedIn) onSyncNow else onNavigateToAuth,
                    enabled = !isSyncing,
                    modifier = Modifier.align(Alignment.CenterVertically).heightIn(min = 48.dp),
                ) {
                    Text(
                        text =
                        stringResource(
                            when {
                                !signedIn -> R.string.action_sign_in
                                isSyncing -> R.string.boards_syncing
                                else -> R.string.boards_btn_sync_now
                            },
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun backupCardSubtitle(state: BoardsUiState): String = when {
    !state.authCapabilities.isSignInSupported ->
        stringResource(R.string.boards_backup_local_count_format, state.swatches.size, state.boards.size)
    state.accountState is AccountState.SignedIn ->
        "${state.accountState.displayName} · ${stringResource(state.syncState.status.labelRes)}"
    else -> stringResource(R.string.boards_backup_cloud_subtitle)
}

@Composable
private fun CreateBoardCard(onCreate: (String) -> Unit) {
    var newBoardName by rememberSaveable { mutableStateOf("") }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.boards_create_title), style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = newBoardName,
                    onValueChange = { newBoardName = it },
                    label = { Text(stringResource(R.string.boards_create_name_label)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("boards_create_name_input"),
                )
                Button(
                    onClick = {
                        onCreate(newBoardName)
                        newBoardName = ""
                    },
                    modifier = Modifier.heightIn(min = 52.dp),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.action_create),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptySwatchesCard(
    searchQuery: String,
    onNavigateToStudio: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text =
                    stringResource(
                        if (searchQuery.isNotBlank()) {
                            R.string.boards_empty_search_title
                        } else {
                            R.string.boards_empty_vault_title
                        },
                    ),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            val message =
                if (searchQuery.isNotBlank()) {
                    stringResource(R.string.boards_empty_search_body_format, searchQuery.trim())
                } else {
                    stringResource(R.string.boards_empty_vault_body)
                }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (searchQuery.isBlank()) {
                FilledTonalButton(
                    onClick = onNavigateToStudio,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.boards_btn_open_studio),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExportStudioCard(
    tier: AppTier,
    onExport: (ExportFormat) -> Unit,
    onPreviewPro: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.boards_export_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                ProInstrumentBadge(isProActive = tier == AppTier.PRO)
            }
            if (tier == AppTier.FREE) {
                Text(
                    text = stringResource(R.string.boards_export_free_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilledTonalButton(onClick = onPreviewPro, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.boards_btn_preview_export),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExportFormat.entries.forEach { fmt ->
                        OutlinedButton(onClick = { onExport(fmt) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(fmt.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BoardCard(
    board: ProjectBoardEntity,
    onExportPdf: () -> Unit,
    onExportSvg: () -> Unit,
    onDelete: () -> Unit,
) {
    val previewColors =
        board.paletteHexesCsv
            .split(",")
            .mapNotNull { hex -> parseOpaqueHexArgb(hex) }
            .take(5)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = board.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = board.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.boards_cd_delete_board_format, board.name),
                    )
                }
            }
            if (previewColors.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    previewColors.forEach { argb -> SwatchChipSquare(argb = argb, sizeDp = 22) }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val svgDesc = stringResource(R.string.boards_cd_export_svg_format, board.name)
                val pdfDesc = stringResource(R.string.boards_cd_export_pdf_format, board.name)
                OutlinedButton(
                    onClick = onExportSvg,
                    modifier =
                    Modifier.heightIn(min = 48.dp).semantics {
                        contentDescription = svgDesc
                    },
                ) { Text(stringResource(R.string.boards_btn_svg), maxLines = 1) }
                FilledTonalButton(
                    onClick = onExportPdf,
                    modifier =
                    Modifier.heightIn(min = 48.dp).semantics {
                        contentDescription = pdfDesc
                    },
                ) { Text(stringResource(R.string.boards_btn_pdf), maxLines = 1) }
            }
        }
    }
}

private fun parseOpaqueHexArgb(rawHex: String): Int? {
    val clean = rawHex.trim().removePrefix("#")
    val rgb = if (clean.length == 6) clean.toIntOrNull(16) else null
    return rgb?.or(0xFF shl 24)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedSwatchRow(
    swatch: SwatchEntity,
    onInspect: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onInspect),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SwatchChipSquare(argb = swatch.calibratedArgb, sizeDp = 44)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = swatch.label,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = swatch.hex,
                        style = ChromaTabularMetricStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (swatch.ralCode.isNotBlank()) {
                        DeltaEBadge(deltaE = swatch.deltaE, grade = MatchGrade.fromDeltaE(swatch.deltaE))
                    }
                }
            }
            IconButton(onClick = onTogglePin, modifier = Modifier.size(48.dp)) {
                val tint =
                    if (swatch.pinnedOnWidget) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                Icon(
                    imageVector = Icons.Outlined.PushPin,
                    contentDescription =
                    stringResource(
                        if (swatch.pinnedOnWidget) R.string.boards_cd_unpin_widget else R.string.boards_cd_pin_widget,
                    ),
                    tint = tint,
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.boards_cd_delete_swatch),
                )
            }
        }
    }
}
