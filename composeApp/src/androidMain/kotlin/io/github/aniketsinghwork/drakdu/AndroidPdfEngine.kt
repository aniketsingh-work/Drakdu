package io.github.aniketsinghwork.drakdu

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.cos.COSObject
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.util.Matrix
import io.github.aniketsinghwork.drakdu.core.CompressMode
import io.github.aniketsinghwork.drakdu.core.CompressOptions
import io.github.aniketsinghwork.drakdu.core.DeviceTier
import io.github.aniketsinghwork.drakdu.core.DocxBlock
import io.github.aniketsinghwork.drakdu.core.DocxBlockKind
import io.github.aniketsinghwork.drakdu.core.DrakduException
import io.github.aniketsinghwork.drakdu.core.EmergencyCardContent
import io.github.aniketsinghwork.drakdu.core.ImagePdfFit
import io.github.aniketsinghwork.drakdu.core.JobProgress
import io.github.aniketsinghwork.drakdu.core.JobStage
import io.github.aniketsinghwork.drakdu.core.PageEdit
import io.github.aniketsinghwork.drakdu.core.PageNumberFormat
import io.github.aniketsinghwork.drakdu.core.PageNumberOptions
import io.github.aniketsinghwork.drakdu.core.PageNumberPosition
import io.github.aniketsinghwork.drakdu.core.PageRangeParser
import io.github.aniketsinghwork.drakdu.core.PasswordChars
import io.github.aniketsinghwork.drakdu.core.PdfEngine
import io.github.aniketsinghwork.drakdu.core.PdfFileNames
import io.github.aniketsinghwork.drakdu.core.PdfInspectInfo
import io.github.aniketsinghwork.drakdu.core.PdfOperationResult
import io.github.aniketsinghwork.drakdu.core.PdfOutputFile
import io.github.aniketsinghwork.drakdu.core.PickedFile
import io.github.aniketsinghwork.drakdu.core.RedactionRect
import io.github.aniketsinghwork.drakdu.core.ResultNoteCode
import io.github.aniketsinghwork.drakdu.core.SplitMode
import io.github.aniketsinghwork.drakdu.core.SplitOptions
import io.github.aniketsinghwork.drakdu.core.WatermarkOptions
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Android PDF engine backed by PdfBox-Android 2.0.27.0 (Apache-2.0) and
 * OS-native [PdfRenderer]. Streams URIs to the job's scratch directory and
 * uses temp-file-only PDFBox memory caches.
 */
