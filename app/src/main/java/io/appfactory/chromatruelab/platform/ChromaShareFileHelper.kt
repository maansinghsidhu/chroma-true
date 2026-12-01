package io.appfactory.chromatruelab.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException

/**
 * Offline FileProvider exporter and EXIF-aware bitmap loader for shared/picked photos.
 */
object ChromaShareFileHelper {
    private const val MAX_DECODE_DIM = 1024
    private const val MAX_IMPORT_BYTES = 5 * 1024 * 1024

    fun resolveSafeExportFile(
        context: Context,
        fileName: String,
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val cleaned = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val safeName =
            if (cleaned.isBlank() || cleaned.startsWith(".")) {
                "chromatruelab_export.dat"
            } else {
                cleaned
            }
        val target = File(exportDir, safeName)
        require(target.canonicalPath.startsWith(exportDir.canonicalPath + File.separator)) {
            "Resolved export path escapes exports directory"
        }
        return target
    }

    fun shareBytesExport(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        chooserTitle: String,
    ): Boolean = runCatching {
        val file = resolveSafeExportFile(context, fileName)
        file.writeBytes(bytes)
        shareExistingFile(context, file, mimeType, chooserTitle)
    }.getOrDefault(false)

    fun shareExistingFile(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String,
    ): Boolean = try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        val chooser =
            Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        context.startActivity(chooser)
        true
    } catch (_: IllegalArgumentException) {
        false
    } catch (_: SecurityException) {
        false
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: IOException) {
        false
    }

    fun decodeOrientedBitmap(
        context: Context,
        uri: Uri,
    ): Bitmap? {
        var result: Bitmap? = null
        var raw: Bitmap? = null
        try {
            val bounds = ChromaMediaDecodeOps.readImageBounds(context, uri)
            if (bounds != null) {
                val sampleSize = ChromaMediaDecodeOps.computeSampleSize(bounds.first, bounds.second, MAX_DECODE_DIM)
                raw = ChromaMediaDecodeOps.decodeDownsampled(context, uri, sampleSize)
                if (raw != null && raw.width > 0 && raw.height > 0) {
                    result = ChromaMediaDecodeOps.rotateBitmapIfNeeded(
                        raw,
                        ChromaMediaDecodeOps.readExifRotation(context, uri),
                    )
                }
            }
        } catch (_: IOException) {
            result = null
        } catch (_: SecurityException) {
            result = null
        } catch (_: IllegalArgumentException) {
            result = null
        } catch (_: OutOfMemoryError) {
            result = null
        } catch (_: RuntimeException) {
            result = null
        } finally {
            if (result == null && raw != null && !raw.isRecycled) {
                raw.recycle()
            }
        }
        return result
    }

    fun readBoundedUtf8Text(
        context: Context,
        uri: Uri,
        maxBytes: Int = MAX_IMPORT_BYTES,
    ): Result<String> = try {
        val afd = runCatching { context.contentResolver.openAssetFileDescriptor(uri, "r") }.getOrNull()
        val declaredTooBig = afd?.use { it.length > maxBytes } == true
        val stream = if (!declaredTooBig) context.contentResolver.openInputStream(uri) else null
        when {
            declaredTooBig -> Result.failure(IllegalArgumentException("Backup file exceeds 5 MB limit"))
            stream == null -> Result.failure(IOException("Unable to open selected file"))
            else -> stream.use { input -> ChromaMediaDecodeOps.readBoundedStream(input, maxBytes) }
        }
    } catch (e: IOException) {
        Result.failure(e)
    } catch (e: SecurityException) {
        Result.failure(e)
    } catch (e: IllegalArgumentException) {
        Result.failure(e)
    } catch (e: OutOfMemoryError) {
        Result.failure(IllegalStateException("Backup file is too large for device memory", e))
    }
}

private object ChromaMediaDecodeOps {
    fun readBoundedStream(
        input: java.io.InputStream,
        maxBytes: Int,
    ): Result<String> {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        var overflow = false
        while (!overflow) {
            val n = input.read(buf)
            if (n <= 0) break
            total += n
            overflow = total > maxBytes
            if (!overflow) out.write(buf, 0, n)
        }
        return if (overflow) {
            Result.failure(IllegalArgumentException("Backup file exceeds 5 MB limit"))
        } else {
            Result.success(out.toString(Charsets.UTF_8.name()))
        }
    }

    fun readImageBounds(
        context: Context,
        uri: Uri,
    ): Pair<Int, Int>? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        return if (opts.outWidth > 0 && opts.outHeight > 0) opts.outWidth to opts.outHeight else null
    }

    fun computeSampleSize(
        width: Int,
        height: Int,
        maxDim: Int,
    ): Int {
        var sampleSize = 1
        while (width / sampleSize > maxDim || height / sampleSize > maxDim) {
            sampleSize *= 2
        }
        return sampleSize
    }

    fun decodeDownsampled(
        context: Context,
        uri: Uri,
        sampleSize: Int,
    ): Bitmap? {
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
    }

    fun rotateBitmapIfNeeded(
        bitmap: Bitmap,
        rotation: Float,
    ): Bitmap {
        if (rotation == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(rotation) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    fun readExifRotation(
        context: Context,
        uri: Uri,
    ): Float = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val exif = ExifInterface(stream)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
    } catch (_: IOException) {
        0f
    } catch (_: SecurityException) {
        0f
    } catch (_: IllegalArgumentException) {
        0f
    } catch (@Suppress("TooGenericExceptionCaught") _: RuntimeException) {
        0f
    }
}
