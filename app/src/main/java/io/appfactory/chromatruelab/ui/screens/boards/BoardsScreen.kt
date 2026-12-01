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
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteOutline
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.chromatruelab.data.local.ProjectBoardEntity
import io.appfactory.chromatruelab.data.local.SwatchEntity
import io.appfactory.chromatruelab.domain.model.MatchGrade
import io.appfactory.chromatruelab.platform.AccountState
import io.appfactory.chromatruelab.platform.AppTier
import io.appfactory.chromatruelab.platform.DistributionInfo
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
        modifier = modifier,
    )

    state.showProSheetFor?.let { title ->
        ProPreviewBottomSheet(
            featureTitle = title,
            isBillingLive = state.isBillingLive,
            onUnlockProPreview = { viewModel.updateSheetOrStatus(unlockPro = true) },
            onDismiss = { viewModel.updateSheetOrStatus(proTitle = null) },
        )
    }
}

@Composable
private fun BoardsListContent(
    state: BoardsUiState,
    viewModel: BoardsViewModel,
    onInspectSwatch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = modifier.fillMaxSize().imePadding().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchQueryChanged,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                label = { Text("Search swatches by HEX, name, or RAL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            SwatchBackupSyncCard(
                accountState = state.accountState,
                isLiveFirebase = state.authCapabilities.isLiveFirebaseConfigured,
                onToggleAuth = { viewModel.toggleAccountSignIn(context) },
            )
        }
        item {
            ExportStudioCard(
                tier = state.tier,
                onExport = { fmt -> viewModel.exportSwatches(fmt, null) },
                onPreviewPro = {
                    viewModel.updateSheetOrStatus(proTitle = "Studio Board Export (SVG / CSS / ASE / PDF)")
                },
            )
        }
        item {
            CreateBoardCard(onCreate = { name -> viewModel.createBoardFromLatest(name, "") })
        }
        if (state.boards.isNotEmpty()) {
            item { Text("Project Boards (${state.boards.size})", style = MaterialTheme.typography.titleMedium) }
            items(state.boards, key = { "board_${it.id}" }) { board ->
                BoardCard(
                    board = board,
                    onExportPdf = { viewModel.exportSwatches(ExportFormat.PDF_PRINT, board) },
                    onExportSvg = { viewModel.exportSwatches(ExportFormat.SVG, board) },
                    onDelete = { viewModel.deleteBoard(board.id) },
                )
            }
        }
        item { Text("Saved Swatches (${state.swatches.size})", style = MaterialTheme.typography.titleMedium) }
        if (state.swatches.isEmpty()) {
            item { EmptySwatchesCard(searchQuery = state.searchQuery) }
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

@Composable
private fun SwatchBackupSyncCard(
    accountState: AccountState,
    isLiveFirebase: Boolean,
    onToggleAuth: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Outlined.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Swatch Backup & Sync", style = MaterialTheme.typography.titleSmall)
                val subtitle =
                    when (accountState) {
                        AccountState.SignedOut ->
                            if (DistributionInfo.IS_FOSS) {
                                "Offline local Room vault (FOSS)"
                            } else if (isLiveFirebase) {
                                "Optional Google Sign-In ready"
                            } else {
                                "Local OAuth Preview ready (offline)"
                            }
                        is AccountState.SignedIn -> "${accountState.displayName} · ${accountState.provider.label}"
                    }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(onClick = onToggleAuth, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(if (accountState is AccountState.SignedIn) "Sign Out" else "Connect")
            }
        }
    }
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
            Text("Create Project Board", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = newBoardName,
                    onValueChange = { newBoardName = it },
                    label = { Text("Board name (e.g., Kitchen Trim)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        onCreate(newBoardName)
                        newBoardName = ""
                    },
                    modifier = Modifier.heightIn(min = 52.dp),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Text("Create")
                }
            }
        }
    }
}

@Composable
private fun EmptySwatchesCard(searchQuery: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        val message =
            if (searchQuery.isNotBlank()) {
                "No saved swatches match \"${searchQuery.trim()}\"."
            } else {
                "No saved swatches yet. Sample any color in Studio and tap Save, " +
                    "then pin up to 4 swatches to your ChromaTrue Home Widget."
            }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
        )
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
                Text("Studio Board Export", style = MaterialTheme.typography.titleMedium)
                ProInstrumentBadge(isProActive = tier == AppTier.PRO)
            }
            if (tier == AppTier.FREE) {
                Text(
                    text = "Export swatch boards to SVG, CSS & Compose Color.kt, Adobe ASE, or Printable PDF cards.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilledTonalButton(onClick = onPreviewPro, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Preview Pro Export Studio")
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
                            Text(fmt.label)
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
                    Text(board.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = board.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete board ${board.name}")
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = onExportSvg,
                    modifier =
                    Modifier.heightIn(min = 48.dp).semantics {
                        contentDescription = "Export ${board.name} as SVG"
                    },
                ) { Text("SVG") }
                FilledTonalButton(
                    onClick = onExportPdf,
                    modifier =
                    Modifier.heightIn(min = 48.dp).semantics {
                        contentDescription = "Export ${board.name} as PDF"
                    },
                ) { Text("PDF") }
            }
        }
    }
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
                Text(swatch.label, style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(swatch.hex, style = ChromaTabularMetricStyle, color = MaterialTheme.colorScheme.primary)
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
                    contentDescription = if (swatch.pinnedOnWidget) "Unpin from Home Widget" else "Pin to Home Widget",
                    tint = tint,
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete swatch")
            }
        }
    }
}
