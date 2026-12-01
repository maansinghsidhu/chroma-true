package io.appfactory.chromatruelab.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.util.Size
import android.view.View
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.appfactory.chromatruelab.domain.color.DaltonizationShaders
import io.appfactory.chromatruelab.domain.model.ApertureSize
import io.appfactory.chromatruelab.domain.model.DaltonizationMode
import io.appfactory.chromatruelab.domain.model.ReticleMode
import io.appfactory.chromatruelab.domain.model.VisionFilterIntent
import io.appfactory.chromatruelab.domain.vision.CameraPixelMath
import java.nio.BufferUnderflowException
import java.util.concurrent.CancellationException
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

private data class CameraSampleConfig(
    val aperture: ApertureSize,
    val reticleMode: ReticleMode,
    val normX: Float,
    val normY: Float,
    val viewWidthState: AtomicInteger,
    val viewHeightState: AtomicInteger,
    val isFrozen: Boolean,
    val onResult: (Int, List<Int>?) -> Unit,
)

@Composable
fun CalibratedCameraPreview(
    aperture: ApertureSize,
    reticleMode: ReticleMode,
    tapNormX: Float,
    tapNormY: Float,
    daltonizationMode: DaltonizationMode,
    filterIntent: VisionFilterIntent,
    torchEnabled: Boolean,
    isFrozen: Boolean,
    onSampleLiveArgb: (rawArgb: Int, resistorBands: List<Int>?) -> Unit,
    onPreviewViewReady: (PreviewView) -> Unit,
    onCameraUnavailable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val viewWidthState = remember { AtomicInteger(0) }
    val viewHeightState = remember { AtomicInteger(0) }
    val currentConfig by rememberUpdatedState(
        CameraSampleConfig(
            aperture = aperture,
            reticleMode = reticleMode,
            normX = tapNormX,
            normY = tapNormY,
            viewWidthState = viewWidthState,
            viewHeightState = viewHeightState,
            isFrozen = isFrozen,
            onResult = onSampleLiveArgb,
        ),
    )
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val disposedFlag = remember { AtomicBoolean(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var providerRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            disposedFlag.set(true)
            runCatching { providerRef?.unbindAll() }
            analysisExecutor.shutdownNow()
        }
    }
    LaunchedEffect(boundCamera, torchEnabled) {
        boundCamera?.let { cam -> setTorchSafely(cam, context, torchEnabled) }
    }
    LaunchedEffect(previewViewRef, daltonizationMode, filterIntent) {
        previewViewRef?.let { applyDaltonizationToView(it, daltonizationMode, filterIntent) }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            PreviewView(ctx).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
                addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                    viewWidthState.set(v.width)
                    viewHeightState.set(v.height)
                }
                previewViewRef = this
                onPreviewViewReady(this)
                applyDaltonizationToView(this, daltonizationMode, filterIntent)
                bindCameraProvider(
                    ctx = ctx,
                    previewView = this,
                    lifecycleOwner = lifecycleOwner,
                    executor = analysisExecutor,
                    disposedFlag = disposedFlag,
                    configProvider = { currentConfig },
                    onCameraBound = { provider, cam ->
                        providerRef = provider
                        boundCamera = cam
                        setTorchSafely(cam, ctx, torchEnabled)
                    },
                    onUnavailable = onCameraUnavailable,
                )
            }
        },
        update = { view -> applyDaltonizationToView(view, daltonizationMode, filterIntent) },
    )
}

@Suppress("LongParameterList")
private fun bindCameraProvider(
    ctx: Context,
    previewView: PreviewView,
    lifecycleOwner: LifecycleOwner,
    executor: ExecutorService,
    disposedFlag: AtomicBoolean,
    configProvider: () -> CameraSampleConfig,
    onCameraBound: (ProcessCameraProvider, Camera) -> Unit,
    onUnavailable: () -> Unit,
) {
    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
    cameraProviderFuture.addListener(
        {
            if (disposedFlag.get() ||
                executor.isShutdown ||
                lifecycleOwner.lifecycle.currentState == Lifecycle.State.DESTROYED
            ) {
                return@addListener
            }
            try {
                val provider = cameraProviderFuture.get()
                if (!provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                    onUnavailable()
                    return@addListener
                }
                val preview = Preview.Builder().build().apply { surfaceProvider = previewView.surfaceProvider }
                val analysisResolutionSelector =
                    ResolutionSelector
                        .Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(640, 480),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                            ),
                        ).build()
                val analysis =
                    ImageAnalysis.Builder()
                        .setResolutionSelector(analysisResolutionSelector)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                analysis.setAnalyzer(executor) { image ->
                    try {
                        val cfg = configProvider()
                        if (!disposedFlag.get() && !cfg.isFrozen) {
                            safeAnalyzeYuvFrame(image, cfg)
                        }
                    } finally {
                        image.close()
                    }
                }
                provider.unbindAll()
                val cam =
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis,
                    )
                onCameraBound(provider, cam)
            } catch (_: ExecutionException) {
                onUnavailable()
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                onUnavailable()
            } catch (_: SecurityException) {
                onUnavailable()
            } catch (_: RejectedExecutionException) {
                onUnavailable()
            } catch (_: IllegalStateException) {
                onUnavailable()
            } catch (_: IllegalArgumentException) {
                onUnavailable()
            }
        },
        ContextCompat.getMainExecutor(ctx),
    )
}

