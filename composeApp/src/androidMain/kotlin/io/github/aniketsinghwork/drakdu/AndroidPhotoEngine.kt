package io.github.aniketsinghwork.drakdu

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import androidx.core.net.toUri
import io.github.aniketsinghwork.drakdu.core.DeviceTier
import io.github.aniketsinghwork.drakdu.core.DrakduException
import io.github.aniketsinghwork.drakdu.core.JobProgress
import io.github.aniketsinghwork.drakdu.core.JobStage
import io.github.aniketsinghwork.drakdu.core.PdfOperationResult
import io.github.aniketsinghwork.drakdu.core.PdfOutputFile
import io.github.aniketsinghwork.drakdu.core.PhotoCompressOptions
import io.github.aniketsinghwork.drakdu.core.PhotoEngine
import io.github.aniketsinghwork.drakdu.core.PhotoFileNames
import io.github.aniketsinghwork.drakdu.core.PhotoOutputFormat
import io.github.aniketsinghwork.drakdu.core.PhotoResizePreset
import io.github.aniketsinghwork.drakdu.core.PickedFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Android Photo Compress & Resize engine backed by OS Bitmap codecs.
 * Decoding to a fresh Bitmap and re-compressing naturally strips ALL EXIF/GPS/camera metadata.
 */
