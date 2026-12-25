package io.github.aniketsinghwork.drakdu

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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.apache.pdfbox.Loader
import org.apache.pdfbox.cos.COSName
import org.apache.pdfbox.io.MemoryUsageSetting
import org.apache.pdfbox.io.RandomAccessStreamCache.StreamCacheCreateFunction
import org.apache.pdfbox.io.ScratchFile
import org.apache.pdfbox.multipdf.PDFMergerUtility
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.PDResources
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.encryption.AccessPermission
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.font.Standard14Fonts
import org.apache.pdfbox.pdmodel.graphics.form.PDFormXObject
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import org.apache.pdfbox.rendering.ImageType
import org.apache.pdfbox.rendering.PDFRenderer
import org.apache.pdfbox.util.Matrix
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.awt.Color
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.zip.ZipInputStream
import javax.imageio.ImageIO
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Desktop PDF engine backed by Apache PDFBox 3.0.8 (Apache-2.0).
 * Uses temp-file-only scratch caches scoped strictly to each job's [workDir].
 */
class DesktopPdfEngine : PdfEngine {

    private fun tempCacheFn(workDir: String): StreamCacheCreateFunction {
        val dir = File(workDir).apply { mkdirs() }
        return StreamCacheCreateFunction {
            ScratchFile(MemoryUsageSetting.setupTempFileOnly().setTempDir(dir))
        }
    }

