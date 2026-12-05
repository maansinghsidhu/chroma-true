package io.appfactory.chromatruelab.ui.screens.studio

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.chromatruelab.R
import io.appfactory.chromatruelab.domain.model.DaltonizationMode
import io.appfactory.chromatruelab.domain.model.ResistorDecodedResult
import io.appfactory.chromatruelab.domain.model.ReticleMode
import io.appfactory.chromatruelab.domain.model.SampledColorInfo
import io.appfactory.chromatruelab.domain.model.SurfaceExtractionResult
import io.appfactory.chromatruelab.domain.model.VisionFilterIntent
import io.appfactory.chromatruelab.platform.AppTier
import io.appfactory.chromatruelab.ui.components.DeltaEBadge
import io.appfactory.chromatruelab.ui.components.ProInstrumentBadge
import io.appfactory.chromatruelab.ui.components.SwatchChipSquare
import io.appfactory.chromatruelab.ui.theme.ChromaTabularMetricStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioTelemetryBar(
    state: StudioUiState,
    onAction: (StudioAction) -> Unit,
    onOpenPhotoPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val calLabel =
                if (state.calibration.isCalibrated) {
                    stringResource(R.string.cal_d65_format, state.calibration.estimatedCctKelvin)
                } else {
                    stringResource(R.string.cal_auto_awb)
                }
            CalibrationPill(
                label = calLabel,
                isCalibrated = state.calibration.isCalibrated,
                onClick = { if (state.calibration.isCalibrated) onAction(StudioAction.CLEAR_CALIBRATION) },
            )
            TelemetryActionIcons(
                state = state,
                onAction = onAction,
                onOpenPhotoPicker = onOpenPhotoPicker,
            )
        }
    }
}