private fun analyzeYuvFrame(
    image: ImageProxy,
    config: CameraSampleConfig,
) {
    val planes = image.planes
    if (planes.size < 3) return
    val yBytes = ByteArray(planes[0].buffer.remaining()).also { planes[0].buffer.get(it) }
    val uBytes = ByteArray(planes[1].buffer.remaining()).also { planes[1].buffer.get(it) }
    val vBytes = ByteArray(planes[2].buffer.remaining()).also { planes[2].buffer.get(it) }

    val liveViewW = config.viewWidthState.get()
    val liveViewH = config.viewHeightState.get()
    val (cropX, cropY) =
        CameraPixelMath.compensateFillCenterCrop(
            normPoint = config.normX to config.normY,
            viewSize = liveViewW to liveViewH,
            imageSize = image.width to image.height,
            rotationDegrees = image.imageInfo.rotationDegrees,
        )
    val (mappedX, mappedY) =
        CameraPixelMath.mapDisplayNormToSensor(
            nx = cropX,
            ny = cropY,
            rotationDegrees = image.imageInfo.rotationDegrees,
        )
    val sampled =
        CameraPixelMath.sampleYuvAperture(
            yBytes = yBytes,
            uBytes = uBytes,
            vBytes = vBytes,
            width = image.width,
            height = image.height,
            yRowStride = planes[0].rowStride,
            uvRowStride = planes[1].rowStride,
            uvPixelStride = planes[1].pixelStride,
            normX = mappedX,
            normY = mappedY,
            aperture = config.aperture,
        )
    val resistorBands =
        if (config.reticleMode == ReticleMode.RESISTOR) {
            CameraPixelMath.sampleResistorStripYuv(
                yBytes = yBytes,
                uBytes = uBytes,
                vBytes = vBytes,
                width = image.width,
                height = image.height,
                yRowStride = planes[0].rowStride,
                uvRowStride = planes[1].rowStride,
                uvPixelStride = planes[1].pixelStride,
                rotationDegrees = image.imageInfo.rotationDegrees,
                viewWidth = liveViewW,
                viewHeight = liveViewH,
            )
        } else {
            null
        }
    config.onResult(sampled, resistorBands)
}

private fun applyDaltonizationToView(
    view: View,
    mode: DaltonizationMode,
    intent: VisionFilterIntent,
) {
    if (mode == DaltonizationMode.NONE) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            view.setRenderEffect(null)
        }
        view.setLayerType(View.LAYER_TYPE_NONE, null)
        return
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        try {
            val shader = RuntimeShader(DaltonizationShaders.AGSL_DALTONIZE_SHADER)
            val modeCode =
                when (mode) {
                    DaltonizationMode.NONE -> 0f
                    DaltonizationMode.PROTANOPIA -> 1f
                    DaltonizationMode.DEUTERANOPIA -> 2f
                    DaltonizationMode.TRITANOPIA -> 3f
                }
            val intentCode = if (intent == VisionFilterIntent.SIMULATE) 1f else 0f
            shader.setFloatUniform("uMode", modeCode)
            shader.setFloatUniform("uIntent", intentCode)
            view.setLayerType(View.LAYER_TYPE_NONE, null)
            view.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "inputShader"))
            return
        } catch (_: IllegalArgumentException) {
            view.setRenderEffect(null)
        } catch (_: UnsupportedOperationException) {
            view.setRenderEffect(null)
        } catch (@Suppress("TooGenericExceptionCaught") _: RuntimeException) {
            view.setRenderEffect(null)
        }
    }
    val matrix = ColorMatrix(DaltonizationShaders.colorMatrix20(mode, intent))
    val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(matrix) }
    view.setLayerType(View.LAYER_TYPE_HARDWARE, paint)
}

fun capturePreviewBitmapSafely(previewView: PreviewView?): Bitmap? = try {
    previewView?.bitmap
} catch (_: IllegalStateException) {
    null
} catch (_: IllegalArgumentException) {
    null
} catch (
    // Guard OEM SurfaceTexture / PixelCopy runtime errors cleanly on headless or transitioning previews
    @Suppress("TooGenericExceptionCaught")
    _: RuntimeException,
) {
    null
}

private fun safeAnalyzeYuvFrame(
    image: ImageProxy,
    config: CameraSampleConfig,
) {
    try {
        analyzeYuvFrame(image, config)
    } catch (_: IllegalStateException) {
        // Closed ImageProxy during teardown
    } catch (_: IndexOutOfBoundsException) {
        // Malformed vendor YUV plane layout
    } catch (_: BufferUnderflowException) {
        // Truncated plane buffer on frame drop
    } catch (
        @Suppress("TooGenericExceptionCaught")
        _: RuntimeException,
    ) {
        // Guard unexpected camera plane read errors without crashing analysisExecutor
    } catch (_: OutOfMemoryError) {
        // Drop single frame on memory pressure
    }
}

private fun setTorchSafely(
    camera: Camera,
    ctx: Context,
    enabled: Boolean,
) {
    if (!camera.cameraInfo.hasFlashUnit()) return
    try {
        val future = camera.cameraControl.enableTorch(enabled)
        future.addListener(
            {
                try {
                    future.get()
                } catch (_: CancellationException) {
                    // Superseded torch request
                } catch (_: ExecutionException) {
                    // Flash unavailable or camera unbound
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                }
            },
            ContextCompat.getMainExecutor(ctx),
        )
    } catch (_: IllegalStateException) {
        // Camera unbound cleanly
    }
}
