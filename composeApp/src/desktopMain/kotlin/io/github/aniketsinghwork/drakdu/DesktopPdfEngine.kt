package io.github.aniketsinghwork.drakdu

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
import org.apache.pdfbox.pdmodel.graphics.form.PDFormXObject
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject
import org.apache.pdfbox.rendering.ImageType
import org.apache.pdfbox.rendering.PDFRenderer
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import java.io.IOException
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
}
