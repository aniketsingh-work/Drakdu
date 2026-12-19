package io.github.aniketsinghwork.drakdu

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
import java.awt.Color
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import javax.imageio.stream.MemoryCacheImageOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Desktop Photo Compress & Resize engine backed by JDK ImageIO.
 * Re-encoding through a fresh BufferedImage RGB/ARGB buffer strips ALL EXIF/GPS/IPTC metadata.
 */
class DesktopPhotoEngine : PhotoEngine {

    override suspend fun compressPhoto(
        image: PickedFile,
        options: PhotoCompressOptions,
        jobId: String,
        workDir: String,
        outputDir: String,
        tier: DeviceTier,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = withContext(Dispatchers.IO) {
        val src = File(image.uriOrPath)
        if (!src.isFile) throw DrakduException.IoFailure("Image not found: ${image.displayName}")
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PhotoFileNames.outputName(image.displayName, options.format)
        val outFile = File(outDir, suggestedName)
        onProgress(JobProgress(0.1f, JobStage.PREPARING))

        val decoded = decodeBounded(src, tier.maxSharpImageDimensionPx * 2)
        val (targetW, targetH) = computeTargetBounds(decoded.width, decoded.height, options, tier)
        var current = scaleToRgb(decoded, targetW, targetH, options.format == PhotoOutputFormat.JPEG)
        onProgress(JobProgress(0.35f, JobStage.PROCESSING))

        val targetBytes = options.targetSizeKb?.coerceAtLeast(10)?.toLong()?.times(1024L)
        val finalBytes = if (targetBytes == null) {
            encodeBytes(current, options.format, options.qualityPercent / 100f)
        } else {
            fitTargetBytes(current, options.format, targetBytes, onProgress)
        }

        currentCoroutineContext().ensureActive()
        onProgress(JobProgress(0.92f, JobStage.WRITING))
        outFile.writeBytes(finalBytes)
        onProgress(JobProgress(1f, JobStage.CLEANING_UP))

        PdfOperationResult(
            jobId = jobId,
            toolId = "photo_compress",
            outputs = listOf(PdfOutputFile(outFile.absolutePath, suggestedName, outFile.length(), 1)),
            inputTotalBytes = src.length(),
            outputTotalBytes = outFile.length(),
        )
    }

    private fun decodeBounded(src: File, maxInitialEdgePx: Int): BufferedImage {
        ImageIO.createImageInputStream(src).use { stream ->
            if (stream == null) throw DrakduException.CorruptOrUnsupportedPdf("Unreadable image")
            val readers = ImageIO.getImageReaders(stream)
            if (!readers.hasNext()) throw DrakduException.CorruptOrUnsupportedPdf("Unsupported image format")
            val reader = readers.next()
            try {
                reader.input = stream
                val w = reader.getWidth(0)
                val h = reader.getHeight(0)
                if (w <= 0 || h <= 0) throw DrakduException.CorruptOrUnsupportedPdf("Invalid image dimensions")
                if (w.toLong() * h.toLong() > MAX_INPUT_PIXELS) {
                    throw DrakduException.CorruptOrUnsupportedPdf("Image dimensions exceed safe memory cap")
                }
                val param = reader.defaultReadParam
                val maxEdge = max(w, h)
                if (maxEdge > maxInitialEdgePx) {
                    val sub = ((maxEdge + maxInitialEdgePx - 1) / maxInitialEdgePx).coerceAtLeast(1)
                    param.setSourceSubsampling(sub, sub, 0, 0)
                }
                return reader.read(0, param)
            } finally {
                reader.dispose()
            }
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
                val cw = options.customWidthPx?.coerceIn(64, cap) ?: cap
                val ch = options.customHeightPx?.coerceIn(64, cap) ?: cap
                cw to ch
            }
        }
        if (options.resizePreset == PhotoResizePreset.ID_SQUARE_300 || options.resizePreset == PhotoResizePreset.PASSPORT_35X45) {
            return maxW to maxH
        }
        val scale = minOf(1.0, maxW.toDouble() / srcW, maxH.toDouble() / srcH)
        return (srcW * scale).roundToInt().coerceAtLeast(1) to (srcH * scale).roundToInt().coerceAtLeast(1)
    }

