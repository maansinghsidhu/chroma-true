package io.appfactory.chromatruelab.ui.screens.inspector

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.chromatruelab.data.local.MultiLightComparisonEntity
import io.appfactory.chromatruelab.domain.model.ColorCatalogSource
import io.appfactory.chromatruelab.domain.model.ColorMatchResult
import io.appfactory.chromatruelab.domain.model.MatchGrade
import io.appfactory.chromatruelab.domain.model.PaletteSwatchItem
import io.appfactory.chromatruelab.domain.model.SurfaceExtractionResult
import io.appfactory.chromatruelab.platform.AppTier
import io.appfactory.chromatruelab.ui.components.ChannelMeterRow
import io.appfactory.chromatruelab.ui.components.DeltaEBadge
import io.appfactory.chromatruelab.ui.components.ProInstrumentBadge
import io.appfactory.chromatruelab.ui.components.ProPreviewBottomSheet
import io.appfactory.chromatruelab.ui.components.SwatchChipSquare
import io.appfactory.chromatruelab.ui.screens.studio.SurfaceMaskPreviewThumbnail
import io.appfactory.chromatruelab.ui.theme.ChromaTabularHeroStyle
import io.appfactory.chromatruelab.ui.theme.ChromaTabularMetricStyle

@Composable
fun InspectorScreen(
    viewModel: InspectorViewModel,
    isWideLayout: Boolean,
    snackbarHostState: SnackbarHostState,
    onNavigateToPlans: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatus()
        }
    }

    if (isWideLayout) {
        Row(
            modifier = modifier.fillMaxSize().imePadding().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ActiveSpecimenHeroCard(state)
                CatalogMatchesSection(state, viewModel::setSourceFilter)
            }
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                MultiLightCompareCard(state, viewModel)
                PaletteHarmoniesSection(state, viewModel)
            }
        }
    } else {
        Column(
            modifier = modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ActiveSpecimenHeroCard(state)
            CatalogMatchesSection(state, viewModel::setSourceFilter)
            MultiLightCompareCard(state, viewModel)
            PaletteHarmoniesSection(state, viewModel)
        }
    }

    state.showProSheetFor?.let { title ->
        ProPreviewBottomSheet(
            featureTitle = title,
            onViewPlans = {
                viewModel.setProSheet(null)
                onNavigateToPlans()
            },
            onDismiss = { viewModel.setProSheet(null) },
        )
    }
}

