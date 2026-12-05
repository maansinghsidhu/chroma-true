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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.chromatruelab.R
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
import java.util.Locale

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
            val activeSpecimenDesc =
                stringResource(R.string.inspector_cd_active_specimen_format, s.plainEnglishName, s.hex)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier =
                    Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(s.calibratedArgb))
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                        .semantics { contentDescription = activeSpecimenDesc },
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(s.plainEnglishName, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        s.hex,
                        style = ChromaTabularHeroStyle.copy(textDirection = TextDirection.Ltr),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text =
                        "HSL(${s.hsl.h}°, ${s.hsl.s}%, ${s.hsl.l}%) · " +
                            "CMYK(${s.cmyk.c}, ${s.cmyk.m}, ${s.cmyk.y}, ${s.cmyk.k})",
                        style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            ChannelMeterRow(
                "■",
                stringResource(R.string.inspector_channel_red),
                "${s.red}",
                s.red / 255f,
                Color(0xFFC81E1E),
            )
            ChannelMeterRow(
                "▲",
                stringResource(R.string.inspector_channel_green),
                "${s.green}",
                s.green / 255f,
                Color(0xFF15803D),
            )
            ChannelMeterRow(
                "●",
                stringResource(R.string.inspector_channel_blue),
                "${s.blue}",
                s.blue / 255f,
                Color(0xFF1D4ED8),
            )
            ChannelMeterRow(
                "◈",
                stringResource(R.string.inspector_channel_lightness),
                "${"%.1f".format(s.lab.l)} / 100",
                (s.lab.l / 100.0).toFloat(),
                MaterialTheme.colorScheme.primary,
            )
            val labText = String.format(Locale.US, "L*a*b*(%.1f, %.1f, %.1f)", s.lab.l, s.lab.a, s.lab.b)
            val oklchText =
                String.format(Locale.US, "OKLCH(%.2f, %.3f, %.0f°)", s.oklch.l, s.oklch.c, s.oklch.h)
            Text(
                text = "$labText · $oklchText",
                style = ChromaTabularMetricStyle.copy(textDirection = TextDirection.Ltr),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
            Text(stringResource(R.string.inspector_matches_title), style = MaterialTheme.typography.titleMedium)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = state.sourceFilter == null,
                    onClick = { onSelectSource(null) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    label = { Text(stringResource(R.string.inspector_filter_all)) },
                )
                ColorCatalogSource.entries.forEach { src ->
                    FilterChip(
                        selected = state.sourceFilter == src,
                        onClick = { onSelectSource(src) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        label = { Text(stringResource(src.labelRes)) },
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
                    text = "${stringResource(match.entry.source.labelRes)} (${match.entry.familyTag})",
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
                    Text(
                        stringResource(R.string.inspector_multilight_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                ProInstrumentBadge(isProActive = state.tier == AppTier.PRO)
            }
            if (state.tier == AppTier.FREE) {
                val proFeature = stringResource(R.string.inspector_pro_feature_multilight)
                Text(
                    text = stringResource(R.string.inspector_multilight_free_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilledTonalButton(
                    onClick = { viewModel.setProSheet(proFeature) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.inspector_btn_preview_multilight))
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
            Text(stringResource(R.string.inspector_btn_lock_a))
        }
        OutlinedButton(onClick = { viewModel.lockLight(false) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
            Text(stringResource(R.string.inspector_btn_lock_b))
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        LightEndpointTile(stringResource(R.string.inspector_light_a_placeholder), state.lightA, Modifier.weight(1f))
        LightEndpointTile(stringResource(R.string.inspector_light_b_placeholder), state.lightB, Modifier.weight(1f))
    }
    state.liveShiftDeltaE?.let { de ->
        MultiLightShiftBanner(deltaE = de, threshold = state.deltaEAlertThreshold)
        OutlinedTextField(
            value = pairTitle,
            onValueChange = { pairTitle = it },
            label = { Text(stringResource(R.string.inspector_sample_name_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("inspector_sample_name_input"),
        )
        Button(
            onClick = {
                viewModel.saveMultiLightPair(pairTitle)
                pairTitle = ""
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.inspector_btn_save_multilight))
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
                    contentDescription = stringResource(R.string.inspector_cd_shift_warning),
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.inspector_shift_warning_format, "%.1f".format(threshold)),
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
            Icon(
                Icons.Outlined.DeleteOutline,
                contentDescription = stringResource(R.string.inspector_cd_delete_comparison),
            )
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
                    text = endpoint?.hex ?: stringResource(R.string.inspector_not_locked),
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    stringResource(R.string.inspector_palette_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                ProInstrumentBadge(isProActive = state.tier == AppTier.PRO)
            }
            if (state.tier == AppTier.FREE) {
                val proPaletteFeature = stringResource(R.string.inspector_pro_feature_palette)
                Text(
                    text = stringResource(R.string.inspector_palette_free_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilledTonalButton(
                    onClick = { viewModel.setProSheet(proPaletteFeature) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.inspector_btn_preview_palette))
                }
            } else {
                val ext = state.surfaceExtraction
                if (ext != null) {
                    ExtractedPaletteStrip(ext = ext, onSelect = viewModel::selectPaletteSwatch)
                } else {
                    Text(
                        text = stringResource(R.string.inspector_palette_tip),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(stringResource(R.string.inspector_harmonies_subtitle), style = MaterialTheme.typography.labelLarge)
                state.harmonies.forEach { harmony ->
                    HarmonySuggestionRow(harmony = harmony)
                }
            }
        }
    }
}

@Composable
private fun HarmonySuggestionRow(harmony: io.appfactory.chromatruelab.domain.model.HarmonySuggestion) {
    val paint = harmony.nearestPaint
    val subtitle =
        if (paint != null) {
            stringResource(
                R.string.inspector_harmony_nearest_format,
                harmony.hex,
                paint.entry.name,
                "%.1f".format(paint.deltaE2000),
            )
        } else {
            harmony.hex
        }
    val localizedRole = localizedHarmonyRole(harmony.role)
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
            Text("$localizedRole · ${harmony.plainName}", style = MaterialTheme.typography.labelLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
            text = stringResource(R.string.inspector_extracted_palette_title),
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
            val paletteCd = stringResource(R.string.inspector_palette_cd_format, sw.plainName, sw.hex, pct)
            Surface(
                modifier =
                Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelect(sw) }
                    .semantics(mergeDescendants = true) {
                        contentDescription = paletteCd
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
                    Text(
                        stringResource(R.string.inspector_palette_pct_format, pct),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun localizedHarmonyRole(role: String): String = when (role) {
    "Complementary" -> stringResource(R.string.harmony_role_complementary)
    "Split Accent" -> stringResource(R.string.harmony_role_split_accent)
    "Triadic" -> stringResource(R.string.harmony_role_triadic)
    "Analogous" -> stringResource(R.string.harmony_role_analogous)
    "Trim Paint" -> stringResource(R.string.harmony_role_trim_paint)
    else -> role
}