    private fun loadDocument(
        file: File,
        workDir: String,
        password: PasswordChars?,
    ): PDDocument {
        val cacheFn = tempCacheFn(workDir)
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
            Loader.loadPDF(file, tempPassword, null, null, cacheFn)
        } catch (ex: InvalidPasswordException) {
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

    private fun sourceFile(picked: PickedFile): File {
        val f = File(picked.uriOrPath)
        if (!f.exists() || !f.isFile) {
            throw DrakduException.IoFailure("Source file missing: ${picked.displayName}")
        }
        return f
    }

    override suspend fun inspect(
        file: PickedFile,
        workDir: String,
        password: PasswordChars?,
    ): PdfInspectInfo = withContext(Dispatchers.IO) {
        val src = sourceFile(file)
        try {
            loadDocument(src, workDir, password).use { doc ->
                PdfInspectInfo(
                    pageCount = doc.numberOfPages,
                    isEncrypted = doc.isEncrypted,
                    sizeBytes = src.length(),
                )
            }
        } catch (_: DrakduException.PasswordRequired) {
            PdfInspectInfo(pageCount = 0, isEncrypted = true, sizeBytes = src.length())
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

        onProgress(JobProgress(0.05f, JobStage.PREPARING))

        val merger = PDFMergerUtility()
        merger.destinationFileName = outFile.absolutePath

        files.forEachIndexed { idx, picked ->
            currentCoroutineContext().ensureActive()
            val src = sourceFile(picked)
            inputTotal += src.length()
            onProgress(
                JobProgress(
                    fraction = 0.08f + 0.52f * (idx.toFloat() / files.size),
                    stage = JobStage.READING,
                ),
            )
            // Verify readability & page count early without holding all docs in heap.
            loadDocument(src, workDir, null).use { doc ->
                totalPages += doc.numberOfPages
            }
            merger.addSource(src)
        }

        currentCoroutineContext().ensureActive()
        onProgress(JobProgress(0.75f, JobStage.WRITING))
        try {
            merger.mergeDocuments(tempCacheFn(workDir))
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
        val src = sourceFile(file)
        val outDir = File(outputDir).apply { mkdirs() }
        val inputBytes = src.length()
        val outputs = mutableListOf<PdfOutputFile>()
        onProgress(JobProgress(0.05f, JobStage.READING))

        loadDocument(src, workDir, password).use { srcDoc ->
            val pageCount = srcDoc.numberOfPages
            val groups: List<List<Int>> = when (options.mode) {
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
                val suffix = if (groups.size == 1) {
                    "_pages"
                } else {
                    "_part_${idx + 1}"
                }
                val suggestedName = PdfFileNames.withSuffix(file.displayName, suffix)
                val outFile = File(outDir, suggestedName)
                PDDocument(tempCacheFn(workDir)).use { outDoc ->
                    for (oneBased in pages) {
                        val page = srcDoc.getPage(oneBased - 1)
                        outDoc.importPage(page)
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
        val src = sourceFile(file)
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PdfFileNames.withSuffix(file.displayName, "_compressed")
        val finalFile = File(outDir, suggestedName)
        val inputBytes = src.length()

        return@withContext when (options.mode) {
            CompressMode.KEEP_TEXT_SHARP -> compressKeepTextSharp(
                src = src,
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
                src = src,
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

        onProgress(JobProgress(0.05f, JobStage.READING))
        loadDocument(src, workDir, password).use { doc ->
            doc.isAllSecurityToBeRemoved = true
            pageCount = doc.numberOfPages
            val visitedForms = mutableSetOf<org.apache.pdfbox.cos.COSObject>()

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
        visitedForms: MutableSet<org.apache.pdfbox.cos.COSObject>,
    ) {
        val names = resources.xObjectNames?.toList().orEmpty()
        for (name in names) {
            val cosRef = resources.cosObject.getDictionaryObject(COSName.XOBJECT)
                ?.let { (it as? org.apache.pdfbox.cos.COSDictionary)?.getItem(name) }
            val xObj = runCatching { resources.getXObject(name) }.getOrNull() ?: continue

            when (xObj) {
                is PDFormXObject -> {
                    val key = cosRef as? org.apache.pdfbox.cos.COSObject
                    if (key != null && !visitedForms.add(key)) continue
                    xObj.resources?.let { recompressResources(doc, it, maxDimensionPx, jpegQuality, visitedForms) }
                }
                is PDImageXObject -> {
                    // Safety rule: never touch masked/transparent or stencil images in Brick #1
                    // to avoid turning alpha backgrounds solid black or breaking overlays.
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

                    val buffered = runCatching { xObj.image }.getOrNull() ?: continue
                    val scaled = downscaleIfNeeded(buffered, maxDimensionPx)
                    val rgb = ensureRgb(scaled)
                    val candidate = runCatching {
                        JPEGFactory.createFromImage(doc, rgb, jpegQuality)
                    }.getOrNull() ?: continue

                    val newLength = runCatching { candidate.stream.length.toLong() }.getOrDefault(Long.MAX_VALUE)
                    if (newLength + 512L < origLength) {
                        resources.put(name, candidate)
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
        val targetBytes = options.targetSizeKb?.takeIf { it > 0 }?.toLong()?.times(1024L)
        val maxDpi = tier.maxRenderDpi
        val pageCount: Int
        val hitTarget: Boolean?
        val noteCode: ResultNoteCode?

        if (targetBytes == null) {
            val dpi = maxDpi.coerceAtMost(150).toFloat()
            pageCount = renderScannedPdf(src, finalFile, workDir, password, dpi, options.scannedQuality, onProgress, 0f, 1f)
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
            val maxSteps = ladder.size

            // Binary search over quality ladder (highest quality at low index, smallest at high index).
            while (low <= high) {
                currentCoroutineContext().ensureActive()
                val mid = (low + high) / 2
                val (dpi, quality) = ladder[mid]
                val candidate = File(workDir, "scan_try_${mid}.pdf")
                val baseFrac = step.toFloat() / maxSteps
                val span = 1f / maxSteps
                step++

                pages = renderScannedPdf(
                    src = src,
                    destination = candidate,
                    workDir = workDir,
                    password = password,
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
                    high = mid - 1 // try higher quality that still fits
                } else {
                    if (candidate != smallestFile && candidate != bestFittingFile) {
                        candidate.delete()
                    }
                    low = mid + 1 // need stronger compression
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

    private suspend fun renderScannedPdf(
        src: File,
        destination: File,
        workDir: String,
        password: PasswordChars?,
        dpi: Float,
        quality: Float,
        onProgress: (JobProgress) -> Unit,
        fracStart: Float,
        fracSpan: Float,
    ): Int {
        loadDocument(src, workDir, password).use { srcDoc ->
            val renderer = PDFRenderer(srcDoc)
            val total = srcDoc.numberOfPages
            PDDocument(tempCacheFn(workDir)).use { outDoc ->
                for (i in 0 until total) {
                    currentCoroutineContext().ensureActive()
                    val srcBox = srcDoc.getPage(i).mediaBox
                    val rendered = renderer.renderImageWithDPI(i, dpi, ImageType.RGB)
                    val imgObj = JPEGFactory.createFromImage(outDoc, ensureRgb(rendered), quality)
                    val outPage = PDPage(PDRectangle(srcBox.width, srcBox.height))
                    outDoc.addPage(outPage)
                    PDPageContentStream(outDoc, outPage).use { cs ->
                        cs.drawImage(imgObj, 0f, 0f, srcBox.width, srcBox.height)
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
        val src = sourceFile(file)
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PdfFileNames.withSuffix(file.displayName, "_unlocked")
        val outFile = File(outDir, suggestedName)
        val inputBytes = src.length()
        val pages: Int

        onProgress(JobProgress(0.1f, JobStage.READING))
        try {
            loadDocument(src, workDir, password).use { doc ->
                if (!doc.isEncrypted) {
                    throw DrakduException.NotEncrypted()
                }
                pages = doc.numberOfPages
                doc.isAllSecurityToBeRemoved = true
                onProgress(JobProgress(0.7f, JobStage.WRITING))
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
        val src = sourceFile(file)
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PdfFileNames.withSuffix(file.displayName, "_locked")
        val outFile = File(outDir, suggestedName)
        val inputBytes = src.length()
        val pages: Int
        var tempPw = ""

        onProgress(JobProgress(0.1f, JobStage.READING))
        try {
            loadDocument(src, workDir, null).use { doc ->
                pages = doc.numberOfPages
                val chars = newPassword.copyBuffer()
                try {
                    tempPw = chars.concatToString()
                } finally {
                    chars.fill('\u0000')
                }
                val permissions = AccessPermission()
                val policy = StandardProtectionPolicy(tempPw, tempPw, permissions).apply {
                    encryptionKeyLength = 256
                }
                onProgress(JobProgress(0.7f, JobStage.WRITING))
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

    private fun decodeImageBounded(src: File, maxInitialEdgePx: Int, displayName: String): BufferedImage {
        try {
            ImageIO.createImageInputStream(src).use { stream ->
                if (stream == null) {
                    throw DrakduException.CorruptOrUnsupportedPdf("Unsupported image: $displayName")
                }
                val readers = ImageIO.getImageReaders(stream)
                if (!readers.hasNext()) {
                    throw DrakduException.CorruptOrUnsupportedPdf("Unsupported image: $displayName")
                }
                val reader = readers.next()
                try {
                    reader.input = stream
                    val w = reader.getWidth(0)
                    val h = reader.getHeight(0)
                    if (w <= 0 || h <= 0) {
                        throw DrakduException.CorruptOrUnsupportedPdf("Invalid image dimensions: $displayName")
                    }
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
                        ?: throw DrakduException.CorruptOrUnsupportedPdf("Unsupported image: $displayName")
                } finally {
                    reader.dispose()
                }
            }
        } catch (ex: DrakduException) {
            throw ex
        } catch (ex: IOException) {
            throw DrakduException.CorruptOrUnsupportedPdf("Corrupted or unreadable image: $displayName", ex)
        } catch (ex: IllegalArgumentException) {
            throw DrakduException.CorruptOrUnsupportedPdf("Unsupported image: $displayName", ex)
        } catch (ex: IndexOutOfBoundsException) {
            throw DrakduException.CorruptOrUnsupportedPdf("Corrupted image: $displayName", ex)
        }
    }

    private companion object {
        const val MAX_INPUT_PIXELS = 80_000_000L
    }

    private fun downscaleIfNeeded(image: BufferedImage, maxDimensionPx: Int): BufferedImage {
        val w = image.width
        val h = image.height
        val longest = max(w, h)
        if (longest <= maxDimensionPx || longest <= 0) return image
        val scale = maxDimensionPx.toDouble() / longest.toDouble()
        val targetW = (w * scale).roundToInt().coerceAtLeast(1)
        val targetH = (h * scale).roundToInt().coerceAtLeast(1)
        val resized = BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB)
        val g = resized.createGraphics()
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            g.drawImage(image, 0, 0, targetW, targetH, null)
        } finally {
            g.dispose()
        }
        return resized
    }

    private fun ensureRgb(image: BufferedImage): BufferedImage {
        if (image.type == BufferedImage.TYPE_INT_RGB) return image
        val rgb = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_RGB)
        val g = rgb.createGraphics()
        try {
            g.color = java.awt.Color.WHITE
            g.fillRect(0, 0, image.width, image.height)
            g.drawImage(image, 0, 0, null)
        } finally {
            g.dispose()
        }
        return rgb
    }

    override suspend fun renderPagePreview(
        file: PickedFile,
        pageIndex: Int,
        maxWidthPx: Int,
        workDir: String,
        password: PasswordChars?,
    ): ByteArray? = withContext(Dispatchers.IO) {
        val src = File(file.uriOrPath)
        if (!src.isFile) return@withContext null
        runCatching {
            loadDocument(src, workDir, password).use { doc ->
                if (pageIndex !in 0 until doc.numberOfPages) return@withContext null
                val renderer = PDFRenderer(doc)
                val dpi = if (maxWidthPx <= 320) 48f else 132f
                val img = downscaleIfNeeded(renderer.renderImageWithDPI(pageIndex, dpi, ImageType.RGB), maxWidthPx)
                val baos = java.io.ByteArrayOutputStream()
                javax.imageio.ImageIO.write(img, "png", baos)
                baos.toByteArray()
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
        val src = sourceFile(file)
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
            doc.isAllSecurityToBeRemoved = true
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
        val src = sourceFile(file)
        loadDocument(src, workDir, password).use { doc ->
            org.apache.pdfbox.text.PDFTextStripper().getText(doc).trim()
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
        val src = sourceFile(file)
        val outDir = File(outputDir).apply { mkdirs() }
        val dpi = when (tier) {
            DeviceTier.LITE -> 110f
            DeviceTier.BALANCED -> 150f
            DeviceTier.PRO -> 180f
        }
        val outputs = mutableListOf<PdfOutputFile>()
        val stem = file.displayName.substringBeforeLast('.').ifBlank { "page" }
        var totalOut = 0L
        loadDocument(src, workDir, password).use { doc ->
            val count = doc.numberOfPages.coerceAtMost(40)
            val renderer = PDFRenderer(doc)
            for (i in 0 until count) {
                currentCoroutineContext().ensureActive()
                val img = renderer.renderImageWithDPI(i, dpi, ImageType.RGB)
                val name = "${stem}_page_${i + 1}.png"
                val outFile = File(outDir, name)
                javax.imageio.ImageIO.write(img, "png", outFile)
                totalOut += outFile.length()
                outputs.add(PdfOutputFile(outFile.absolutePath, name, outFile.length(), 1))
                onProgress(JobProgress(0.15f + 0.8f * ((i + 1).toFloat() / max(count, 1)), JobStage.PROCESSING, i + 1, count))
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

        PDDocument(tempCacheFn(workDir)).use { doc ->
            images.forEachIndexed { idx, picked ->
                currentCoroutineContext().ensureActive()
                val src = sourceFile(picked)
                inputTotal += src.length()
                val decoded = decodeImageBounded(src, tier.maxSharpImageDimensionPx * 2, picked.displayName)
                val scaled = downscaleIfNeeded(decoded, tier.maxSharpImageDimensionPx)
                val rgb = ensureRgb(scaled)
                val imgObj = JPEGFactory.createFromImage(doc, rgb, 0.88f)

                val pageRect: PDRectangle
                val drawX: Float
                val drawY: Float
                val drawW: Float
                val drawH: Float
                if (fit == ImagePdfFit.ORIGINAL_SIZE) {
                    val ptW = rgb.width.toFloat().coerceAtLeast(1f)
                    val ptH = rgb.height.toFloat().coerceAtLeast(1f)
                    pageRect = PDRectangle(ptW, ptH)
                    drawX = 0f; drawY = 0f; drawW = ptW; drawH = ptH
                } else {
                    val a4 = PDRectangle.A4
                    val landscape = rgb.width > rgb.height
                    pageRect = if (landscape) PDRectangle(a4.height, a4.width) else a4
                    val margin = 24f
                    val availW = pageRect.width - margin * 2f
                    val availH = pageRect.height - margin * 2f
                    val scale = minOf(availW / rgb.width.toFloat(), availH / rgb.height.toFloat())
                    drawW = rgb.width * scale
                    drawH = rgb.height * scale
                    drawX = (pageRect.width - drawW) / 2f
                    drawY = (pageRect.height - drawH) / 2f
                }

                val page = PDPage(pageRect)
                doc.addPage(page)
                PDPageContentStream(doc, page).use { cs ->
                    cs.drawImage(imgObj, drawX, drawY, drawW, drawH)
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
            outputs = listOf(
                PdfOutputFile(outFile.absolutePath, suggestedName, outFile.length(), images.size),
            ),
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
        val src = sourceFile(file)
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PdfFileNames.withSuffix(file.displayName, "_organized")
        val outFile = File(outDir, suggestedName)

        loadDocument(src, workDir, password).use { srcDoc ->
            val maxIndex = srcDoc.numberOfPages - 1
            PDDocument(tempCacheFn(workDir)).use { outDoc ->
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
            outputs = listOf(
                PdfOutputFile(outFile.absolutePath, suggestedName, outFile.length(), edits.size),
            ),
            inputTotalBytes = src.length(),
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

        val bold = PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD)
        val regular = PDType1Font(Standard14Fonts.FontName.HELVETICA)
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

        PDDocument(tempCacheFn(workDir)).use { doc ->
            var page = PDPage(PDRectangle.A4)
            doc.addPage(page)
            var cs = PDPageContentStream(doc, page)
            var y = pageHeight - margin

            fun drawLine(text: String, font: PDType1Font, size: Float, r: Float, g: Float, b: Float, indent: Float = 0f, spaceAfter: Float = 4f) {
                if (y < margin + size + 16f) {
                    cs.close()
                    page = PDPage(PDRectangle.A4)
                    doc.addPage(page)
                    cs = PDPageContentStream(doc, page)
                    y = pageHeight - margin
                }
                cs.beginText()
                cs.setNonStrokingColor(r, g, b)
                cs.setFont(font, size)
                cs.newLineAtOffset(margin + indent, y)
                cs.showText(text)
                cs.endText()
                y -= size + spaceAfter
            }

            // Header bar accent
            cs.setNonStrokingColor(0.10f, 0.35f, 0.39f)
            cs.addRect(margin, y - 48f, contentWidth, 56f)
            cs.fill()
            cs.beginText()
            cs.setNonStrokingColor(0.96f, 0.99f, 0.99f)
            cs.setFont(bold, 18f)
            cs.newLineAtOffset(margin + 16f, y - 18f)
            cs.showText(safeAscii(content.title))
            cs.endText()
            cs.beginText()
            cs.setNonStrokingColor(0.84f, 0.93f, 0.95f)
            cs.setFont(regular, 10f)
            cs.newLineAtOffset(margin + 16f, y - 36f)
            cs.showText(safeAscii(content.subtitle))
            cs.endText()
            y -= 72f

            // Checklist section
            drawLine(safeAscii(content.checklistHeading).uppercase(), bold, 11f, 0.10f, 0.35f, 0.39f, spaceAfter = 6f)
            content.checklistLines.forEach { line ->
                wrapLine(line, regular, 10.5f, contentWidth - 10f).forEachIndexed { idx, wLine ->
                    drawLine(wLine, regular, 10.5f, 0.09f, 0.14f, 0.16f, indent = if (idx == 0) 6f else 18f, spaceAfter = 3.5f)
                }
            }
            y -= 10f

            // Reference sections
            content.referenceSections.forEach { section ->
                cs.setStrokingColor(0.83f, 0.88f, 0.90f)
                cs.setLineWidth(0.75f)
                cs.moveTo(margin, y + 4f)
                cs.lineTo(pageWidth - margin, y + 4f)
                cs.stroke()
                y -= 8f
                drawLine(safeAscii(section.heading).uppercase(), bold, 11f, 0.10f, 0.35f, 0.39f, spaceAfter = 5f)
                section.lines.forEach { rawLine ->
                    wrapLine(rawLine, regular, 10f, contentWidth - 8f).forEach { wLine ->
                        drawLine(wLine, regular, 10f, 0.12f, 0.19f, 0.21f, indent = 4f, spaceAfter = 3f)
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
        val src = sourceFile(file)
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PdfFileNames.withSuffix(file.displayName, "_watermarked")
        val outFile = File(outDir, suggestedName)
        val font = PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD)
        val fontSize = options.fontSize.coerceIn(14f, 120f)
        val opacity = options.opacity.coerceIn(0.05f, 0.85f)
        val angleRad = Math.toRadians(options.angleDegrees.coerceIn(-85f, 85f).toDouble())

        loadDocument(src, workDir, password).use { doc ->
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
                inputTotalBytes = src.length(),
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
        val src = sourceFile(file)
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PdfFileNames.withSuffix(file.displayName, "_numbered")
        val outFile = File(outDir, suggestedName)
        val font = PDType1Font(Standard14Fonts.FontName.HELVETICA)
        val fontSize = options.fontSize.coerceIn(7f, 20f)

        loadDocument(src, workDir, password).use { doc ->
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
                inputTotalBytes = src.length(),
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

        val src = sourceFile(file)
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PdfFileNames.withSuffix(file.displayName, "_redacted")
        val outFile = File(outDir, suggestedName)

        loadDocument(src, workDir, password).use { srcDoc ->
            val renderer = PDFRenderer(srcDoc)
            val total = srcDoc.numberOfPages
            val inRangeByPage = validByPage.filterKeys { it in 0 until total }
            if (inRangeByPage.isEmpty()) {
                throw DrakduException.InvalidPageRange("No redaction boxes match pages 1-$total")
            }
            PDDocument(tempCacheFn(workDir)).use { outDoc ->
                for (i in 0 until total) {
                    currentCoroutineContext().ensureActive()
                    val rects = inRangeByPage[i]
                    if (rects.isNullOrEmpty()) {
                        outDoc.importPage(srcDoc.getPage(i))
                    } else {
                        // Flatten redacted page to pixels so underlying vector text & images cannot be copied/recovered.
                        val dpi = tier.maxRenderDpi.coerceIn(130, 220).toFloat()
                        val img = renderer.renderImageWithDPI(i, dpi, ImageType.RGB)
                        val g = img.createGraphics()
                        try {
                            g.color = Color.BLACK
                            rects.forEach { r ->
                                val l = r.leftFraction.coerceIn(0f, 1f)
                                val t = r.topFraction.coerceIn(0f, 1f)
                                val ri = r.rightFraction.coerceIn(0f, 1f)
                                val b = r.bottomFraction.coerceIn(0f, 1f)
                                val x = (l * img.width).roundToInt()
                                val y = (t * img.height).roundToInt()
                                val w = ((ri - l) * img.width).roundToInt().coerceAtLeast(1)
                                val h = ((b - t) * img.height).roundToInt().coerceAtLeast(1)
                                g.fillRect(x, y, w, h)
                            }
                        } finally {
                            g.dispose()
                        }
                        val srcPage = srcDoc.getPage(i)
                        val box = srcPage.cropBox ?: srcPage.mediaBox
                        val rot = srcPage.rotation % 180 != 0
                        val outBox = if (rot) PDRectangle(box.height, box.width) else PDRectangle(box.width, box.height)
                        val newPage = PDPage(outBox)
                        outDoc.addPage(newPage)
                        val pdfImg = JPEGFactory.createFromImage(outDoc, img, 0.90f)
                        PDPageContentStream(outDoc, newPage).use { cs ->
                            cs.drawImage(pdfImg, 0f, 0f, outBox.width, outBox.height)
                        }
                    }
                    onProgress(JobProgress(0.1f + 0.8f * ((i + 1).toFloat() / total), JobStage.PROCESSING, i + 1, total))
                }
                stripMetadata(outDoc)
                onProgress(JobProgress(0.94f, JobStage.WRITING))
                outDoc.save(outFile)
            }
            onProgress(JobProgress(1f, JobStage.CLEANING_UP))
            PdfOperationResult(
                jobId = jobId,
                toolId = "redact",
                outputs = listOf(PdfOutputFile(outFile.absolutePath, suggestedName, outFile.length(), total)),
                inputTotalBytes = src.length(),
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
        val src = sourceFile(file)
        val outDir = File(outputDir).apply { mkdirs() }
        val suggestedName = PdfFileNames.withSuffix(file.displayName, "_from_docx")
        val outFile = File(outDir, suggestedName)
        onProgress(JobProgress(0.15f, JobStage.PREPARING))

        val blocks = parseDocxSafely(src)
        if (blocks.isEmpty()) throw DrakduException.CorruptOrUnsupportedPdf("No readable text found in .docx")
        onProgress(JobProgress(0.4f, JobStage.PROCESSING))

        val bold = PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD)
        val regular = PDType1Font(Standard14Fonts.FontName.HELVETICA)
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

        PDDocument(tempCacheFn(workDir)).use { doc ->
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
                inputTotalBytes = src.length(),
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
            runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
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