@Composable
private fun CalibrationPill(
    label: String,
    isCalibrated: Boolean,
    onClick: () -> Unit,
) {
    val bg =
        if (isCalibrated) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    val tint =
        if (isCalibrated) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    val textColor =
        if (isCalibrated) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    val cdText =
        stringResource(
            if (isCalibrated) R.string.studio_cd_cal_reset_format else R.string.studio_cd_cal_status_format,
            label,
        )
    Surface(
        modifier =
        Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .let { mod -> if (isCalibrated) mod.clickable(onClick = onClick) else mod }
            .semantics { contentDescription = cdText },
        shape = RoundedCornerShape(10.dp),
        color = bg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(Icons.Outlined.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp), tint = tint)
            Text(
                text = label,
                style = ChromaTabularMetricStyle,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TelemetryActionIcons(
    state: StudioUiState,
    onAction: (StudioAction) -> Unit,
    onOpenPhotoPicker: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val ttsDesc =
        stringResource(if (state.isTtsAutoSpeak) R.string.studio_cd_tts_disable else R.string.studio_cd_tts_enable)
    val freezeDesc =
        stringResource(if (state.isFrozen) R.string.studio_cd_resume_sampling else R.string.studio_cd_freeze_frame)
    val torchDesc =
        stringResource(if (state.torchEnabled) R.string.studio_cd_torch_off else R.string.studio_cd_torch_on)

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ApertureCycleButton(
            aperture = state.aperture,
            onClick = {
                if (state.hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onAction(StudioAction.CYCLE_APERTURE)
            },
        )
        IconButton(
            onClick = {
                if (state.hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onAction(StudioAction.TOGGLE_AUTO_TTS)
            },
            modifier = Modifier.size(48.dp),
        ) {
            val tint =
                if (state.isTtsAutoSpeak) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = ttsDesc, tint = tint)
        }
        IconButton(
            onClick = {
                if (state.hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                onAction(StudioAction.TOGGLE_FROZEN)
            },
            modifier = Modifier.size(48.dp),
        ) {
            val icon = if (state.isFrozen) Icons.Outlined.PlayCircle else Icons.Outlined.PauseCircle
            val tint =
                if (state.isFrozen) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            Icon(icon, contentDescription = freezeDesc, tint = tint)
        }
        IconButton(onClick = { onAction(StudioAction.TOGGLE_TORCH) }, modifier = Modifier.size(48.dp)) {
            val icon = if (state.torchEnabled) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff
            val tint =
                if (state.torchEnabled) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            Icon(icon, contentDescription = torchDesc, tint = tint)
        }
        IconButton(onClick = onOpenPhotoPicker, modifier = Modifier.size(48.dp)) {
            Icon(
                Icons.Outlined.PhotoLibrary,
                contentDescription = stringResource(R.string.studio_cd_pick_photo),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ApertureCycleButton(
    aperture: io.appfactory.chromatruelab.domain.model.ApertureSize,
    onClick: () -> Unit,
) {
    val apertureCd = stringResource(R.string.studio_cd_aperture_format, stringResource(aperture.descriptionRes))
    Surface(
        modifier =
        Modifier
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = apertureCd },
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            Text(
                text = aperture.label,
                style = ChromaTabularMetricStyle.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReticleAndVisionControls(
    state: StudioUiState,
    onSelectReticle: (ReticleMode) -> Unit,
    onSelectDaltonization: (DaltonizationMode) -> Unit,
    onToggleIntent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ReticleMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.reticleMode == mode,
                    onClick = {
                        if (state.hapticsEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onSelectReticle(mode)
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    label = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stringResource(mode.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (mode == ReticleMode.SURFACE) {
                                ProInstrumentBadge(isProActive = state.tier == AppTier.PRO)
                            }
                        }
                    },
                )
            }
        }
        DaltonizationChipsRow(
            state = state,
            onSelectDaltonization = onSelectDaltonization,
            onToggleIntent = onToggleIntent,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DaltonizationChipsRow(
    state: StudioUiState,
    onSelectDaltonization: (DaltonizationMode) -> Unit,
    onToggleIntent: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DaltonizationMode.entries.forEach { mode ->
            val modeTitle = stringResource(mode.titleRes)
            FilterChip(
                selected = state.daltonizationMode == mode,
                onClick = {
                    if (state.hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onSelectDaltonization(mode)
                },
                modifier =
                Modifier.heightIn(min = 48.dp).semantics { contentDescription = modeTitle },
                label = {
                    Text(
                        "${mode.glyph} ${stringResource(mode.shortCodeRes)}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
        if (state.daltonizationMode != DaltonizationMode.NONE) {
            FilterChip(
                selected = state.filterIntent == VisionFilterIntent.SIMULATE,
                onClick = {
                    if (state.hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onToggleIntent()
                },
                modifier = Modifier.heightIn(min = 48.dp),
                label = {
                    Text(
                        stringResource(state.filterIntent.labelRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

@Composable
fun SpecimenReadoutCard(
    state: StudioUiState,
    onAction: (StudioAction) -> Unit,
    onOpenInspector: () -> Unit,
    onPreviewProSurface: () -> Unit,
    onRunSurfaceSegmentNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sample = state.sampledColor
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SpecimenHeaderRow(sample = sample, onSpeakNow = { onAction(StudioAction.SPEAK_NOW) })
            SpecimenMetricsBlock(sample = sample)
            when (state.reticleMode) {
                ReticleMode.RESISTOR -> ResistorDecodeStrip(result = state.resistorResult)
                ReticleMode.SURFACE ->
                    SurfaceExtractionStrip(
                        tier = state.tier,
                        extraction = state.surfaceExtraction,
                        isSegmenting = state.isSegmentingSurface,
                        hasPhotoOrCamera = state.loadedPhotoBitmap != null || state.cameraAvailable,
                        onPreviewPro = onPreviewProSurface,
                        onRunSurface = onRunSurfaceSegmentNow,
                    )
                ReticleMode.LOUPE -> Unit
            }
            SpecimenActionsRow(state = state, onAction = onAction, onOpenInspector = onOpenInspector)
        }
    }
}

@Composable
private fun SpecimenHeaderRow(
    sample: SampledColorInfo,
    onSpeakNow: () -> Unit,
) {
    val animatedSwatch by animateColorAsState(
        targetValue = Color(sample.calibratedArgb),
        animationSpec = tween(durationMillis = 120),
        label = "specimen_swatch",
    )
    val swatchDesc = stringResource(R.string.studio_cd_swatch_format, sample.hex)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
            Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(animatedSwatch)
                .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                .semantics { contentDescription = swatchDesc },
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = sample.plainEnglishName,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            sample.bestMatch?.let { best ->
                Text(
                    text = "${best.entry.code} · ${best.entry.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(onClick = onSpeakNow, modifier = Modifier.size(48.dp)) {
            Icon(
                Icons.AutoMirrored.Outlined.VolumeUp,
                contentDescription = stringResource(R.string.studio_cd_speak_color),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpecimenMetricsBlock(sample: SampledColorInfo) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        sample.bestMatch?.let { best ->
            DeltaEBadge(
                deltaE = best.deltaE2000,
                grade = best.grade,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
        Text(
            text = "${sample.hex}  RGB(${sample.red},${sample.green},${sample.blue})",
            style = ChromaTabularMetricStyle.copy(textDirection = TextDirection.Ltr),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.align(Alignment.CenterVertically),
        )
    }
    val labText =
        String.format(
            Locale.US,
            "L*a*b*(%.1f, %.1f, %.1f)",
            sample.lab.l,
            sample.lab.a,
            sample.lab.b,
        )
    val oklchText =
        String.format(
            Locale.US,
            "OKLCH(%.2f, %.2f, %.0f°)",
            sample.oklch.l,
            sample.oklch.c,
            sample.oklch.h,
        )
    Text(
        text = "$labText · $oklchText",
        style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpecimenActionsRow(
    state: StudioUiState,
    onAction: (StudioAction) -> Unit,
    onOpenInspector: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val compactPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = {
                if (state.hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                onAction(StudioAction.CALIBRATE_WHITE_PAPER)
            },
            contentPadding = compactPadding,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.studio_btn_white_cal), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FilledTonalButton(
            onClick = {
                if (state.hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                onAction(StudioAction.SAVE_SWATCH)
            },
            contentPadding = compactPadding,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.action_save), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Button(
            onClick = onOpenInspector,
            contentPadding = compactPadding,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.Science, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.studio_btn_inspect), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResistorDecodeStrip(result: ResistorDecodedResult?) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (result == null || result.bands.isEmpty()) {
                Text(
                    text = stringResource(R.string.studio_resistor_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${result.formattedOhms}  ${result.toleranceText}",
                        style = ChromaTabularMetricStyle.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.align(Alignment.CenterVertically),
                    ) {
                        result.bands.forEachIndexed { idx, b ->
                            val bandDesc = stringResource(R.string.studio_resistor_band_cd_format, idx + 1, b.label)
                            Column(
                                modifier =
                                Modifier.semantics(mergeDescendants = true) {
                                    contentDescription = bandDesc
                                },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier =
                                    Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(b.argb))
                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                                )
                                Text(
                                    text = b.label.take(3).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                Text(
                    text = result.wirePairLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SurfaceExtractionStrip(
    tier: AppTier,
    extraction: SurfaceExtractionResult?,
    isSegmenting: Boolean,
    hasPhotoOrCamera: Boolean,
    onPreviewPro: () -> Unit,
    onRunSurface: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            when {
                tier == AppTier.FREE -> SurfaceFreePromptRow(onPreviewPro)
                isSegmenting ->
                    Text(
                        text = stringResource(R.string.studio_surface_running),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                extraction != null -> SurfacePaletteResultStrip(extraction)
                else -> SurfaceReadyPromptRow(hasPhotoOrCamera, onRunSurface)
            }
        }
    }
}

@Composable
private fun SurfaceFreePromptRow(onPreviewPro: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.studio_surface_free_title), style = MaterialTheme.typography.labelLarge)
            Text(
                text = stringResource(R.string.studio_surface_free_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        FilledTonalButton(onClick = onPreviewPro, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.studio_btn_preview_pro))
        }
    }
}

@Composable
private fun SurfacePaletteResultStrip(extraction: SurfaceExtractionResult) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SurfaceMaskPreviewThumbnail(extraction = extraction)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.studio_surface_ai_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text =
                stringResource(
                    R.string.studio_surface_rejected_format,
                    (extraction.rejectedOutlierFraction * 100).toInt(),
                ),
                style = ChromaTabularMetricStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        extraction.dominantPalette.forEach { sw ->
            val swatchDesc = stringResource(R.string.studio_cd_palette_swatch_format, sw.plainName, sw.hex)
            Column(
                modifier = Modifier.semantics { contentDescription = swatchDesc },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SwatchChipSquare(argb = sw.argb, sizeDp = 32)
                Text(sw.hex, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
internal fun SurfaceMaskPreviewThumbnail(
    extraction: SurfaceExtractionResult,
    modifier: Modifier = Modifier,
) {
    val validDims = extraction.maskWidth > 0 && extraction.maskHeight > 0
    val pixels =
        extraction.maskPreviewArgb
            ?.takeIf { validDims && it.size >= extraction.maskWidth * extraction.maskHeight }
            ?: return
    val maskBitmap =
        remember(pixels, extraction.maskWidth, extraction.maskHeight) {
            Bitmap
                .createBitmap(
                    pixels,
                    extraction.maskWidth,
                    extraction.maskHeight,
                    Bitmap.Config.ARGB_8888,
                ).asImageBitmap()
        }
    Surface(
        modifier = modifier.size(48.dp),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Image(
            bitmap = maskBitmap,
            contentDescription = stringResource(R.string.studio_cd_surface_mask),
            contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.None,
            modifier = Modifier.size(48.dp),
        )
    }
}

@Composable
private fun SurfaceReadyPromptRow(
    hasPhotoOrCamera: Boolean,
    onRunSurface: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text =
            stringResource(
                if (hasPhotoOrCamera) {
                    R.string.studio_surface_ready_media
                } else {
                    R.string.studio_surface_ready_no_media
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        FilledTonalButton(onClick = onRunSurface, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.studio_btn_isolate))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OpticalBenchFallbackStage(
    hasCameraPermission: Boolean,
    cameraAvailable: Boolean,
    onRequestCamera: () -> Unit,
    onPickPhoto: () -> Unit,
    onSelectSampleArgb: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val referenceSwatches =
        listOf(
            stringResource(R.string.studio_ref_ral_olive) to 0xFF424632.toInt(),
            stringResource(R.string.studio_ref_signal_red) to 0xFFB81D13.toInt(),
            stringResource(R.string.studio_ref_cobalt_blue) to 0xFF1F3057.toInt(),
            stringResource(R.string.studio_ref_swiss_coffee) to 0xFFEDE8DC.toInt(),
            stringResource(R.string.studio_ref_terracotta) to 0xFFB85A3A.toInt(),
            stringResource(R.string.studio_ref_teal_mineral) to 0xFF1E5F5E.toInt(),
            stringResource(R.string.studio_ref_ochre_yellow) to 0xFFD99B16.toInt(),
            stringResource(R.string.studio_ref_white_paper) to 0xFFFDFBF4.toInt(),
        )
    val hint =
        stringResource(
            when {
                !hasCameraPermission -> R.string.studio_bench_hint_no_perm
                !cameraAvailable -> R.string.studio_bench_hint_no_cam
                else -> R.string.studio_bench_hint_default
            },
        )
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.studio_bench_title), style = MaterialTheme.typography.titleMedium)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!hasCameraPermission) {
                    Button(onClick = onRequestCamera, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.studio_btn_enable_camera),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                OutlinedButton(onClick = onPickPhoto, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.studio_btn_inspect_photo),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            OpticalReferenceSwatchesFlow(
                referenceSwatches = referenceSwatches,
                onSelectSampleArgb = onSelectSampleArgb,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OpticalReferenceSwatchesFlow(
    referenceSwatches: List<Pair<String, Int>>,
    onSelectSampleArgb: (Int) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        referenceSwatches.forEach { (label, argb) ->
            val refDesc = stringResource(R.string.studio_cd_reference_color_format, label)
            Surface(
                modifier =
                Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectSampleArgb(argb) }
                    .semantics(mergeDescendants = true) {
                        contentDescription = refDesc
                    },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SwatchChipSquare(argb = argb, sizeDp = 24)
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
