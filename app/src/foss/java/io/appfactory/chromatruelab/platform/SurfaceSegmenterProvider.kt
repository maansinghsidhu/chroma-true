package io.appfactory.chromatruelab.platform

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import io.appfactory.chromatruelab.domain.color.ColorScience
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
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

/**
 * FOSS flavor surface segmenter backed by Apache-2.0 LiteRT (org.tensorflow.lite.Interpreter)
 * running DeepLabV3 locally, fused with CIELAB region-growing and specular/shadow rejection.
 */
class LiteRtSurfaceSegmenter(
    private val context: Context,
) : SurfaceSegmenter {
    override val engineName: String = "LiteRT DeepLabV3 + CIELAB"

    private val interpreterMutex = Mutex()
    private val lifecycleLock = Any()
    private var interpreter: Interpreter? = null
    private var initAttempted: Boolean = false

    override fun close() {
        synchronized(lifecycleLock) {
            runCatching { interpreter?.close() }
            interpreter = null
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
            val tflite = withContext(Dispatchers.IO) { ensureInterpreter() }
            val mask =
                if (tflite != null) {
                    interpreterMutex.withLock { runLiteRtMask(softwareBitmap, tflite) }
                } else {
                    null
                }
            SurfacePaletteEngine.extractFromBitmap(
                bitmap = softwareBitmap,
                config =
                SurfaceTapConfig(
                    tapNormX = tapNormX,
                    tapNormY = tapNormY,
                    calibration = calibration,
                    engineLabel = if (mask != null) engineName else "CIELAB Perceptual Surface",
                ),
                semanticInput = SemanticMaskInput(mask = mask, width = INPUT_SIZE, height = INPUT_SIZE),
            )
        } finally {
            if (softwareBitmap !== bitmap) softwareBitmap.recycle()
        }
    }

    private fun ensureInterpreter(): Interpreter? = synchronized(lifecycleLock) {
        if (initAttempted) return interpreter
        initAttempted = true
        interpreter =
            try {
                val afd = context.assets.openFd(MODEL_ASSET)
                val mapped =
                    FileInputStream(afd.fileDescriptor).use { fis ->
                        fis.channel.map(FileChannel.MapMode.READ_ONLY, afd.startOffset, afd.length)
                    }
                afd.close()
                val created = Interpreter(mapped, Interpreter.Options().apply { setNumThreads(2) })
                if (hasValidTensorContract(created)) {
                    created
                } else {
                    runCatching { created.close() }
                    null
                }
            } catch (_: IOException) {
                null
            } catch (_: IllegalStateException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            } catch (_: UnsatisfiedLinkError) {
                null
            }
        return interpreter
    }

    private fun hasValidTensorContract(tflite: Interpreter): Boolean {
        if (tflite.inputTensorCount < 1 || tflite.outputTensorCount < 1) return false
        val inTensor = tflite.getInputTensor(0)
        val outTensor = tflite.getOutputTensor(0)
        val inShape = inTensor.shape()
        val outShape = outTensor.shape()
        val validIn =
            inShape.size == 4 &&
                inShape[1] == INPUT_SIZE &&
                inShape[2] == INPUT_SIZE &&
                inShape[3] == 3 &&
                inTensor.numBytes() == INPUT_SIZE * INPUT_SIZE * 3 * 4
        val validOut =
            outShape.size == 4 &&
                outShape[1] == INPUT_SIZE &&
                outShape[2] == INPUT_SIZE &&
                outShape[3] == NUM_CLASSES &&
                outTensor.numBytes() == INPUT_SIZE * INPUT_SIZE * NUM_CLASSES * 4
        return validIn && validOut
    }

    private fun runLiteRtMask(
        bitmap: Bitmap,
        tflite: Interpreter,
    ): IntArray? = synchronized(lifecycleLock) {
        if (interpreter !== tflite) return null
        return try {
            val resized = Bitmap.createScaledBitmap(bitmap, INPUT_SIZE, INPUT_SIZE, true)
            val pixels = IntArray(INPUT_SIZE * INPUT_SIZE)
            resized.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)
            if (resized !== bitmap) resized.recycle()

            val input = ByteBuffer.allocateDirect(INPUT_SIZE * INPUT_SIZE * 3 * 4).order(ByteOrder.nativeOrder())
            for (px in pixels) {
                input.putFloat((ColorScience.red(px) - 127.5f) / 127.5f)
                input.putFloat((ColorScience.green(px) - 127.5f) / 127.5f)
                input.putFloat((ColorScience.blue(px) - 127.5f) / 127.5f)
            }
            input.rewind()

            val output =
                ByteBuffer.allocateDirect(INPUT_SIZE * INPUT_SIZE * NUM_CLASSES * 4).order(ByteOrder.nativeOrder())
            tflite.run(input, output)
            output.rewind()
            val floats = output.asFloatBuffer()
            IntArray(INPUT_SIZE * INPUT_SIZE) { i ->
                var bestClass = 0
                var bestScore = Float.NEGATIVE_INFINITY
                val base = i * NUM_CLASSES
                for (c in 0 until NUM_CLASSES) {
                    val score = floats.get(base + c)
                    if (score > bestScore) {
                        bestScore = score
                        bestClass = c
                    }
                }
                bestClass
            }
        } catch (
            // Native TFLite interpreter/buffer reads throw unchecked RuntimeException subclasses on malformed shapes
            @Suppress("TooGenericExceptionCaught")
            _: RuntimeException,
        ) {
            null
        }
    }

    companion object {
        private const val MODEL_ASSET = "deeplab_v3.tflite"
        private const val INPUT_SIZE = 257
        private const val NUM_CLASSES = 21
    }
}

object SurfaceSegmenterProvider {
    fun create(context: Context): SurfaceSegmenter = LiteRtSurfaceSegmenter(context.applicationContext)
}