class AndroidPhotoEngine(
    private val context: Context,
) : PhotoEngine {

    override suspend fun compressPhoto(
        image: PickedFile,
        options: PhotoCompressOptions,
        jobId: String,
        workDir: String,
        outputDir: String,
        tier: DeviceTier,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = withContext(Dispatchers.IO) {
        val staged = File(workDir, "photo_in").apply { parentFile?.mkdirs() }
        val uri = image.uriOrPath.toUri()
        val copied = runCatching {
            if (image.uriOrPath.startsWith("content://")) {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    staged.outputStream().use { out -> input.copyTo(out) }
                } ?: error("Cannot read image")
            } else {
                File(image.uriOrPath).copyTo(staged, overwrite = true)
            }
        }
        if (copied.isFailure) {
            throw DrakduException.IoFailure(copied.exceptionOrNull()?.message ?: "Cannot read image")
        }

        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PhotoFileNames.outputName(image.displayName, options.format)
        val outFile = File(outDir, suggestedName)
        onProgress(JobProgress(0.15f, JobStage.PREPARING))

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(staged.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw DrakduException.CorruptOrUnsupportedPdf("Unsupported image format")
        }

        val maxEdge = max(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (maxEdge / (sample * 2) >= tier.maxSharpImageDimensionPx * 2) {
            sample *= 2
        }
        val decoded = BitmapFactory.decodeFile(
            staged.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample },
        ) ?: throw DrakduException.CorruptOrUnsupportedPdf("Unable to decode image")

        var scaled: Bitmap? = null
        try {
            val (targetW, targetH) = computeTargetBounds(decoded.width, decoded.height, options, tier)
            scaled = scaleBitmap(decoded, targetW, targetH, options.format == PhotoOutputFormat.JPEG)
            onProgress(JobProgress(0.4f, JobStage.PROCESSING))

            val targetBytes = options.targetSizeKb?.coerceAtLeast(10)?.toLong()?.times(1024L)
            val bytes = if (targetBytes == null) {
                encodeBytes(scaled, options.format, options.qualityPercent.coerceIn(15, 95))
            } else {
                fitTargetBytes(scaled, options.format, targetBytes, onProgress)
            }

            currentCoroutineContext().ensureActive()
            onProgress(JobProgress(0.92f, JobStage.WRITING))
            outFile.writeBytes(bytes)
            onProgress(JobProgress(1f, JobStage.CLEANING_UP))

            PdfOperationResult(
                jobId = jobId,
                toolId = "photo_compress",
                outputs = listOf(PdfOutputFile(outFile.absolutePath, suggestedName, outFile.length(), 1)),
                inputTotalBytes = staged.length(),
                outputTotalBytes = outFile.length(),
            )
        } finally {
            if (scaled != null && scaled !== decoded && !scaled.isRecycled) scaled.recycle()
            if (!decoded.isRecycled) decoded.recycle()
        }
    }

    private fun computeTargetBounds(
        srcW: Int,
        srcH: Int,
        options: PhotoCompressOptions,
        tier: DeviceTier,
    ): Pair<Int, Int> {
        val cap = tier.maxSharpImageDimensionPx
        val (maxW, maxH) = when (options.resizePreset) {
            PhotoResizePreset.ORIGINAL -> cap to cap
            PhotoResizePreset.MAX_1600 -> minOf(1600, cap) to minOf(1600, cap)
            PhotoResizePreset.PASSPORT_35X45 -> 413 to 531
            PhotoResizePreset.ID_SQUARE_300 -> 300 to 300
            PhotoResizePreset.CUSTOM -> {
                (options.customWidthPx?.coerceIn(64, cap) ?: cap) to
                    (options.customHeightPx?.coerceIn(64, cap) ?: cap)
            }
        }
        if (options.resizePreset == PhotoResizePreset.ID_SQUARE_300 || options.resizePreset == PhotoResizePreset.PASSPORT_35X45) {
            return maxW to maxH
        }
        val scale = minOf(1.0, maxW.toDouble() / srcW, maxH.toDouble() / srcH)
        return (srcW * scale).roundToInt().coerceAtLeast(1) to (srcH * scale).roundToInt().coerceAtLeast(1)
    }

    private fun scaleBitmap(src: Bitmap, targetW: Int, targetH: Int, opaqueRgb: Boolean): Bitmap {
        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        if (opaqueRgb) canvas.drawColor(Color.WHITE)
        val srcRatio = src.width.toDouble() / src.height
        val dstRatio = targetW.toDouble() / targetH
        val destRect = if (abs(srcRatio - dstRatio) > 0.08) {
            val scale = max(targetW.toDouble() / src.width, targetH.toDouble() / src.height)
            val drawW = (src.width * scale).toFloat()
            val drawH = (src.height * scale).toFloat()
            val dx = (targetW - drawW) / 2f
            val dy = (targetH - drawH) / 2f
            RectF(dx, dy, dx + drawW, dy + drawH)
        } else {
            RectF(0f, 0f, targetW.toFloat(), targetH.toFloat())
        }
        canvas.drawBitmap(src, null, destRect, null)
        return out
    }

    private suspend fun fitTargetBytes(
        initial: Bitmap,
        format: PhotoOutputFormat,
        targetBytes: Long,
        onProgress: (JobProgress) -> Unit,
    ): ByteArray {
        var current = initial
        var ownedCurrent = false
        var bestUnder: ByteArray? = null
        var smallestAny: ByteArray? = null
        try {
            for (step in 0 until 6) {
                currentCoroutineContext().ensureActive()
                onProgress(JobProgress(0.42f + 0.08f * step, JobStage.PROCESSING))
                if (format == PhotoOutputFormat.PNG) {
                    val bytes = encodeBytes(current, format, 100)
                    if (smallestAny == null || bytes.size < smallestAny.size) smallestAny = bytes
                    if (bytes.size <= targetBytes) return bytes
                } else {
                    var lo = 18
                    var hi = 92
                    val lowBytes = encodeBytes(current, format, lo)
                    if (smallestAny == null || lowBytes.size < smallestAny.size) smallestAny = lowBytes
                    if (lowBytes.size <= targetBytes) {
                        bestUnder = lowBytes
                        while (lo + 2 < hi) {
                            val mid = (lo + hi) / 2
                            val cand = encodeBytes(current, format, mid)
                            if (cand.size <= targetBytes) {
                                bestUnder = cand
                                lo = mid
                            } else {
                                hi = mid
                            }
                        }
                        return bestUnder!!
                    }
                }
                val nextW = (current.width * 0.78).roundToInt()
                val nextH = (current.height * 0.78).roundToInt()
                if (minOf(nextW, nextH) < 96) break
                val next = scaleBitmap(current, nextW, nextH, format == PhotoOutputFormat.JPEG)
                if (ownedCurrent && !current.isRecycled) current.recycle()
                current = next
                ownedCurrent = true
            }
            return bestUnder ?: smallestAny ?: encodeBytes(current, format, 50)
        } finally {
            if (ownedCurrent && !current.isRecycled) current.recycle()
        }
    }

    private fun encodeBytes(bmp: Bitmap, format: PhotoOutputFormat, quality: Int): ByteArray {
        val baos = ByteArrayOutputStream()
        val androidFmt = if (format == PhotoOutputFormat.PNG) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        bmp.compress(androidFmt, quality.coerceIn(15, 95), baos)
        return baos.toByteArray()
    }
}