class AndroidPdfEngine(
    private val context: Context,
) : PdfEngine {

    private fun memorySetting(workDir: String): MemoryUsageSetting {
        val dir = File(workDir).apply { mkdirs() }
        return MemoryUsageSetting.setupTempFileOnly().setTempDir(dir)
    }

    private fun stageInputFile(picked: PickedFile, workDir: String, tag: String): File {
        val dir = File(workDir).apply { mkdirs() }
        val dst = File(dir, "in_${tag}.pdf")
        val uri = Uri.parse(picked.uriOrPath)
        try {
            if (uri.scheme == "file" && uri.path != null) {
                File(uri.path!!).inputStream().use { input ->
                    FileOutputStream(dst).use { out -> input.copyTo(out, bufferSize = 32 * 1024) }
                }
            } else {
                val input = context.contentResolver.openInputStream(uri)
                    ?: throw DrakduException.IoFailure("Cannot open input stream")
                input.use { src ->
                    FileOutputStream(dst).use { out -> src.copyTo(out, bufferSize = 32 * 1024) }
                }
            }
        } catch (ex: DrakduException) {
            throw ex
        } catch (ex: Exception) {
            throw DrakduException.IoFailure("Failed to read PDF", ex)
        }
        return dst
    }

    private fun loadDocument(
        file: File,
        workDir: String,
        password: PasswordChars?,
    ): PDDocument {
        val mem = memorySetting(workDir)
        var tempPassword = ""
        return try {
            if (password != null && !password.isEmpty) {
                val chars = password.copyBuffer()
                try {
                    tempPassword = chars.concatToString()
                } finally {
                    chars.fill('\u0000')
                }
            }
            PDDocument.load(file, tempPassword, mem)
        } catch (_: InvalidPasswordException) {
            if (password == null || password.isEmpty) {
                throw DrakduException.PasswordRequired()
            } else {
                throw DrakduException.WrongPassword()
            }
        } catch (ex: IOException) {
            throw DrakduException.CorruptOrUnsupportedPdf(ex.message ?: "Unreadable PDF", ex)
        } finally {
            tempPassword = ""
        }
    }

    override suspend fun inspect(
        file: PickedFile,
        workDir: String,
        password: PasswordChars?,
    ): PdfInspectInfo = withContext(Dispatchers.IO) {
        val staged = stageInputFile(file, workDir, "inspect")
        try {
            loadDocument(staged, workDir, password).use { doc ->
                PdfInspectInfo(
                    pageCount = doc.numberOfPages,
                    isEncrypted = doc.isEncrypted,
                    sizeBytes = staged.length(),
                )
            }
        } catch (_: DrakduException.PasswordRequired) {
            PdfInspectInfo(pageCount = 0, isEncrypted = true, sizeBytes = staged.length())
        }
    }

    override suspend fun merge(
        files: List<PickedFile>,
        jobId: String,
        workDir: String,
        outputDir: String,
        tier: DeviceTier,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = withContext(Dispatchers.IO) {
        if (files.size < 2) throw DrakduException.IoFailure("Need at least two PDFs to merge")
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PdfFileNames.withSuffix(files.first().displayName, "_merged")
        val outFile = File(outDir, suggestedName)
        var totalPages = 0
        var inputTotal = 0L

        val merger = PDFMergerUtility()
        merger.destinationFileName = outFile.absolutePath

        files.forEachIndexed { idx, picked ->
            currentCoroutineContext().ensureActive()
            onProgress(
                JobProgress(
                    fraction = 0.05f + 0.55f * (idx.toFloat() / files.size),
                    stage = JobStage.READING,
                ),
            )
            val staged = stageInputFile(picked, workDir, "m_$idx")
            inputTotal += staged.length()
            loadDocument(staged, workDir, null).use { doc ->
                totalPages += doc.numberOfPages
            }
            merger.addSource(staged)
        }

        currentCoroutineContext().ensureActive()
        onProgress(JobProgress(0.75f, JobStage.WRITING))
        try {
            merger.mergeDocuments(memorySetting(workDir))
        } catch (ex: IOException) {
            throw DrakduException.IoFailure("Merge failed", ex)
        }

        onProgress(JobProgress(1f, JobStage.CLEANING_UP))
        PdfOperationResult(
            jobId = jobId,
            toolId = "merge",
            outputs = listOf(
                PdfOutputFile(
                    stagingPath = outFile.absolutePath,
                    suggestedName = suggestedName,
                    sizeBytes = outFile.length(),
                    pageCount = totalPages,
                ),
            ),
            inputTotalBytes = inputTotal,
            outputTotalBytes = outFile.length(),
        )
    }

    override suspend fun split(
        file: PickedFile,
        options: SplitOptions,
        jobId: String,
        workDir: String,
        outputDir: String,
        password: PasswordChars?,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = withContext(Dispatchers.IO) {
        val staged = stageInputFile(file, workDir, "split")
        val outDir = File(outputDir).apply { mkdirs() }
        val inputBytes = staged.length()
        val outputs = mutableListOf<PdfOutputFile>()
        onProgress(JobProgress(0.05f, JobStage.READING))

        loadDocument(staged, workDir, password).use { srcDoc ->
            val pageCount = srcDoc.numberOfPages
            val groups = when (options.mode) {
                SplitMode.EVERY_PAGE -> PageRangeParser.everyPageGroups(pageCount)
                SplitMode.SPLIT_BY_RANGES -> PageRangeParser.parseGroups(options.rangeSpec, pageCount).getOrThrow()
                SplitMode.EXTRACT_SINGLE_PDF -> {
                    val selected = PageRangeParser.parseMergedSelection(options.rangeSpec, pageCount).getOrThrow()
                    listOf(selected)
                }
            }

            groups.forEachIndexed { idx, pages ->
                currentCoroutineContext().ensureActive()
                onProgress(
                    JobProgress(
                        fraction = 0.1f + 0.85f * (idx.toFloat() / groups.size),
                        stage = JobStage.PROCESSING,
                        currentPage = idx + 1,
                        totalPages = groups.size,
                    ),
                )
                val suffix = if (groups.size == 1) "_pages" else "_part_${idx + 1}"
                val suggestedName = PdfFileNames.withSuffix(file.displayName, suffix)
                val outFile = File(outDir, suggestedName)
                PDDocument(memorySetting(workDir)).use { outDoc ->
                    for (oneBased in pages) {
                        outDoc.importPage(srcDoc.getPage(oneBased - 1))
                    }
                    stripMetadata(outDoc)
                    outDoc.save(outFile)
                }
                outputs.add(
                    PdfOutputFile(
                        stagingPath = outFile.absolutePath,
                        suggestedName = suggestedName,
                        sizeBytes = outFile.length(),
                        pageCount = pages.size,
                    ),
                )
            }
        }

        onProgress(JobProgress(1f, JobStage.CLEANING_UP))
        PdfOperationResult(
            jobId = jobId,
            toolId = "split",
            outputs = outputs,
            inputTotalBytes = inputBytes,
            outputTotalBytes = outputs.sumOf { it.sizeBytes },
        )
    }

    override suspend fun compress(
        file: PickedFile,
        options: CompressOptions,
        jobId: String,
        workDir: String,
        outputDir: String,
        tier: DeviceTier,
        password: PasswordChars?,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = withContext(Dispatchers.IO) {
        val staged = stageInputFile(file, workDir, "comp")
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PdfFileNames.withSuffix(file.displayName, "_compressed")
        val finalFile = File(outDir, suggestedName)
        val inputBytes = staged.length()

        return@withContext when (options.mode) {
            CompressMode.KEEP_TEXT_SHARP -> compressKeepTextSharp(
                src = staged,
                finalFile = finalFile,
                suggestedName = suggestedName,
                jobId = jobId,
                workDir = workDir,
                inputBytes = inputBytes,
                options = options,
                tier = tier,
                password = password,
                onProgress = onProgress,
            )
            CompressMode.SMALLER_SCANNED_COPY -> compressScannedCopy(
                src = staged,
                finalFile = finalFile,
                suggestedName = suggestedName,
                jobId = jobId,
                workDir = workDir,
                inputBytes = inputBytes,
                options = options,
                tier = tier,
                password = password,
                onProgress = onProgress,
            )
        }
    }

    private suspend fun compressKeepTextSharp(
        src: File,
        finalFile: File,
        suggestedName: String,
        jobId: String,
        workDir: String,
        inputBytes: Long,
        options: CompressOptions,
        tier: DeviceTier,
        password: PasswordChars?,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult {
        val maxDim = minOf(options.sharpPreset.maxDimensionPx, tier.maxSharpImageDimensionPx)
        val quality = options.sharpPreset.jpegQuality
        val pageCount: Int

        loadDocument(src, workDir, password).use { doc ->
            doc.isAllSecurityToBeRemoved = true
            pageCount = doc.numberOfPages
            val visitedForms = mutableSetOf<COSObject>()
            for (i in 0 until pageCount) {
                currentCoroutineContext().ensureActive()
                onProgress(
                    JobProgress(
                        fraction = 0.08f + 0.72f * ((i + 1).toFloat() / max(pageCount, 1)),
                        stage = JobStage.OPTIMIZING,
                        currentPage = i + 1,
                        totalPages = pageCount,
                    ),
                )
                val resources = doc.getPage(i).resources ?: continue
                recompressResources(doc, resources, maxDim, quality, visitedForms)
            }
            stripMetadata(doc)
            onProgress(JobProgress(0.88f, JobStage.WRITING))
            doc.save(finalFile)
        }

        val note = if (finalFile.length() >= inputBytes) {
            src.copyTo(finalFile, overwrite = true)
            ResultNoteCode.ALREADY_OPTIMIZED
        } else {
            null
        }

        onProgress(JobProgress(1f, JobStage.CLEANING_UP))
        return PdfOperationResult(
            jobId = jobId,
            toolId = "compress",
            outputs = listOf(
                PdfOutputFile(
                    stagingPath = finalFile.absolutePath,
                    suggestedName = suggestedName,
                    sizeBytes = finalFile.length(),
                    pageCount = pageCount,
                ),
            ),
            inputTotalBytes = inputBytes,
            outputTotalBytes = finalFile.length(),
            noteCode = note,
        )
    }

    private fun recompressResources(
        doc: PDDocument,
        resources: PDResources,
        maxDimensionPx: Int,
        jpegQuality: Float,
        visitedForms: MutableSet<COSObject>,
    ) {
        val names = resources.xObjectNames?.toList().orEmpty()
        for (name in names) {
            val cosRef = resources.cosObject.getDictionaryObject(COSName.XOBJECT)
                ?.let { (it as? COSDictionary)?.getItem(name) }
            val xObj = runCatching { resources.getXObject(name) }.getOrNull() ?: continue

            when (xObj) {
                is PDFormXObject -> {
                    val key = cosRef as? COSObject
                    if (key != null && !visitedForms.add(key)) continue
                    xObj.resources?.let { recompressResources(doc, it, maxDimensionPx, jpegQuality, visitedForms) }
                }
                is PDImageXObject -> {
                    val dict = xObj.cosObject
                    if (
                        xObj.isStencil ||
                        dict.containsKey(COSName.SMASK) ||
                        dict.containsKey(COSName.MASK)
                    ) {
                        continue
                    }
                    val colorSpaceName = xObj.colorSpace?.name.orEmpty()
                    if (colorSpaceName.contains("CMYK", ignoreCase = true) ||
                        colorSpaceName.contains("Separation", ignoreCase = true)
                    ) {
                        continue
                    }
                    val origLength = runCatching { xObj.stream.length.toLong() }.getOrDefault(0L)
                    if (origLength < 12_000L) continue

                    val bitmap = runCatching { xObj.image }.getOrNull() ?: continue
                    var scaled: Bitmap? = null
                    try {
                        scaled = downscaleBitmapIfNeeded(bitmap, maxDimensionPx)
                        val candidate = runCatching {
                            JPEGFactory.createFromImage(doc, scaled, jpegQuality)
                        }.getOrNull() ?: continue
                        val newLength = runCatching { candidate.stream.length.toLong() }.getOrDefault(Long.MAX_VALUE)
                        if (newLength + 512L < origLength) {
                            resources.put(name, candidate)
                        }
                    } finally {
                        if (scaled != null && scaled !== bitmap && !scaled.isRecycled) scaled.recycle()
                        if (!bitmap.isRecycled) bitmap.recycle()
                    }
                }
            }
        }
    }

    private suspend fun compressScannedCopy(
        src: File,
        finalFile: File,
        suggestedName: String,
        jobId: String,
        workDir: String,
        inputBytes: Long,
        options: CompressOptions,
        tier: DeviceTier,
        password: PasswordChars?,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult {
        // PdfRenderer cannot open encrypted PDFs directly; decrypt into a temp work file if needed.
        val renderSource = if (password != null && !password.isEmpty) {
            val decrypted = File(workDir, "decrypted_render_src.pdf")
            loadDocument(src, workDir, password).use { doc ->
                doc.isAllSecurityToBeRemoved = true
                doc.save(decrypted)
            }
            decrypted
        } else {
            src
        }

        val targetBytes = options.targetSizeKb?.takeIf { it > 0 }?.toLong()?.times(1024L)
        val maxDpi = tier.maxRenderDpi
        val pageCount: Int
        val hitTarget: Boolean?
        val noteCode: ResultNoteCode?

        if (targetBytes == null) {
            pageCount = renderWithPdfRenderer(
                renderSource = renderSource,
                destination = finalFile,
                workDir = workDir,
                dpi = maxDpi.coerceAtMost(150).toFloat(),
                quality = options.scannedQuality,
                onProgress = onProgress,
                fracStart = 0f,
                fracSpan = 1f,
            )
            hitTarget = null
            noteCode = null
        } else {
            val ladder = buildList {
                add(maxDpi.coerceAtMost(180).toFloat() to 0.78f)
                add(maxDpi.coerceAtMost(150).toFloat() to 0.68f)
                add(maxDpi.coerceAtMost(130).toFloat() to 0.58f)
                add(110f to 0.50f)
                add(96f to 0.42f)
                add(84f to 0.34f)
                add(72f to 0.28f)
                add(64f to 0.22f)
                add(56f to 0.18f)
            }.distinct().take(tier.maxTargetSearchSteps.coerceAtLeast(4))

            var low = 0
            var high = ladder.lastIndex
            var bestFittingFile: File? = null
            var smallestFile: File? = null
            var pages = 0
            var step = 0

            while (low <= high) {
                currentCoroutineContext().ensureActive()
                val mid = (low + high) / 2
                val (dpi, quality) = ladder[mid]
                val candidate = File(workDir, "scan_try_$mid.pdf")
                val baseFrac = step.toFloat() / ladder.size
                val span = 1f / ladder.size
                step++

                pages = renderWithPdfRenderer(
                    renderSource = renderSource,
                    destination = candidate,
                    workDir = workDir,
                    dpi = dpi,
                    quality = quality,
                    onProgress = { p ->
                        onProgress(
                            JobProgress(
                                fraction = (baseFrac + p.fraction * span).coerceIn(0f, 0.96f),
                                stage = JobStage.OPTIMIZING,
                                currentPage = p.currentPage,
                                totalPages = p.totalPages,
                            ),
                        )
                    },
                    fracStart = 0f,
                    fracSpan = 1f,
                )

                val size = candidate.length()
                if (smallestFile == null || size < smallestFile.length()) {
                    smallestFile?.delete()
                    smallestFile = candidate
                }
                if (size <= targetBytes) {
                    if (bestFittingFile != null && bestFittingFile != smallestFile) {
                        bestFittingFile.delete()
                    }
                    bestFittingFile = candidate
                    high = mid - 1
                } else {
                    if (candidate != smallestFile && candidate != bestFittingFile) {
                        candidate.delete()
                    }
                    low = mid + 1
                }
            }

            pageCount = pages
            val chosen = bestFittingFile ?: smallestFile
                ?: throw DrakduException.IoFailure("Compression produced no output")
            chosen.copyTo(finalFile, overwrite = true)
            bestFittingFile?.delete()
            smallestFile?.delete()

            hitTarget = finalFile.length() <= targetBytes
            noteCode = if (hitTarget) ResultNoteCode.TARGET_REACHED else ResultNoteCode.BEST_EFFORT_SMALLEST
        }

        onProgress(JobProgress(1f, JobStage.CLEANING_UP))
        return PdfOperationResult(
            jobId = jobId,
            toolId = "compress",
            outputs = listOf(
                PdfOutputFile(
                    stagingPath = finalFile.absolutePath,
                    suggestedName = suggestedName,
                    sizeBytes = finalFile.length(),
                    pageCount = pageCount,
                ),
            ),
            inputTotalBytes = inputBytes,
            outputTotalBytes = finalFile.length(),
            hitTarget = hitTarget,
            noteCode = noteCode,
        )
    }

    private suspend fun renderWithPdfRenderer(
        renderSource: File,
        destination: File,
        workDir: String,
        dpi: Float,
        quality: Float,
        onProgress: (JobProgress) -> Unit,
        fracStart: Float,
        fracSpan: Float,
    ): Int {
        val pfd = ParcelFileDescriptor.open(renderSource, ParcelFileDescriptor.MODE_READ_ONLY)
        try {
            val renderer = try {
                PdfRenderer(pfd)
            } catch (ex: SecurityException) {
                throw DrakduException.PasswordRequired()
            }
            try {
                val total = renderer.pageCount
                PDDocument(memorySetting(workDir)).use { outDoc ->
                    val scale = dpi / 72f
                    for (i in 0 until total) {
                        currentCoroutineContext().ensureActive()
                        val page = renderer.openPage(i)
                        val ptWidth = page.width.toFloat()
                        val ptHeight = page.height.toFloat()
                        val bmpW = (ptWidth * scale).roundToInt().coerceAtLeast(1)
                        val bmpH = (ptHeight * scale).roundToInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                        try {
                            Canvas(bitmap).drawColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            val imgObj = JPEGFactory.createFromImage(outDoc, bitmap, quality)
                            val outPage = PDPage(PDRectangle(ptWidth, ptHeight))
                            outDoc.addPage(outPage)
                            PDPageContentStream(outDoc, outPage).use { cs ->
                                cs.drawImage(imgObj, 0f, 0f, ptWidth, ptHeight)
                            }
                        } finally {
                            page.close()
                            if (!bitmap.isRecycled) bitmap.recycle()
                        }
                        onProgress(
                            JobProgress(
                                fraction = fracStart + fracSpan * ((i + 1).toFloat() / max(total, 1)),
                                stage = JobStage.PROCESSING,
                                currentPage = i + 1,
                                totalPages = total,
                            ),
                        )
                    }
                    stripMetadata(outDoc)
                    outDoc.save(destination)
                }
                return total
            } finally {
                renderer.close()
            }
        } finally {
            pfd.close()
        }
    }

    override suspend fun unlock(
        file: PickedFile,
        password: PasswordChars,
        jobId: String,
        workDir: String,
        outputDir: String,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = withContext(Dispatchers.IO) {
        val staged = stageInputFile(file, workDir, "unlock")
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PdfFileNames.withSuffix(file.displayName, "_unlocked")
        val outFile = File(outDir, suggestedName)
        val inputBytes = staged.length()
        val pages: Int

        try {
            loadDocument(staged, workDir, password).use { doc ->
                if (!doc.isEncrypted) {
                    throw DrakduException.NotEncrypted()
                }
                pages = doc.numberOfPages
                doc.isAllSecurityToBeRemoved = true
                onProgress(JobProgress(0.75f, JobStage.WRITING))
                doc.save(outFile)
            }
        } finally {
            password.wipe()
        }

        onProgress(JobProgress(1f, JobStage.CLEANING_UP))
        PdfOperationResult(
            jobId = jobId,
            toolId = "unlock",
            outputs = listOf(
                PdfOutputFile(
                    stagingPath = outFile.absolutePath,
                    suggestedName = suggestedName,
                    sizeBytes = outFile.length(),
                    pageCount = pages,
                ),
            ),
            inputTotalBytes = inputBytes,
            outputTotalBytes = outFile.length(),
        )
    }

    override suspend fun lock(
        file: PickedFile,
        newPassword: PasswordChars,
        jobId: String,
        workDir: String,
        outputDir: String,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = withContext(Dispatchers.IO) {
        val staged = stageInputFile(file, workDir, "lock")
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PdfFileNames.withSuffix(file.displayName, "_locked")
        val outFile = File(outDir, suggestedName)
        val inputBytes = staged.length()
        val pages: Int
        var tempPw = ""

        try {
            loadDocument(staged, workDir, null).use { doc ->
                pages = doc.numberOfPages
                val chars = newPassword.copyBuffer()
                try {
                    tempPw = chars.concatToString()
                } finally {
                    chars.fill('\u0000')
                }
                val policy = StandardProtectionPolicy(tempPw, tempPw, AccessPermission()).apply {
                    encryptionKeyLength = 256
                }
                onProgress(JobProgress(0.75f, JobStage.WRITING))
                doc.protect(policy)
                doc.save(outFile)
            }
        } finally {
            tempPw = ""
            newPassword.wipe()
        }

        onProgress(JobProgress(1f, JobStage.CLEANING_UP))
        PdfOperationResult(
            jobId = jobId,
            toolId = "lock",
            outputs = listOf(
                PdfOutputFile(
                    stagingPath = outFile.absolutePath,
                    suggestedName = suggestedName,
                    sizeBytes = outFile.length(),
                    pageCount = pages,
                ),
            ),
            inputTotalBytes = inputBytes,
            outputTotalBytes = outFile.length(),
        )
    }

    private fun stripMetadata(doc: PDDocument) {
        runCatching {
            doc.documentCatalog.metadata = null
            doc.documentInformation.title = null
            doc.documentInformation.author = null
            doc.documentInformation.subject = null
            doc.documentInformation.keywords = null
            doc.documentInformation.creator = null
            doc.documentInformation.producer = null
        }
    }

    private fun downscaleBitmapIfNeeded(bitmap: Bitmap, maxDimensionPx: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxDimensionPx || longest <= 0) return bitmap
        val scale = maxDimensionPx.toDouble() / longest.toDouble()
        val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    override suspend fun renderPagePreview(
        file: PickedFile,
        pageIndex: Int,
        maxWidthPx: Int,
        workDir: String,
        password: PasswordChars?,
    ): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val staged = stageInputFile(file, workDir, "prev_$pageIndex")
            ParcelFileDescriptor.open(staged, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (pageIndex !in 0 until renderer.pageCount) return@withContext null
                    renderer.openPage(pageIndex).use { page ->
                        val ratio = maxWidthPx.toFloat() / max(page.width, 1).toFloat()
                        val w = maxWidthPx.coerceAtLeast(64)
                        val h = (page.height * ratio).roundToInt().coerceAtLeast(64)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val baos = java.io.ByteArrayOutputStream()
                        bmp.compress(Bitmap.CompressFormat.PNG, 90, baos)
                        bmp.recycle()
                        baos.toByteArray()
                    }
                }
            }
        }.getOrNull()
    }

    override suspend fun rotate(
        file: PickedFile,
        degrees: Int,
        jobId: String,
        workDir: String,
        outputDir: String,
        password: PasswordChars?,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = withContext(Dispatchers.IO) {
        onProgress(JobProgress(0.15f, JobStage.READING))
        val src = stageInputFile(file, workDir, "rot")
        val outDir = File(outputDir).apply { mkdirs() }
        val suggested = PdfFileNames.withSuffix(file.displayName, "_rotated")
        val outFile = File(outDir, suggested)
        var pageCount = 0
        loadDocument(src, workDir, password).use { doc ->
            pageCount = doc.numberOfPages
            val delta = ((degrees % 360) + 360) % 360
            for (i in 0 until pageCount) {
                currentCoroutineContext().ensureActive()
                val p = doc.getPage(i)
                p.rotation = (p.rotation + delta) % 360
                onProgress(JobProgress(0.2f + 0.65f * ((i + 1).toFloat() / max(pageCount, 1)), JobStage.PROCESSING, i + 1, pageCount))
            }
            doc.setAllSecurityToBeRemoved(true)
            onProgress(JobProgress(0.92f, JobStage.WRITING))
            doc.save(outFile)
        }
        onProgress(JobProgress(1f, JobStage.CLEANING_UP))
        PdfOperationResult(
            jobId = jobId,
            toolId = "rotate",
            outputs = listOf(PdfOutputFile(outFile.absolutePath, suggested, outFile.length(), pageCount)),
            inputTotalBytes = src.length(),
            outputTotalBytes = outFile.length(),
        )
    }

    override suspend fun extractText(
        file: PickedFile,
        workDir: String,
        password: PasswordChars?,
    ): String = withContext(Dispatchers.IO) {
        val src = stageInputFile(file, workDir, "txt")
        loadDocument(src, workDir, password).use { doc ->
            com.tom_roush.pdfbox.text.PDFTextStripper().getText(doc).trim()
        }
    }

    override suspend fun exportImages(
        file: PickedFile,
        jobId: String,
        workDir: String,
        outputDir: String,
        tier: DeviceTier,
        password: PasswordChars?,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = withContext(Dispatchers.IO) {
        onProgress(JobProgress(0.1f, JobStage.READING))
        val src = stageInputFile(file, workDir, "imgs")
        val outDir = File(outputDir).apply { mkdirs() }
        val maxDim = when (tier) {
            DeviceTier.LITE -> 1100
            DeviceTier.BALANCED -> 1500
            DeviceTier.PRO -> 1900
        }
        val outputs = mutableListOf<PdfOutputFile>()
        val stem = file.displayName.substringBeforeLast('.').ifBlank { "page" }
        var totalOut = 0L
        ParcelFileDescriptor.open(src, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val count = renderer.pageCount.coerceAtMost(40)
                for (i in 0 until count) {
                    currentCoroutineContext().ensureActive()
                    renderer.openPage(i).use { page ->
                        val ratio = maxDim.toFloat() / max(page.width, page.height).coerceAtLeast(1).toFloat()
                        val w = (page.width * ratio).roundToInt().coerceAtLeast(64)
                        val h = (page.height * ratio).roundToInt().coerceAtLeast(64)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val name = "${stem}_page_${i + 1}.png"
                        val outFile = File(outDir, name)
                        FileOutputStream(outFile).use { fos ->
                            bmp.compress(Bitmap.CompressFormat.PNG, 92, fos)
                        }
                        bmp.recycle()
                        totalOut += outFile.length()
                        outputs.add(PdfOutputFile(outFile.absolutePath, name, outFile.length(), 1))
                        onProgress(JobProgress(0.15f + 0.8f * ((i + 1).toFloat() / max(count, 1)), JobStage.PROCESSING, i + 1, count))
                    }
                }
            }
        }
        onProgress(JobProgress(1f, JobStage.CLEANING_UP))
        PdfOperationResult(
            jobId = jobId,
            toolId = "pdf_to_images",
            outputs = outputs,
            inputTotalBytes = src.length(),
            outputTotalBytes = totalOut,
        )
    }

    override suspend fun imagesToPdf(
        images: List<PickedFile>,
        fit: ImagePdfFit,
        jobId: String,
        workDir: String,
        outputDir: String,
        tier: DeviceTier,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = withContext(Dispatchers.IO) {
        if (images.isEmpty()) throw DrakduException.IoFailure("No images selected")
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PdfFileNames.withSuffix(images.first().displayName, "_images")
        val outFile = File(outDir, suggestedName)
        var inputTotal = 0L

        PDDocument(memorySetting(workDir)).use { doc ->
            images.forEachIndexed { idx, picked ->
                currentCoroutineContext().ensureActive()
                val staged = stageInputFile(picked, workDir, "img_$idx")
                inputTotal += staged.length()

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(staged.absolutePath, bounds)
                var sample = 1
                val maxSide = max(bounds.outWidth, bounds.outHeight)
                while (maxSide / (sample * 2) >= tier.maxSharpImageDimensionPx) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                val decoded = BitmapFactory.decodeFile(staged.absolutePath, decodeOpts)
                    ?: throw DrakduException.CorruptOrUnsupportedPdf("Unsupported image: ${picked.displayName}")

                var rgb: Bitmap? = null
                try {
                    rgb = downscaleBitmapIfNeeded(decoded, tier.maxSharpImageDimensionPx)
                    val imgObj = JPEGFactory.createFromImage(doc, rgb, 0.88f)
                    val w = rgb.width.toFloat().coerceAtLeast(1f)
                    val h = rgb.height.toFloat().coerceAtLeast(1f)

                    val pageRect: PDRectangle
                    val drawX: Float
                    val drawY: Float
                    val drawW: Float
                    val drawH: Float
                    if (fit == ImagePdfFit.ORIGINAL_SIZE) {
                        pageRect = PDRectangle(w, h)
                        drawX = 0f; drawY = 0f; drawW = w; drawH = h
                    } else {
                        val a4 = PDRectangle.A4
                        pageRect = if (w > h) PDRectangle(a4.height, a4.width) else a4
                        val margin = 24f
                        val scale = minOf((pageRect.width - margin * 2f) / w, (pageRect.height - margin * 2f) / h)
                        drawW = w * scale
                        drawH = h * scale
                        drawX = (pageRect.width - drawW) / 2f
                        drawY = (pageRect.height - drawH) / 2f
                    }
                    val page = PDPage(pageRect)
                    doc.addPage(page)
                    PDPageContentStream(doc, page).use { cs ->
                        cs.drawImage(imgObj, drawX, drawY, drawW, drawH)
                    }
                } finally {
                    if (rgb != null && rgb !== decoded && !rgb.isRecycled) rgb.recycle()
                    if (!decoded.isRecycled) decoded.recycle()
                }

                onProgress(
                    JobProgress(
                        fraction = 0.1f + 0.78f * ((idx + 1).toFloat() / images.size),
                        stage = JobStage.PROCESSING,
                        currentPage = idx + 1,
                        totalPages = images.size,
                    ),
                )
            }
            stripMetadata(doc)
            onProgress(JobProgress(0.92f, JobStage.WRITING))
            doc.save(outFile)
        }

        onProgress(JobProgress(1f, JobStage.CLEANING_UP))
        PdfOperationResult(
            jobId = jobId,
            toolId = "images_to_pdf",
            outputs = listOf(PdfOutputFile(outFile.absolutePath, suggestedName, outFile.length(), images.size)),
            inputTotalBytes = inputTotal,
            outputTotalBytes = outFile.length(),
        )
    }

    override suspend fun organizePages(
        file: PickedFile,
        edits: List<PageEdit>,
        jobId: String,
        workDir: String,
        outputDir: String,
        password: PasswordChars?,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = withContext(Dispatchers.IO) {
        if (edits.isEmpty()) throw DrakduException.InvalidPageRange("Keep at least one page")
        val staged = stageInputFile(file, workDir, "org")
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PdfFileNames.withSuffix(file.displayName, "_organized")
        val outFile = File(outDir, suggestedName)

        loadDocument(staged, workDir, password).use { srcDoc ->
            val maxIndex = srcDoc.numberOfPages - 1
            PDDocument(memorySetting(workDir)).use { outDoc ->
                edits.forEachIndexed { idx, edit ->
                    currentCoroutineContext().ensureActive()
                    if (edit.sourceIndex !in 0..maxIndex) {
                        throw DrakduException.InvalidPageRange("Page ${edit.sourceIndex + 1} out of range")
                    }
                    val imported = outDoc.importPage(srcDoc.getPage(edit.sourceIndex))
                    val totalRot = ((imported.rotation + edit.rotationDeltaDegrees) % 360 + 360) % 360
                    imported.rotation = totalRot
                    onProgress(
                        JobProgress(
                            fraction = 0.1f + 0.8f * ((idx + 1).toFloat() / edits.size),
                            stage = JobStage.PROCESSING,
                            currentPage = idx + 1,
                            totalPages = edits.size,
                        ),
                    )
                }
                stripMetadata(outDoc)
                onProgress(JobProgress(0.94f, JobStage.WRITING))
                outDoc.save(outFile)
            }
        }

        onProgress(JobProgress(1f, JobStage.CLEANING_UP))
        PdfOperationResult(
            jobId = jobId,
            toolId = "organize",
            outputs = listOf(PdfOutputFile(outFile.absolutePath, suggestedName, outFile.length(), edits.size)),
            inputTotalBytes = staged.length(),
            outputTotalBytes = outFile.length(),
        )
    }

    override suspend fun createEmergencyCardPdf(
        content: EmergencyCardContent,
        jobId: String,
        workDir: String,
        outputDir: String,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = withContext(Dispatchers.IO) {
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = "drakdu_emergency_card.pdf"
        val outFile = File(outDir, suggestedName)
        onProgress(JobProgress(0.2f, JobStage.WRITING))

        val bold = PDType1Font.HELVETICA_BOLD
        val regular = PDType1Font.HELVETICA
        val pageWidth = PDRectangle.A4.width
        val pageHeight = PDRectangle.A4.height
        val margin = 44f
        val contentWidth = pageWidth - margin * 2f

        fun safeAscii(raw: String): String = raw
            .replace("—", "-").replace("–", "-").replace("·", "-")
            .replace("•", "-").replace("→", "->").replace("×", "x")
            .replace("÷", "/").replace("’", "'").replace("‘", "'")
            .replace("“", "\"").replace("”", "\"")
            .map { if (it.code in 32..126 || it.code in 160..255) it else ' ' }
            .joinToString("")

        fun wrapLine(text: String, font: PDType1Font, size: Float, maxW: Float): List<String> {
            val words = safeAscii(text).split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) return listOf("")
            val lines = mutableListOf<String>()
            var current = words.first()
            for (word in words.drop(1)) {
                val candidate = "$current $word"
                if (font.getStringWidth(candidate) / 1000f * size <= maxW) {
                    current = candidate
                } else {
                    lines.add(current)
                    current = word
                }
            }
            lines.add(current)
            return lines
        }

        PDDocument(memorySetting(workDir)).use { doc ->
            var page = PDPage(PDRectangle.A4)
            doc.addPage(page)
            var cs = PDPageContentStream(doc, page)
            var y = pageHeight - margin

            fun drawLine(text: String, font: PDType1Font, size: Float, r: Int, g: Int, b: Int, indent: Float = 0f, spaceAfter: Float = 4f) {
                if (y < margin + size + 16f) {
                    cs.close()
                    page = PDPage(PDRectangle.A4)
                    doc.addPage(page)
                    cs = PDPageContentStream(doc, page)
                    y = pageHeight - margin
                }
                cs.beginText()
                cs.setNonStrokingColor(r / 255f, g / 255f, b / 255f)
                cs.setFont(font, size)
                cs.newLineAtOffset(margin + indent, y)
                cs.showText(text)
                cs.endText()
                y -= size + spaceAfter
            }

            cs.setNonStrokingColor(26 / 255f, 90 / 255f, 100 / 255f)
            cs.addRect(margin, y - 48f, contentWidth, 56f)
            cs.fill()
            cs.beginText()
            cs.setNonStrokingColor(245 / 255f, 252 / 255f, 252 / 255f)
            cs.setFont(bold, 18f)
            cs.newLineAtOffset(margin + 16f, y - 18f)
            cs.showText(safeAscii(content.title))
            cs.endText()
            cs.beginText()
            cs.setNonStrokingColor(214 / 255f, 237 / 255f, 242 / 255f)
            cs.setFont(regular, 10f)
            cs.newLineAtOffset(margin + 16f, y - 36f)
            cs.showText(safeAscii(content.subtitle))
            cs.endText()
            y -= 72f

            drawLine(safeAscii(content.checklistHeading).uppercase(), bold, 11f, 26, 90, 100, spaceAfter = 6f)
            content.checklistLines.forEach { line ->
                wrapLine(line, regular, 10.5f, contentWidth - 10f).forEachIndexed { idx, wLine ->
                    drawLine(wLine, regular, 10.5f, 22, 36, 41, indent = if (idx == 0) 6f else 18f, spaceAfter = 3.5f)
                }
            }
            y -= 10f

            content.referenceSections.forEach { section ->
                cs.setStrokingColor(212 / 255f, 224 / 255f, 229 / 255f)
                cs.setLineWidth(0.75f)
                cs.moveTo(margin, y + 4f)
                cs.lineTo(pageWidth - margin, y + 4f)
                cs.stroke()
                y -= 8f
                drawLine(safeAscii(section.heading).uppercase(), bold, 11f, 26, 90, 100, spaceAfter = 5f)
                section.lines.forEach { rawLine ->
                    wrapLine(rawLine, regular, 10f, contentWidth - 8f).forEach { wLine ->
                        drawLine(wLine, regular, 10f, 31, 48, 54, indent = 4f, spaceAfter = 3f)
                    }
                }
                y -= 8f
            }

            cs.close()
            stripMetadata(doc)
            doc.save(outFile)
            val pageCount = doc.numberOfPages
            onProgress(JobProgress(1f, JobStage.CLEANING_UP))
            return@withContext PdfOperationResult(
                jobId = jobId,
                toolId = "emergency_card",
                outputs = listOf(PdfOutputFile(outFile.absolutePath, suggestedName, outFile.length(), pageCount)),
                inputTotalBytes = 0L,
                outputTotalBytes = outFile.length(),
            )
        }
    }

    private fun toWinAnsi(raw: String): String = raw
        .replace("—", "-").replace("–", "-").replace("·", "-")
        .replace("•", "-").replace("→", "->").replace("×", "x")
        .replace("÷", "/").replace("’", "'").replace("‘", "'")
        .replace("“", "\"").replace("”", "\"").replace("\t", "    ")
        .map { if (it.code in 32..126 || it.code in 160..255) it else ' ' }
        .joinToString("")

    override suspend fun watermark(
        file: PickedFile,
        options: WatermarkOptions,
        jobId: String,
        workDir: String,
        outputDir: String,
        password: PasswordChars?,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = withContext(Dispatchers.IO) {
        val label = toWinAnsi(options.text.trim())
        if (label.isEmpty()) throw DrakduException.IoFailure("Enter watermark text")
        val staged = stageInputFile(file, workDir, "wm_in")
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PdfFileNames.withSuffix(file.displayName, "_watermarked")
        val outFile = File(outDir, suggestedName)
        val font = PDType1Font.HELVETICA_BOLD
        val fontSize = options.fontSize.coerceIn(14f, 120f)
        val opacity = options.opacity.coerceIn(0.05f, 0.85f)
        val angleRad = Math.toRadians(options.angleDegrees.coerceIn(-85f, 85f).toDouble())

        loadDocument(staged, workDir, password).use { doc ->
            val total = doc.numberOfPages
            val targets = if (options.pageRangeText.isBlank()) {
                (1..total).toList()
            } else {
                PageRangeParser.parseMergedSelection(options.pageRangeText, total).getOrThrow()
            }
            val targetSet = targets.map { it - 1 }.toSet()
            val gs = PDExtendedGraphicsState().apply { nonStrokingAlphaConstant = opacity }
            val textWidth = font.getStringWidth(label) / 1000f * fontSize

            for (i in 0 until total) {
                currentCoroutineContext().ensureActive()
                if (i in targetSet) {
                    val page = doc.getPage(i)
                    val box = page.cropBox ?: page.mediaBox
                    val cx = box.lowerLeftX + box.width / 2f
                    val cy = box.lowerLeftY + box.height / 2f
                    PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                        cs.saveGraphicsState()
                        cs.setGraphicsStateParameters(gs)
                        cs.setNonStrokingColor(0.18f, 0.25f, 0.28f)
                        cs.beginText()
                        cs.setFont(font, fontSize)
                        val m = Matrix.getRotateInstance(angleRad, cx, cy)
                        m.translate(-textWidth / 2f, -fontSize / 3f)
                        cs.setTextMatrix(m)
                        cs.showText(label)
                        cs.endText()
                        cs.restoreGraphicsState()
                    }
                }
                onProgress(JobProgress(0.1f + 0.8f * ((i + 1).toFloat() / total), JobStage.PROCESSING, i + 1, total))
            }
            stripMetadata(doc)
            onProgress(JobProgress(0.94f, JobStage.WRITING))
            doc.save(outFile)
            onProgress(JobProgress(1f, JobStage.CLEANING_UP))
            PdfOperationResult(
                jobId = jobId,
                toolId = "watermark",
                outputs = listOf(PdfOutputFile(outFile.absolutePath, suggestedName, outFile.length(), total)),
                inputTotalBytes = staged.length(),
                outputTotalBytes = outFile.length(),
            )
        }
    }

    override suspend fun addPageNumbers(
        file: PickedFile,
        options: PageNumberOptions,
        jobId: String,
        workDir: String,
        outputDir: String,
        password: PasswordChars?,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = withContext(Dispatchers.IO) {
        val staged = stageInputFile(file, workDir, "num_in")
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PdfFileNames.withSuffix(file.displayName, "_numbered")
        val outFile = File(outDir, suggestedName)
        val font = PDType1Font.HELVETICA
        val fontSize = options.fontSize.coerceIn(7f, 20f)

        loadDocument(staged, workDir, password).use { doc ->
            val total = doc.numberOfPages
            val lastNum = options.startNumber + total - 1
            for (i in 0 until total) {
                currentCoroutineContext().ensureActive()
                if (!(options.skipFirstPage && i == 0)) {
                    val page = doc.getPage(i)
                    val box = page.cropBox ?: page.mediaBox
                    val displayNum = options.startNumber + i
                    val text = when (options.format) {
                        PageNumberFormat.NUMBER_ONLY -> "$displayNum"
                        PageNumberFormat.X_OF_N -> "$displayNum / $lastNum"
                        PageNumberFormat.PAGE_X_OF_N -> "Page $displayNum of $lastNum"
                    }
                    val tw = font.getStringWidth(text) / 1000f * fontSize
                    val x = when (options.position) {
                        PageNumberPosition.BOTTOM_CENTER, PageNumberPosition.TOP_CENTER ->
                            box.lowerLeftX + (box.width - tw) / 2f
                        PageNumberPosition.BOTTOM_END, PageNumberPosition.TOP_END ->
                            box.lowerLeftX + box.width - tw - 28f
                    }
                    val y = when (options.position) {
                        PageNumberPosition.BOTTOM_CENTER, PageNumberPosition.BOTTOM_END ->
                            box.lowerLeftY + 20f
                        PageNumberPosition.TOP_CENTER, PageNumberPosition.TOP_END ->
                            box.lowerLeftY + box.height - 24f
                    }
                    PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                        cs.beginText()
                        cs.setNonStrokingColor(0.24f, 0.30f, 0.32f)
                        cs.setFont(font, fontSize)
                        cs.newLineAtOffset(x, y)
                        cs.showText(text)
                        cs.endText()
                    }
                }
                onProgress(JobProgress(0.1f + 0.8f * ((i + 1).toFloat() / total), JobStage.PROCESSING, i + 1, total))
            }
            stripMetadata(doc)
            onProgress(JobProgress(0.94f, JobStage.WRITING))
            doc.save(outFile)
            onProgress(JobProgress(1f, JobStage.CLEANING_UP))
            PdfOperationResult(
                jobId = jobId,
                toolId = "page_numbers",
                outputs = listOf(PdfOutputFile(outFile.absolutePath, suggestedName, outFile.length(), total)),
                inputTotalBytes = staged.length(),
                outputTotalBytes = outFile.length(),
            )
        }
    }

    override suspend fun redactPages(
        file: PickedFile,
        redactions: List<RedactionRect>,
        jobId: String,
        workDir: String,
        outputDir: String,
        tier: DeviceTier,
        password: PasswordChars?,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = withContext(Dispatchers.IO) {
        val validByPage = redactions
            .filter { it.rightFraction > it.leftFraction && it.bottomFraction > it.topFraction }
            .groupBy { it.pageIndex }
        if (validByPage.isEmpty()) throw DrakduException.IoFailure("Add at least one redaction box")

        val staged = stageInputFile(file, workDir, "red_in")
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PdfFileNames.withSuffix(file.displayName, "_redacted")
        val outFile = File(outDir, suggestedName)
        var renderFile = staged

        loadDocument(staged, workDir, password).use { srcDoc ->
            if (srcDoc.isEncrypted) {
                srcDoc.isAllSecurityToBeRemoved = true
                renderFile = File(workDir, "red_decrypted.pdf")
                srcDoc.save(renderFile)
            }
            val total = srcDoc.numberOfPages
            val inRangeByPage = validByPage.filterKeys { it in 0 until total }
            if (inRangeByPage.isEmpty()) {
                throw DrakduException.InvalidPageRange("No redaction boxes match pages 1-$total")
            }
            val blackPaint = Paint().apply { color = Color.BLACK; style = Paint.Style.FILL }
            ParcelFileDescriptor.open(renderFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    PDDocument(memorySetting(workDir)).use { outDoc ->
                        for (i in 0 until total) {
                            currentCoroutineContext().ensureActive()
                            val rects = inRangeByPage[i]
                            if (rects.isNullOrEmpty()) {
                                outDoc.importPage(srcDoc.getPage(i))
                            } else {
                                renderer.openPage(i).use { page ->
                                    val scale = (tier.maxRenderDpi.coerceIn(130, 200) / 72f)
                                    val w = (page.width * scale).roundToInt().coerceIn(300, tier.maxSharpImageDimensionPx)
                                    val h = (page.height * scale).roundToInt().coerceIn(300, tier.maxSharpImageDimensionPx)
                                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                    try {
                                        val canvas = Canvas(bmp)
                                        canvas.drawColor(Color.WHITE)
                                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                        rects.forEach { r ->
                                            val l = r.leftFraction.coerceIn(0f, 1f) * w
                                            val t = r.topFraction.coerceIn(0f, 1f) * h
                                            val ri = r.rightFraction.coerceIn(0f, 1f) * w
                                            val b = r.bottomFraction.coerceIn(0f, 1f) * h
                                            canvas.drawRect(RectF(l, t, ri, b), blackPaint)
                                        }
                                        val outBox = PDRectangle(page.width.toFloat(), page.height.toFloat())
                                        val newPage = PDPage(outBox)
                                        outDoc.addPage(newPage)
                                        val pdfImg = JPEGFactory.createFromImage(outDoc, bmp, 0.90f)
                                        PDPageContentStream(outDoc, newPage).use { cs ->
                                            cs.drawImage(pdfImg, 0f, 0f, outBox.width, outBox.height)
                                        }
                                    } finally {
                                        if (!bmp.isRecycled) bmp.recycle()
                                    }
                                }
                            }
                            onProgress(JobProgress(0.1f + 0.8f * ((i + 1).toFloat() / total), JobStage.PROCESSING, i + 1, total))
                        }
                        stripMetadata(outDoc)
                        onProgress(JobProgress(0.94f, JobStage.WRITING))
                        outDoc.save(outFile)
                    }
                }
            }
            onProgress(JobProgress(1f, JobStage.CLEANING_UP))
            PdfOperationResult(
                jobId = jobId,
                toolId = "redact",
                outputs = listOf(PdfOutputFile(outFile.absolutePath, suggestedName, outFile.length(), total)),
                inputTotalBytes = staged.length(),
                outputTotalBytes = outFile.length(),
            )
        }
    }

    override suspend fun convertDocxToPdf(
        file: PickedFile,
        jobId: String,
        workDir: String,
        outputDir: String,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = withContext(Dispatchers.IO) {
        val staged = stageInputFile(file, workDir, "docx_in")
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PdfFileNames.withSuffix(file.displayName, "_from_docx")
        val outFile = File(outDir, suggestedName)
        onProgress(JobProgress(0.15f, JobStage.PREPARING))

        val blocks = parseDocxSafely(staged)
        if (blocks.isEmpty()) throw DrakduException.CorruptOrUnsupportedPdf("No readable text found in .docx")
        onProgress(JobProgress(0.4f, JobStage.PROCESSING))

        val bold = PDType1Font.HELVETICA_BOLD
        val regular = PDType1Font.HELVETICA
        val pageWidth = PDRectangle.A4.width
        val pageHeight = PDRectangle.A4.height
        val margin = 48f
        val maxWidth = pageWidth - margin * 2f

        fun wrap(raw: String, font: PDType1Font, size: Float): List<String> {
            val words = toWinAnsi(raw).split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) return listOf("")
            val out = mutableListOf<String>()
            var line = words.first()
            for (w in words.drop(1)) {
                val cand = "$line $w"
                if (font.getStringWidth(cand) / 1000f * size <= maxWidth) line = cand
                else { out.add(line); line = w }
            }
            out.add(line)
            return out
        }

        PDDocument(memorySetting(workDir)).use { doc ->
            var page = PDPage(PDRectangle.A4)
            doc.addPage(page)
            var cs = PDPageContentStream(doc, page)
            var y = pageHeight - margin

            fun drawText(line: String, font: PDType1Font, size: Float, indent: Float, spaceAfter: Float) {
                if (y < margin + size + 8f) {
                    cs.close()
                    page = PDPage(PDRectangle.A4)
                    doc.addPage(page)
                    cs = PDPageContentStream(doc, page)
                    y = pageHeight - margin
                }
                cs.beginText()
                cs.setNonStrokingColor(0.09f, 0.14f, 0.16f)
                cs.setFont(font, size)
                cs.newLineAtOffset(margin + indent, y)
                cs.showText(line)
                cs.endText()
                y -= size + spaceAfter
            }

            blocks.forEach { block ->
                currentCoroutineContext().ensureActive()
                val font = if (block.bold || block.kind == DocxBlockKind.HEADING_1 || block.kind == DocxBlockKind.HEADING_2) bold else regular
                val size = when (block.kind) {
                    DocxBlockKind.HEADING_1 -> 16f
                    DocxBlockKind.HEADING_2 -> 13f
                    DocxBlockKind.TABLE_ROW -> 9.5f
                    else -> 10.5f
                }
                val prefix = if (block.kind == DocxBlockKind.BULLET) "- " else ""
                val indent = if (block.kind == DocxBlockKind.BULLET) 10f else 0f
                val gap = when (block.kind) {
                    DocxBlockKind.HEADING_1 -> 8f
                    DocxBlockKind.HEADING_2 -> 6f
                    else -> 4f
                }
                wrap(prefix + block.text, font, size).forEachIndexed { idx, wLine ->
                    drawText(wLine, font, size, if (idx == 0) indent else indent + 10f, 3.5f)
                }
                y -= gap
            }
            cs.close()
            stripMetadata(doc)
            onProgress(JobProgress(0.92f, JobStage.WRITING))
            doc.save(outFile)
            val pageCount = doc.numberOfPages
            onProgress(JobProgress(1f, JobStage.CLEANING_UP))
            PdfOperationResult(
                jobId = jobId,
                toolId = "docx_to_pdf",
                outputs = listOf(PdfOutputFile(outFile.absolutePath, suggestedName, outFile.length(), pageCount)),
                inputTotalBytes = staged.length(),
                outputTotalBytes = outFile.length(),
            )
        }
    }

    private fun parseDocxSafely(src: File): List<DocxBlock> {
        var docXmlBytes: ByteArray? = null
        var entries = 0
        ZipInputStream(src.inputStream().buffered()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entries++
                if (entries > 250) throw DrakduException.CorruptOrUnsupportedPdf("Archive has too many entries")
                if (entry.name.equals("word/document.xml", ignoreCase = true)) {
                    val baos = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val read = zip.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > 10L * 1024L * 1024L) {
                            throw DrakduException.CorruptOrUnsupportedPdf("Document XML exceeds 10 MB safety limit")
                        }
                        baos.write(buf, 0, read)
                    }
                    docXmlBytes = baos.toByteArray()
                    break
                }
                zip.closeEntry()
            }
        }
        val xmlBytes = docXmlBytes ?: throw DrakduException.CorruptOrUnsupportedPdf("Not a valid .docx document")
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            isXIncludeAware = false
            isExpandEntityReferences = false
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        }
        val dom = factory.newDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
        val bodies = dom.getElementsByTagNameNS("*", "body")
        if (bodies.length == 0) return emptyList()
        val body = bodies.item(0)
        val blocks = mutableListOf<DocxBlock>()

        fun extractParagraphText(p: Element): Triple<String, String, Boolean> {
            val styleNodes = p.getElementsByTagNameNS("*", "pStyle")
            val style = if (styleNodes.length > 0) {
                val e = styleNodes.item(0) as? Element
                e?.getAttributeNS("*", "val").orEmpty().ifBlank { e?.getAttribute("w:val").orEmpty() }
            } else ""
            val isBullet = p.getElementsByTagNameNS("*", "numPr").length > 0
            val runs = p.getElementsByTagNameNS("*", "r")
            val text = buildString {
                for (ri in 0 until runs.length) {
                    val tNodes = (runs.item(ri) as? Element)?.getElementsByTagNameNS("*", "t") ?: continue
                    for (ti in 0 until tNodes.length) {
                        append(tNodes.item(ti).textContent.orEmpty())
                    }
                }
            }.trim()
            return Triple(style, text, isBullet)
        }

        val children = body.childNodes
        for (i in 0 until children.length) {
            val node = children.item(i)
            if (node.nodeType != Node.ELEMENT_NODE) continue
            val el = node as Element
            when (el.localName) {
                "p" -> {
                    val (style, text, isBullet) = extractParagraphText(el)
                    if (text.isNotEmpty()) {
                        val kind = when {
                            style.equals("Heading1", true) || style.equals("Title", true) -> DocxBlockKind.HEADING_1
                            style.startsWith("Heading", true) || style.equals("Subtitle", true) -> DocxBlockKind.HEADING_2
                            isBullet -> DocxBlockKind.BULLET
                            else -> DocxBlockKind.PARAGRAPH
                        }
                        blocks.add(DocxBlock(kind, text))
                    }
                }
                "tbl" -> {
                    val rows = el.getElementsByTagNameNS("*", "tr")
                    for (ri in 0 until rows.length) {
                        val rowEl = rows.item(ri) as? Element ?: continue
                        val cells = rowEl.getElementsByTagNameNS("*", "tc")
                        val cellTexts = mutableListOf<String>()
                        for (ci in 0 until cells.length) {
                            val cellEl = cells.item(ci) as? Element ?: continue
                            val ps = cellEl.getElementsByTagNameNS("*", "p")
                            val joined = (0 until ps.length)
                                .mapNotNull { (ps.item(it) as? Element)?.let { p -> extractParagraphText(p).second.takeIf(String::isNotBlank) } }
                                .joinToString(" ")
                            cellTexts.add(joined)
                        }
                        val rowText = cellTexts.joinToString("  |  ").trim()
                        if (rowText.isNotEmpty()) blocks.add(DocxBlock(DocxBlockKind.TABLE_ROW, rowText))
                    }
                }
            }
        }
        return blocks
    }
}
