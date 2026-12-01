package io.appfactory.chromatruelab.platform

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import com.google.mediapipe.framework.MediaPipeException
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.ByteBufferExtractor
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.imagesegmenter.ImageSegmenter
import com.google.mediapipe.tasks.vision.imagesegmenter.ImageSegmenterResult
import io.appfactory.chromatruelab.domain.model.SurfaceExtractionResult
import io.appfactory.chromatruelab.domain.model.WhiteBalanceCalibration
import io.appfactory.chromatruelab.domain.vision.SemanticMaskInput
import io.appfactory.chromatruelab.domain.vision.SurfacePaletteEngine
import io.appfactory.chromatruelab.domain.vision.SurfaceSegmenter
import io.appfactory.chromatruelab.domain.vision.SurfaceTapConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Play flavor surface segmenter backed by Google MediaPipe Tasks ImageSegmenter (DeepLabV3)
 * fused with CIELAB perceptual region-growing and specular/shadow outlier rejection.
 */
class MediaPipeSurfaceSegmenter(
    private val context: Context,
) : SurfaceSegmenter {
    override val engineName: String = "MediaPipe ImageSegmenter + CIELAB"

    private val segmenterMutex = Mutex()
    private val lifecycleLock = Any()
    private var segmenter: ImageSegmenter? = null
    private var initAttempted: Boolean = false

    override fun close() {
        synchronized(lifecycleLock) {
            runCatching { segmenter?.close() }
            segmenter = null
            initAttempted = false
        }
    }

    override suspend fun extractSurfacePalette(
        bitmap: Bitmap,
        tapNormX: Float,
        tapNormY: Float,
        calibration: WhiteBalanceCalibration,
    ): SurfaceExtractionResult = withContext(Dispatchers.Default) {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return@withContext SurfacePaletteEngine.extractFromPixels(
                pixels = intArrayOf(),
                width = 0,
                height = 0,
                tapNormX = tapNormX,
                tapNormY = tapNormY,
                calibration = calibration,
                engineLabel = "CIELAB Perceptual Surface",
            )
        }
        val softwareBitmap =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
                bitmap.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                bitmap
            }
        try {
            val seg = withContext(Dispatchers.IO) { ensureSegmenter() }
            val maskInput =
                if (seg != null) {
                    segmenterMutex.withLock { runMediaPipeMask(softwareBitmap, seg) }
                } else {
                    null
                } ?: SemanticMaskInput()
            SurfacePaletteEngine.extractFromBitmap(
                bitmap = softwareBitmap,
                config =
                SurfaceTapConfig(
                    tapNormX = tapNormX,
                    tapNormY = tapNormY,
                    calibration = calibration,
                    engineLabel = if (maskInput.mask != null) engineName else "CIELAB Perceptual Surface",
                ),
                semanticInput = maskInput,
            )
        } finally {
            if (softwareBitmap !== bitmap) softwareBitmap.recycle()
        }
    }

    private fun ensureSegmenter(): ImageSegmenter? = synchronized(lifecycleLock) {
        if (initAttempted) return segmenter
        initAttempted = true
        segmenter =
            try {
                val baseOptions = BaseOptions.builder().setModelAssetPath(MODEL_ASSET).build()
                val options =
                    ImageSegmenter.ImageSegmenterOptions
                        .builder()
                        .setBaseOptions(baseOptions)
                        .setRunningMode(RunningMode.IMAGE)
                        .setOutputCategoryMask(true)
                        .setOutputConfidenceMasks(false)
                        .build()
                ImageSegmenter.createFromOptions(context, options)
            } catch (_: MediaPipeException) {
                null
            } catch (_: IOException) {
                null
            } catch (_: IllegalStateException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            } catch (_: UnsatisfiedLinkError) {
                null
            }
        return segmenter
    }

    private fun runMediaPipeMask(
        bitmap: Bitmap,
        seg: ImageSegmenter,
    ): SemanticMaskInput? = synchronized(lifecycleLock) {
        if (segmenter !== seg) return null
        val argbBitmap =
            if (bitmap.config == Bitmap.Config.ARGB_8888) {
                bitmap
            } else {
                bitmap.copy(Bitmap.Config.ARGB_8888, false)
            }
        var mpImage: MPImage? = null
        var result: ImageSegmenterResult? = null
        var maskImage: MPImage? = null
        return try {
            mpImage = BitmapImageBuilder(argbBitmap).build()
            result = seg.segment(mpImage)
            maskImage = result.categoryMask().orElse(null)
            if (maskImage == null) {
                null
            } else {
                val buffer = ByteBufferExtractor.extract(maskImage)
                buffer.rewind()
                val maskPixels = IntArray(buffer.remaining())
                for (i in maskPixels.indices) {
                    maskPixels[i] = buffer.get().toInt() and 0xFF
                }
                SemanticMaskInput(maskPixels, maskImage.width, maskImage.height)
            }
        } catch (_: MediaPipeException) {
            null
        } catch (
            // Native MediaPipe/ByteBuffer operations can throw unchecked RuntimeException subclasses
            @Suppress("TooGenericExceptionCaught")
            _: RuntimeException,
        ) {
            null
        } finally {
            runCatching { maskImage?.close() }
            runCatching { result?.confidenceMasks()?.orElse(emptyList())?.forEach { it.close() } }
            runCatching { mpImage?.close() }
            if (argbBitmap !== bitmap && !argbBitmap.isRecycled) {
                argbBitmap.recycle()
            }
        }
    }

    companion object {
        private const val MODEL_ASSET = "deeplab_v3.tflite"
    }
}

object SurfaceSegmenterProvider {
    fun create(context: Context): SurfaceSegmenter = MediaPipeSurfaceSegmenter(context.applicationContext)
}
