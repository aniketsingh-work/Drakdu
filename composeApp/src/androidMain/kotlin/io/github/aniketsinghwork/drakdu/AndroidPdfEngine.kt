package io.github.aniketsinghwork.drakdu

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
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
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import io.github.aniketsinghwork.drakdu.core.CompressMode
import io.github.aniketsinghwork.drakdu.core.CompressOptions
import io.github.aniketsinghwork.drakdu.core.DeviceTier
import io.github.aniketsinghwork.drakdu.core.DrakduException
import io.github.aniketsinghwork.drakdu.core.JobProgress
import io.github.aniketsinghwork.drakdu.core.JobStage
import io.github.aniketsinghwork.drakdu.core.PageRangeParser
import io.github.aniketsinghwork.drakdu.core.PasswordChars
import io.github.aniketsinghwork.drakdu.core.PdfEngine
import io.github.aniketsinghwork.drakdu.core.PdfFileNames
import io.github.aniketsinghwork.drakdu.core.PdfInspectInfo
import io.github.aniketsinghwork.drakdu.core.PdfOperationResult
import io.github.aniketsinghwork.drakdu.core.PdfOutputFile
import io.github.aniketsinghwork.drakdu.core.PickedFile
import io.github.aniketsinghwork.drakdu.core.ResultNoteCode
import io.github.aniketsinghwork.drakdu.core.SplitMode
import io.github.aniketsinghwork.drakdu.core.SplitOptions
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
}
