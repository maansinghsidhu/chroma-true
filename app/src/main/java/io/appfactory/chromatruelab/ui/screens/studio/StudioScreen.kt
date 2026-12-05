package io.appfactory.chromatruelab.ui.screens.studio

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.chromatruelab.R
import io.appfactory.chromatruelab.domain.color.DaltonizationShaders
import io.appfactory.chromatruelab.domain.model.DaltonizationMode
import io.appfactory.chromatruelab.ui.components.CalibratedCameraPreview
import io.appfactory.chromatruelab.ui.components.OpticalReticleOverlay
import io.appfactory.chromatruelab.ui.components.ProPreviewBottomSheet
import io.appfactory.chromatruelab.ui.components.capturePreviewBitmapSafely
import io.appfactory.chromatruelab.ui.theme.ChromaNeutralStudioScope
import kotlinx.coroutines.launch

@Composable
fun StudioScreen(
    viewModel: StudioViewModel,
    isWideLayout: Boolean,
    snackbarHostState: SnackbarHostState,
    onNavigateToInspector: () -> Unit,
    onNavigateToPlans: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasCameraPermission =
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
    }
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasCameraPermission = granted
        }
    val photoPickerLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                viewModel.loadPhotoFromUri(uri)
            }
        }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.onAction(StudioAction.CLEAR_STATUS)
        }
    }

    val openPhotoPicker: () -> Unit = {
        try {
            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: ActivityNotFoundException) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.studio_error_no_photo_picker))
            }
        }
    }
    val runSurfaceNow = {
        val bmp =
            state.loadedPhotoBitmap
                ?: capturePreviewBitmapSafely(previewViewRef)
                ?: createSyntheticSpecimenBitmap(state.sampledColor.rawArgb)
        viewModel.runSurfaceExtraction(bmp, state.tapNormX, state.tapNormY)
    }

    ChromaNeutralStudioScope {
        StudioContentLayout(
            isWideLayout = isWideLayout,
            state = state,
            hasCameraPermission = hasCameraPermission,
            previewViewProvider = { previewViewRef },
            onPreviewViewReady = { previewViewRef = it },
            onPreviewViewDisposed = { previewViewRef = null },
            onRequestCamera = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onPickPhoto = openPhotoPicker,
            onRunSurfaceNow = runSurfaceNow,
            onNavigateToInspector = onNavigateToInspector,
            viewModel = viewModel,
            modifier = modifier.background(MaterialTheme.colorScheme.background),
        )
    }

    state.showProSheetFor?.let { featureTitle ->
        ProPreviewBottomSheet(
            featureTitle = featureTitle,
            onViewPlans = {
                viewModel.onAction(StudioAction.DISMISS_PRO_SHEET)
                onNavigateToPlans()
            },
            onDismiss = { viewModel.onAction(StudioAction.DISMISS_PRO_SHEET) },
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun StudioContentLayout(
    isWideLayout: Boolean,
    state: StudioUiState,
    hasCameraPermission: Boolean,
    previewViewProvider: () -> PreviewView?,
    onPreviewViewReady: (PreviewView) -> Unit,
    onPreviewViewDisposed: () -> Unit,
    onRequestCamera: () -> Unit,
    onPickPhoto: () -> Unit,
    onRunSurfaceNow: () -> Unit,
    onNavigateToInspector: () -> Unit,
    viewModel: StudioViewModel,
    modifier: Modifier = Modifier,
) {
    val viewport: @Composable (Modifier, Boolean) -> Unit = { stageModifier, scrollFallback ->
        OpticalViewportStage(
            state = state,
            hasCameraPermission = hasCameraPermission,
            isWideFallback = scrollFallback,
            onRequestCamera = onRequestCamera,
            onPickPhoto = onPickPhoto,
            onPreviewViewReady = onPreviewViewReady,
            onPreviewViewDisposed = onPreviewViewDisposed,
            onTapViewport = { nx, ny ->
                viewModel.onPreviewTap(nx, ny, capturePreviewBitmapSafely(previewViewProvider()))
            },
            viewModel = viewModel,
            modifier = stageModifier,
        )
    }

    if (isWideLayout) {
        Row(
            modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(modifier = Modifier.weight(1.1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioTelemetryBar(state = state, onAction = viewModel::onAction, onOpenPhotoPicker = onPickPhoto)
                viewport(Modifier.weight(1f).fillMaxWidth(), true)
            }
            Column(
                modifier = Modifier.weight(0.9f).fillMaxHeight().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ReticleAndVisionControls(
                    state = state,
                    onSelectReticle = viewModel::setReticleMode,
                    onSelectDaltonization = viewModel::setDaltonizationMode,
                    onToggleIntent = { viewModel.onAction(StudioAction.TOGGLE_VISION_INTENT) },
                )
                SpecimenReadoutCard(
                    state = state,
                    onAction = viewModel::onAction,
                    onOpenInspector = onNavigateToInspector,
                    onPreviewProSurface = { viewModel.onAction(StudioAction.SHOW_PRO_SURFACE) },
                    onRunSurfaceSegmentNow = onRunSurfaceNow,
                )
            }
        }
    } else {
        val hasMediaViewport = state.loadedPhotoBitmap != null || (hasCameraPermission && state.cameraAvailable)
        val compactStageModifier =
            if (hasMediaViewport) {
                Modifier.fillMaxWidth().heightIn(min = 210.dp, max = 285.dp)
            } else {
                Modifier.fillMaxWidth()
            }
        Column(
            modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StudioTelemetryBar(state = state, onAction = viewModel::onAction, onOpenPhotoPicker = onPickPhoto)
            viewport(compactStageModifier, false)
            ReticleAndVisionControls(
                state = state,
                onSelectReticle = viewModel::setReticleMode,
                onSelectDaltonization = viewModel::setDaltonizationMode,
                onToggleIntent = { viewModel.onAction(StudioAction.TOGGLE_VISION_INTENT) },
            )
            SpecimenReadoutCard(
                state = state,
                onAction = viewModel::onAction,
                onOpenInspector = onNavigateToInspector,
                onPreviewProSurface = { viewModel.onAction(StudioAction.SHOW_PRO_SURFACE) },
                onRunSurfaceSegmentNow = onRunSurfaceNow,
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun OpticalViewportStage(
    state: StudioUiState,
    hasCameraPermission: Boolean,
    isWideFallback: Boolean,
    onRequestCamera: () -> Unit,
    onPickPhoto: () -> Unit,
    onPreviewViewReady: (PreviewView) -> Unit,
    onPreviewViewDisposed: () -> Unit,
    onTapViewport: (Float, Float) -> Unit,
    viewModel: StudioViewModel,
    modifier: Modifier = Modifier,
) {
    when {
        state.loadedPhotoBitmap != null ->
            LoadedPhotoViewport(
                photo = state.loadedPhotoBitmap,
                state = state,
                onTapViewport = onTapViewport,
                onClearPhoto = { viewModel.onAction(StudioAction.CLEAR_PHOTO) },
                modifier = modifier,
            )
        hasCameraPermission && state.cameraAvailable ->
            LiveCameraViewport(
                state = state,
                onSampleLive = viewModel::onLiveFrameSampled,
                onPreviewViewReady = onPreviewViewReady,
                onPreviewViewDisposed = onPreviewViewDisposed,
                onCameraUnavailable = { viewModel.onAction(StudioAction.CAMERA_UNAVAILABLE) },
                onTapViewport = onTapViewport,
                modifier = modifier,
            )
        else -> {
            val fallbackWrapperModifier =
                if (isWideFallback) modifier.verticalScroll(rememberScrollState()) else modifier
            Box(modifier = fallbackWrapperModifier) {
                OpticalBenchFallbackStage(
                    hasCameraPermission = hasCameraPermission,
                    cameraAvailable = state.cameraAvailable,
                    onRequestCamera = onRequestCamera,
                    onPickPhoto = onPickPhoto,
                    onSelectSampleArgb = viewModel::sampleBenchmarkColor,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun LoadedPhotoViewport(
    photo: Bitmap,
    state: StudioUiState,
    onTapViewport: (Float, Float) -> Unit,
    onClearPhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bestArgb = state.sampledColor.bestMatch?.entry?.argb ?: state.sampledColor.calibratedArgb
    val colorFilter =
        if (state.daltonizationMode != DaltonizationMode.NONE) {
            val matrix = DaltonizationShaders.colorMatrix20(state.daltonizationMode, state.filterIntent)
            ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(matrix))
        } else {
            null
        }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val fitBounds =
        remember(containerSize, photo.width, photo.height) {
            computeFitImageBounds(
                containerSize.width.toFloat(),
                containerSize.height.toFloat(),
                photo.width,
                photo.height,
            )
        }
    val overlayNormX = mapFitAxisToOverlay(state.tapNormX, fitBounds.left, fitBounds.width, containerSize.width)
    val overlayNormY = mapFitAxisToOverlay(state.tapNormY, fitBounds.top, fitBounds.height, containerSize.height)
    val photoStageDesc = stringResource(R.string.studio_cd_photo_stage)
    val sampleCenterLabel = stringResource(R.string.studio_action_sample_photo_center)
    Box(
        modifier =
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .onSizeChanged { containerSize = it }
            .semantics {
                contentDescription = photoStageDesc
                onClick(label = sampleCenterLabel) {
                    onTapViewport(0.5f, 0.5f)
                    true
                }
            }.pointerInput(photo, fitBounds) {
                detectTapGestures { offset ->
                    val bounds = fitBounds
                    if (bounds.width > 0f && bounds.height > 0f) {
                        val nx = ((offset.x - bounds.left) / bounds.width).takeIf { it.isFinite() } ?: 0.5f
                        val ny = ((offset.y - bounds.top) / bounds.height).takeIf { it.isFinite() } ?: 0.5f
                        onTapViewport(nx.coerceIn(0f, 1f), ny.coerceIn(0f, 1f))
                    }
                }
            },
    ) {
        Image(
            bitmap = photo.asImageBitmap(),
            contentDescription = stringResource(R.string.studio_cd_loaded_photo),
            contentScale = ContentScale.Fit,
            colorFilter = colorFilter,
            modifier = Modifier.fillMaxSize(),
        )
        PhotoReticleStageOverlay(
            state = state,
            bestArgb = bestArgb,
            overlayNormX = overlayNormX,
            overlayNormY = overlayNormY,
            fitBounds = fitBounds,
            containerSize = containerSize,
        )
        FilledTonalButton(
            onClick = onClearPhoto,
            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.Close, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text(
                stringResource(R.string.studio_btn_live_camera),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PhotoReticleStageOverlay(
    state: StudioUiState,
    bestArgb: Int,
    overlayNormX: Float,
    overlayNormY: Float,
    fitBounds: FitImageBounds,
    containerSize: IntSize,
) {
    val resistorBandFracs =
        listOf(0.41f, 0.46f, 0.51f, 0.58f).map { f ->
            mapFitAxisToOverlay(f, fitBounds.left, fitBounds.width, containerSize.width)
        }
    val resistorSpanLeft = mapFitAxisToOverlay(0.33f, fitBounds.left, fitBounds.width, containerSize.width)
    val resistorSpanRight = mapFitAxisToOverlay(0.67f, fitBounds.left, fitBounds.width, containerSize.width)
    val resistorCenterY = mapFitAxisToOverlay(0.5f, fitBounds.top, fitBounds.height, containerSize.height)
    OpticalReticleOverlay(
        mode = state.reticleMode,
        aperture = state.aperture,
        sampledArgb = state.sampledColor.calibratedArgb,
        matchedArgb = bestArgb,
        tapNormX = overlayNormX,
        tapNormY = overlayNormY,
        resistorBands = state.resistorResult?.bands ?: emptyList(),
        resistorSpanLeftNorm = resistorSpanLeft,
        resistorSpanWidthNorm = (resistorSpanRight - resistorSpanLeft).coerceAtLeast(0.12f),
        resistorCenterYNorm = resistorCenterY,
        resistorBandFracs = resistorBandFracs,
    )
}

@Suppress("LongParameterList")
@Composable
private fun LiveCameraViewport(
    state: StudioUiState,
    onSampleLive: (Int, List<Int>?) -> Unit,
    onPreviewViewReady: (PreviewView) -> Unit,
    onPreviewViewDisposed: () -> Unit,
    onCameraUnavailable: () -> Unit,
    onTapViewport: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    DisposableEffect(Unit) {
        onDispose { onPreviewViewDisposed() }
    }
    val bestArgb = state.sampledColor.bestMatch?.entry?.argb ?: state.sampledColor.calibratedArgb
    val liveStageDesc = stringResource(R.string.studio_cd_live_camera_stage)
    val sampleCenterLabel = stringResource(R.string.studio_action_sample_camera_center)
    Box(
        modifier =
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .semantics {
                contentDescription = liveStageDesc
                onClick(label = sampleCenterLabel) {
                    onTapViewport(0.5f, 0.5f)
                    true
                }
            }.pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (size.width > 0 && size.height > 0) {
                        val nx = (offset.x / size.width.toFloat()).takeIf { it.isFinite() } ?: 0.5f
                        val ny = (offset.y / size.height.toFloat()).takeIf { it.isFinite() } ?: 0.5f
                        onTapViewport(nx.coerceIn(0f, 1f), ny.coerceIn(0f, 1f))
                    }
                }
            },
    ) {
        CalibratedCameraPreview(
            aperture = state.aperture,
            reticleMode = state.reticleMode,
            tapNormX = state.tapNormX,
            tapNormY = state.tapNormY,
            daltonizationMode = state.daltonizationMode,
            filterIntent = state.filterIntent,
            torchEnabled = state.torchEnabled,
            isFrozen = state.isFrozen,
            onSampleLiveArgb = onSampleLive,
            onPreviewViewReady = onPreviewViewReady,
            onCameraUnavailable = onCameraUnavailable,
            modifier = Modifier.fillMaxSize(),
        )
        OpticalReticleOverlay(
            mode = state.reticleMode,
            aperture = state.aperture,
            sampledArgb = state.sampledColor.calibratedArgb,
            matchedArgb = bestArgb,
            tapNormX = state.tapNormX,
            tapNormY = state.tapNormY,
            resistorBands = state.resistorResult?.bands ?: emptyList(),
        )
        if (state.daltonizationMode != DaltonizationMode.NONE) {
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Text(
                    text = "${state.daltonizationMode.glyph} ${stringResource(state.daltonizationMode.titleRes)}",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

internal data class FitImageBounds(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
)

internal fun computeFitImageBounds(
    containerW: Float,
    containerH: Float,
    imageW: Int,
    imageH: Int,
): FitImageBounds {
    if (minOf(containerW, containerH) <= 0f || minOf(imageW, imageH) <= 0) {
        return FitImageBounds(0f, 0f, containerW.coerceAtLeast(0f), containerH.coerceAtLeast(0f))
    }
    val scale = minOf(containerW / imageW.toFloat(), containerH / imageH.toFloat())
    val drawnW = imageW.toFloat() * scale
    val drawnH = imageH.toFloat() * scale
    return FitImageBounds(
        left = (containerW - drawnW) * 0.5f,
        top = (containerH - drawnH) * 0.5f,
        width = drawnW,
        height = drawnH,
    )
}

private fun mapFitAxisToOverlay(
    tapNorm: Float,
    offset: Float,
    drawnSpan: Float,
    containerSpan: Int,
): Float = if (containerSpan > 0 && drawnSpan > 0f) {
    ((offset + tapNorm * drawnSpan) / containerSpan.toFloat()).coerceIn(0f, 1f)
} else {
    tapNorm
}

private fun createSyntheticSpecimenBitmap(argb: Int): Bitmap {
    val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val paint = Paint().apply { color = argb }
    canvas.drawRect(0f, 0f, 64f, 64f, paint)
    return bmp
}