@Composable
private fun ActiveSpecimenHeroCard(state: InspectorUiState) {
    val s = state.sample
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier =
                    Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(s.calibratedArgb))
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                        .semantics { contentDescription = "Active specimen swatch ${s.plainEnglishName} ${s.hex}" },
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(s.plainEnglishName, style = MaterialTheme.typography.headlineSmall)
                    Text(s.hex, style = ChromaTabularHeroStyle, color = MaterialTheme.colorScheme.primary)
                    Text(
                        text =
                        "HSL(${s.hsl.h}°, ${s.hsl.s}%, ${s.hsl.l}%) · " +
                            "CMYK(${s.cmyk.c}, ${s.cmyk.m}, ${s.cmyk.y}, ${s.cmyk.k})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            ChannelMeterRow("■", "Red", "${s.red}", s.red / 255f, Color(0xFFC81E1E))
            ChannelMeterRow("▲", "Green", "${s.green}", s.green / 255f, Color(0xFF15803D))
            ChannelMeterRow("●", "Blue", "${s.blue}", s.blue / 255f, Color(0xFF1D4ED8))
            ChannelMeterRow(
                "◈",
                "CIELAB L* Lightness",
                "${"%.1f".format(s.lab.l)} / 100",
                (s.lab.l / 100.0).toFloat(),
                MaterialTheme.colorScheme.primary,
            )
            Text(
                text =
                "L*a*b*(${"%.1f".format(s.lab.l)}, ${"%.1f".format(s.lab.a)}, ${"%.1f".format(s.lab.b)}) · " +
                    "OKLCH(${"%.2f".format(s.oklch.l)}, ${"%.3f".format(s.oklch.c)}, ${"%.0f".format(s.oklch.h)}°)",
                style = ChromaTabularMetricStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CatalogMatchesSection(
    state: InspectorUiState,
    onSelectSource: (ColorCatalogSource?) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Perceptual CIELAB ΔE2000 Matches", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = state.sourceFilter == null,
                    onClick = { onSelectSource(null) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    label = { Text("All Catalogs") },
                )
                ColorCatalogSource.entries.forEach { src ->
                    FilterChip(
                        selected = state.sourceFilter == src,
                        onClick = { onSelectSource(src) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        label = { Text(src.label) },
                    )
                }
            }
            state.filteredMatches.forEach { match -> CatalogMatchRow(match) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CatalogMatchRow(match: ColorMatchResult) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SwatchChipSquare(argb = match.entry.argb, sizeDp = 38)
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(modifier = Modifier.padding(end = 8.dp)) {
                Text(
                    text = "${match.entry.code} · ${match.entry.name}",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${match.entry.source.label} (${match.entry.familyTag})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            DeltaEBadge(
                deltaE = match.deltaE2000,
                grade = match.grade,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
    }
}

@Composable
private fun MultiLightCompareCard(
    state: InspectorUiState,
    viewModel: InspectorViewModel,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.Compare, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Multi-Light Paint Shift Check", style = MaterialTheme.typography.titleMedium)
                }
                ProInstrumentBadge(isProActive = state.tier == AppTier.PRO)
            }
            if (state.tier == AppTier.FREE) {
                Text(
                    text =
                    "Compare Daylight vs. Warm Indoor Bulb readings side-by-side with ΔE2000 " +
                        "metamerism shift warnings before buying paint.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilledTonalButton(
                    onClick = { viewModel.setProSheet("Multi-Light Comparison Cards") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Preview Pro Multi-Light Cards")
                }
            } else {
                MultiLightProBody(state = state, viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun MultiLightProBody(
    state: InspectorUiState,
    viewModel: InspectorViewModel,
) {
    var pairTitle by rememberSaveable { mutableStateOf("") }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { viewModel.lockLight(true) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
            Text("Lock Light A")
        }
        OutlinedButton(onClick = { viewModel.lockLight(false) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
            Text("Lock Light B")
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        LightEndpointTile("Light A (Daylight)", state.lightA, Modifier.weight(1f))
        LightEndpointTile("Light B (Indoor)", state.lightB, Modifier.weight(1f))
    }
    state.liveShiftDeltaE?.let { de ->
        MultiLightShiftBanner(deltaE = de, threshold = state.deltaEAlertThreshold)
        OutlinedTextField(
            value = pairTitle,
            onValueChange = { pairTitle = it },
            label = { Text("Sample name (e.g., Living Room Wall)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                viewModel.saveMultiLightPair(pairTitle)
                pairTitle = ""
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("Save Multi-Light Card")
        }
    }
    state.savedComparisons.take(4).forEach { pair ->
        SavedComparisonRow(pair = pair, onDelete = { viewModel.deleteComparison(pair.id) })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MultiLightShiftBanner(
    deltaE: Double,
    threshold: Double,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DeltaEBadge(deltaE = deltaE, grade = MatchGrade.fromDeltaE(deltaE))
        if (deltaE >= threshold) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.align(Alignment.CenterVertically),
            ) {
                Icon(
                    Icons.Outlined.WarningAmber,
                    contentDescription = "High color shift warning",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Visible light shift (>= ${"%.1f".format(threshold)} ΔE)",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedComparisonRow(
    pair: MultiLightComparisonEntity,
    onDelete: () -> Unit,
) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SwatchChipSquare(pair.lightAArgb, sizeDp = 28)
        SwatchChipSquare(pair.lightBArgb, sizeDp = 28)
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Column(modifier = Modifier.padding(end = 6.dp)) {
                Text(
                    text = pair.title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${pair.lightALabel} vs ${pair.lightBLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            DeltaEBadge(
                deltaE = pair.deltaE2000,
                grade = MatchGrade.fromDeltaE(pair.deltaE2000),
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete comparison")
        }
    }
}

@Composable
private fun LightEndpointTile(
    placeholderTitle: String,
    endpoint: MultiLightEndpoint?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SwatchChipSquare(argb = endpoint?.argb ?: 0xFF808080.toInt(), sizeDp = 30)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = endpoint?.label ?: placeholderTitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = endpoint?.hex ?: "Not locked",
                    style = ChromaTabularMetricStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PaletteHarmoniesSection(
    state: InspectorUiState,
    viewModel: InspectorViewModel,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Palette Extractor & Paint Harmonies", style = MaterialTheme.typography.titleMedium)
                ProInstrumentBadge(isProActive = state.tier == AppTier.PRO)
            }
            if (state.tier == AppTier.FREE) {
                Text(
                    text =
                    "Extract 5 dominant CIELAB K-Means swatches from segmented surfaces plus " +
                        "Complementary, Triadic, and Trim Paint pairings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilledTonalButton(
                    onClick = { viewModel.setProSheet("CIELAB K-Means Palette & Paint Harmonies") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("Preview Pro Palette Studio")
                }
            } else {
                val ext = state.surfaceExtraction
                if (ext != null) {
                    ExtractedPaletteStrip(ext = ext, onSelect = viewModel::selectPaletteSwatch)
                } else {
                    Text(
                        text = "Tip: Choose Surface AI in Studio and tap a surface to extract its 5-swatch palette.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text("Harmonious & Trim Paint Suggestions", style = MaterialTheme.typography.labelLarge)
                state.harmonies.forEach { harmony ->
                    val paint = harmony.nearestPaint
                    val subtitle =
                        if (paint != null) {
                            "${harmony.hex} · Nearest: ${paint.entry.name} (ΔE ${"%.1f".format(paint.deltaE2000)})"
                        } else {
                            harmony.hex
                        }
                    Row(
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SwatchChipSquare(harmony.argb, sizeDp = 34)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${harmony.role} · ${harmony.plainName}", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExtractedPaletteStrip(
    ext: SurfaceExtractionResult,
    onSelect: (PaletteSwatchItem) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SurfaceMaskPreviewThumbnail(extraction = ext)
        Text(
            text = "Extracted Surface Palette",
            style = MaterialTheme.typography.labelLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ext.dominantPalette.forEach { sw ->
            val pct = (sw.proportion * 100).toInt()
            Surface(
                modifier =
                Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelect(sw) }
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Select ${sw.plainName} ${sw.hex}, $pct percent"
                    },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SwatchChipSquare(sw.argb, sizeDp = 40)
                    Text(sw.hex, style = ChromaTabularMetricStyle)
                    Text("$pct%", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