    private fun scaleToRgb(src: BufferedImage, targetW: Int, targetH: Int, opaqueRgb: Boolean): BufferedImage {
        val type = if (opaqueRgb) BufferedImage.TYPE_INT_RGB else BufferedImage.TYPE_INT_ARGB
        val out = BufferedImage(targetW, targetH, type)
        val g = out.createGraphics()
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            if (opaqueRgb) {
                g.color = Color.WHITE
                g.fillRect(0, 0, targetW, targetH)
            }
            // Center-crop cover when aspect ratio differs sharply (e.g., passport / square ID).
            val srcRatio = src.width.toDouble() / src.height
            val dstRatio = targetW.toDouble() / targetH
            val ratioDiff = kotlin.math.abs(srcRatio - dstRatio)
            if (ratioDiff > 0.08) {
                val scale = max(targetW.toDouble() / src.width, targetH.toDouble() / src.height)
                val drawW = (src.width * scale).roundToInt()
                val drawH = (src.height * scale).roundToInt()
                g.drawImage(src, (targetW - drawW) / 2, (targetH - drawH) / 2, drawW, drawH, null)
            } else {
                g.drawImage(src, 0, 0, targetW, targetH, null)
            }
        } finally {
            g.dispose()
        }
        return out
    }

    private suspend fun fitTargetBytes(
        initial: BufferedImage,
        format: PhotoOutputFormat,
        targetBytes: Long,
        onProgress: (JobProgress) -> Unit,
    ): ByteArray {
        var img = initial
        var bestUnder: ByteArray? = null
        var smallestAny: ByteArray? = null

        for (step in 0 until 6) {
            currentCoroutineContext().ensureActive()
            onProgress(JobProgress(0.4f + 0.08f * step, JobStage.PROCESSING))
            if (format == PhotoOutputFormat.PNG) {
                val bytes = encodeBytes(img, format, 1f)
                if (smallestAny == null || bytes.size < smallestAny.size) smallestAny = bytes
                if (bytes.size <= targetBytes) return bytes
            } else {
                var lo = 0.18f
                var hi = 0.92f
                val probeLow = encodeBytes(img, format, lo)
                if (smallestAny == null || probeLow.size < smallestAny.size) smallestAny = probeLow
                if (probeLow.size <= targetBytes) {
                    bestUnder = probeLow
                    repeat(7) {
                        val mid = (lo + hi) / 2f
                        val candidate = encodeBytes(img, format, mid)
                        if (candidate.size <= targetBytes) {
                            bestUnder = candidate
                            lo = mid
                        } else {
                            hi = mid
                        }
                    }
                    return bestUnder!!
                }
            }
            val nextW = (img.width * 0.78).roundToInt()
            val nextH = (img.height * 0.78).roundToInt()
            if (minOf(nextW, nextH) < 96) break
            img = scaleToRgb(img, nextW, nextH, format == PhotoOutputFormat.JPEG)
        }
        return bestUnder ?: smallestAny ?: encodeBytes(img, format, 0.5f)
    }

    private fun encodeBytes(img: BufferedImage, format: PhotoOutputFormat, quality: Float): ByteArray {
        val baos = ByteArrayOutputStream()
        if (format == PhotoOutputFormat.PNG) {
            ImageIO.write(img, "png", baos)
            return baos.toByteArray()
        }
        val writer = ImageIO.getImageWritersByFormatName("jpeg").next()
        try {
            val param = writer.defaultWriteParam.apply {
                if (canWriteCompressed()) {
                    compressionMode = ImageWriteParam.MODE_EXPLICIT
                    compressionQuality = quality.coerceIn(0.15f, 0.95f)
                }
            }
            MemoryCacheImageOutputStream(baos).use { out ->
                writer.output = out
                writer.write(null, IIOImage(img, null, null), param)
                out.flush()
            }
        } finally {
            writer.dispose()
        }
        return baos.toByteArray()
    }

    companion object {
        private const val MAX_INPUT_PIXELS = 80_000_000L
    }
}
