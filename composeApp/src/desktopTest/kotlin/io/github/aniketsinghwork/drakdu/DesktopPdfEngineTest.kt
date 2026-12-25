package io.github.aniketsinghwork.drakdu

import io.github.aniketsinghwork.drakdu.core.CompressMode
import io.github.aniketsinghwork.drakdu.core.CompressOptions
import io.github.aniketsinghwork.drakdu.core.DeviceTier
import io.github.aniketsinghwork.drakdu.core.DrakduException
import io.github.aniketsinghwork.drakdu.core.EmergencyCardContent
import io.github.aniketsinghwork.drakdu.core.EmergencyCardSection
import io.github.aniketsinghwork.drakdu.core.ImagePdfFit
import io.github.aniketsinghwork.drakdu.core.PageEdit
import io.github.aniketsinghwork.drakdu.core.PageNumberFormat
import io.github.aniketsinghwork.drakdu.core.PageNumberOptions
import io.github.aniketsinghwork.drakdu.core.PageNumberPosition
import io.github.aniketsinghwork.drakdu.core.PasswordChars
import io.github.aniketsinghwork.drakdu.core.PickedFile
import io.github.aniketsinghwork.drakdu.core.RedactionRect
import io.github.aniketsinghwork.drakdu.core.SharpCompressPreset
import io.github.aniketsinghwork.drakdu.core.SplitMode
import io.github.aniketsinghwork.drakdu.core.SplitOptions
import io.github.aniketsinghwork.drakdu.core.WatermarkOptions
import kotlinx.coroutines.test.runTest
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.font.Standard14Fonts
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory
import org.apache.pdfbox.text.PDFTextStripper
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import java.nio.file.Files
import java.util.Random
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopPdfEngineTest {
    private lateinit var tempRoot: File
    private lateinit var scratch: FileScratchStorage
    private val engine = DesktopPdfEngine()

    @BeforeTest
    fun setup() {
        tempRoot = Files.createTempDirectory("drakdu-pdf-test").toFile()
        scratch = FileScratchStorage(File(tempRoot, "scratch"))
    }

    @AfterTest
    fun cleanup() {
        tempRoot.deleteRecursively()
    }

    private fun createTextPdf(name: String, texts: List<String>): PickedFile {
        val file = File(tempRoot, name)
        PDDocument().use { doc ->
            val font = PDType1Font(Standard14Fonts.FontName.HELVETICA)
            texts.forEach { text ->
                val page = PDPage(PDRectangle.A4)
                doc.addPage(page)
                PDPageContentStream(doc, page).use { cs ->
                    cs.beginText()
                    cs.setFont(font, 14f)
                    cs.newLineAtOffset(50f, 750f)
                    cs.showText(text)
                    cs.endText()
                }
            }
            doc.save(file)
        }
        return PickedFile(name, name, file.length(), file.absolutePath)
    }

    private fun createPhotoAndTextPdf(name: String): PickedFile {
        val file = File(tempRoot, name)
        val rng = Random(42L)
        val img = BufferedImage(1200, 900, BufferedImage.TYPE_INT_RGB)
        for (y in 0 until img.height) {
            for (x in 0 until img.width) {
                val r = (x * 255 / img.width + rng.nextInt(45)) and 0xFF
                val g = (y * 255 / img.height + rng.nextInt(45)) and 0xFF
                val b = ((x + y) * 127 / (img.width + img.height) + rng.nextInt(45)) and 0xFF
                img.setRGB(x, y, Color(r, g, b).rgb)
            }
        }
        PDDocument().use { doc ->
            val font = PDType1Font(Standard14Fonts.FontName.HELVETICA)
            val page = PDPage(PDRectangle.A4)
            doc.addPage(page)
            val pdImg = LosslessFactory.createFromImage(doc, img)
            PDPageContentStream(doc, page).use { cs ->
                cs.drawImage(pdImg, 50f, 250f, 400f, 300f)
                cs.beginText()
                cs.setFont(font, 14f)
                cs.newLineAtOffset(50f, 750f)
                cs.showText("Vector text stays crisp")
                cs.endText()
            }
            doc.save(file)
        }
        return PickedFile(name, name, file.length(), file.absolutePath)
    }

    @Test
    fun mergeAndSplitRoundTrip() = runTest {
        val pdfA = createTextPdf("a.pdf", listOf("Alpha 1", "Alpha 2"))
        val pdfB = createTextPdf("b.pdf", listOf("Beta 1"))
        val work = scratch.createWorkDir("ms1")
        val out = scratch.createOutputDir("ms1")

        val merged = engine.merge(listOf(pdfA, pdfB), "ms1", work, out, DeviceTier.BALANCED) {}
        assertEquals(1, merged.outputs.size)
        assertEquals(3, merged.outputs.first().pageCount)

        val mergedPicked = PickedFile(
            "merged",
            merged.outputs.first().suggestedName,
            merged.outputs.first().sizeBytes,
            merged.outputs.first().stagingPath,
        )

        val splitEvery = engine.split(
            mergedPicked,
            SplitOptions(SplitMode.EVERY_PAGE, ""),
            "sp1",
            scratch.createWorkDir("sp1"),
            scratch.createOutputDir("sp1"),
        ) {}
        assertEquals(3, splitEvery.outputs.size)

        val splitExtract = engine.split(
            mergedPicked,
            SplitOptions(SplitMode.EXTRACT_SINGLE_PDF, "1, 3"),
            "sp2",
            scratch.createWorkDir("sp2"),
            scratch.createOutputDir("sp2"),
        ) {}
        assertEquals(1, splitExtract.outputs.size)
        assertEquals(2, splitExtract.outputs.first().pageCount)

        Loader.loadPDF(File(splitExtract.outputs.first().stagingPath)).use { doc ->
            val text = PDFTextStripper().getText(doc)
            assertTrue(text.contains("Alpha 1"))
            assertTrue(text.contains("Beta 1"))
            assertFalse(text.contains("Alpha 2"))
        }
    }

    @Test
    fun compressKeepTextSharpShrinksPhotoAndPreservesText() = runTest {
        val heavy = createPhotoAndTextPdf("photo.pdf")
        val result = engine.compress(
            heavy,
            CompressOptions(CompressMode.KEEP_TEXT_SHARP, SharpCompressPreset.BALANCED),
            "c1",
            scratch.createWorkDir("c1"),
            scratch.createOutputDir("c1"),
            DeviceTier.BALANCED,
        ) {}
        val outFile = File(result.outputs.single().stagingPath)
        assertTrue(outFile.length() < heavy.sizeBytes, "Expected compressed PDF to be smaller")
        Loader.loadPDF(outFile).use { doc ->
            val text = PDFTextStripper().getText(doc)
            assertTrue(text.contains("Vector text stays crisp"))
        }
    }

    @Test
    fun compressScannedCopyWithTargetKbRunsCleanly() = runTest {
        val heavy = createPhotoAndTextPdf("scan.pdf")
        val result = engine.compress(
            heavy,
            CompressOptions(CompressMode.SMALLER_SCANNED_COPY, targetSizeKb = 150),
            "c2",
            scratch.createWorkDir("c2"),
            scratch.createOutputDir("c2"),
            DeviceTier.BALANCED,
        ) {}
        val outFile = File(result.outputs.single().stagingPath)
        assertTrue(outFile.exists() && outFile.length() > 0L)
        assertTrue(outFile.length() < heavy.sizeBytes)
        assertEquals(true, result.hitTarget)
    }

    @Test
    fun lockInspectWrongPasswordAndUnlockAes256AndWipePassword() = runTest {
        val plain = createTextPdf("secret.pdf", listOf("Private line"))
        val lockPw = PasswordChars.from("calm-pass-123")
        val lockedResult = engine.lock(
            plain,
            lockPw,
            "l1",
            scratch.createWorkDir("l1"),
            scratch.createOutputDir("l1"),
        ) {}
        // PasswordChars buffer must be wiped after lock.
        assertTrue(lockPw.copyBuffer().all { it == '\u0000' })

        val lockedFile = PickedFile(
            "locked",
            lockedResult.outputs.single().suggestedName,
            lockedResult.outputs.single().sizeBytes,
            lockedResult.outputs.single().stagingPath,
        )
        val info = engine.inspect(lockedFile, scratch.createWorkDir("ins"))
        assertTrue(info.isEncrypted)

        val wrongPw = PasswordChars.from("wrong-pass")
        assertFailsWith<DrakduException.WrongPassword> {
            engine.unlock(
                lockedFile,
                wrongPw,
                "u1",
                scratch.createWorkDir("u1"),
                scratch.createOutputDir("u1"),
            ) {}
        }
        assertTrue(wrongPw.copyBuffer().all { it == '\u0000' })

        val rightPw = PasswordChars.from("calm-pass-123")
        val unlocked = engine.unlock(
            lockedFile,
            rightPw,
            "u2",
            scratch.createWorkDir("u2"),
            scratch.createOutputDir("u2"),
        ) {}
        assertTrue(rightPw.copyBuffer().all { it == '\u0000' })

        Loader.loadPDF(File(unlocked.outputs.single().stagingPath)).use { doc ->
            assertFalse(doc.isEncrypted)
            assertTrue(PDFTextStripper().getText(doc).contains("Private line"))
        }
    }

    @Test
    fun imagesToPdfCreatesMultiPageDocument() = runTest {
        val pngFile = File(tempRoot, "shot1.png")
        val jpgFile = File(tempRoot, "shot2.jpg")
        val img1 = BufferedImage(400, 600, BufferedImage.TYPE_INT_RGB).apply {
            createGraphics().run { color = Color(30, 90, 100); fillRect(0, 0, 400, 600); dispose() }
        }
        val img2 = BufferedImage(600, 400, BufferedImage.TYPE_INT_RGB).apply {
            createGraphics().run { color = Color(180, 210, 220); fillRect(0, 0, 600, 400); dispose() }
        }
        javax.imageio.ImageIO.write(img1, "png", pngFile)
        javax.imageio.ImageIO.write(img2, "jpg", jpgFile)

        val res = engine.imagesToPdf(
            listOf(
                PickedFile("i1", pngFile.name, pngFile.length(), pngFile.absolutePath),
                PickedFile("i2", jpgFile.name, jpgFile.length(), jpgFile.absolutePath),
            ),
            ImagePdfFit.FIT_A4,
            "imgpdf1",
            scratch.createWorkDir("imgpdf1"),
            scratch.createOutputDir("imgpdf1"),
            DeviceTier.BALANCED,
        ) {}
        assertEquals(2, res.outputs.single().pageCount)
        Loader.loadPDF(File(res.outputs.single().stagingPath)).use { doc ->
            assertEquals(2, doc.numberOfPages)
        }
    }

    @Test
    fun organizePagesReordersRotatesAndDeletesIndividually() = runTest {
        val src = createTextPdf("org.pdf", listOf("Page One", "Page Two", "Page Three"))
        val res = engine.organizePages(
            src,
            listOf(
                PageEdit(sourceIndex = 2, rotationDeltaDegrees = 0),
                PageEdit(sourceIndex = 0, rotationDeltaDegrees = 90),
            ),
            "org1",
            scratch.createWorkDir("org1"),
            scratch.createOutputDir("org1"),
        ) {}
        assertEquals(2, res.outputs.single().pageCount)
        Loader.loadPDF(File(res.outputs.single().stagingPath)).use { doc ->
            assertEquals(2, doc.numberOfPages)
            assertEquals(0, doc.getPage(0).rotation)
            assertEquals(90, doc.getPage(1).rotation)
            // PDFTextStripper may split characters across lines on a 90-degree rotated page.
            val page1Text = PDFTextStripper().apply { startPage = 1; endPage = 1 }
                .getText(doc).replace("\r", "").replace("\n", "").trim()
            val page2Text = PDFTextStripper().apply { startPage = 2; endPage = 2 }
                .getText(doc).replace("\r", "").replace("\n", "").trim()
            assertEquals("Page Three", page1Text)
            assertEquals("Page One", page2Text)
        }
    }

    @Test
    fun createEmergencyCardPdfProducesReadableDocument() = runTest {
        val card = EmergencyCardContent(
            title = "Drakdu Emergency Reference Card",
            subtitle = "Offline quick reference",
            checklistHeading = "Readiness Checklist",
            checklistLines = listOf("[x] Drinking water", "[ ] Flashlight"),
            referenceSections = listOf(
                EmergencyCardSection("Morse SOS", listOf("SOS: ... --- ...")),
            ),
        )
        val res = engine.createEmergencyCardPdf(
            card,
            "card1",
            scratch.createWorkDir("card1"),
            scratch.createOutputDir("card1"),
        ) {}
        Loader.loadPDF(File(res.outputs.single().stagingPath)).use { doc ->
            val txt = PDFTextStripper().getText(doc)
            assertTrue(txt.contains("Emergency Reference Card"))
            assertTrue(txt.contains("Drinking water"))
            assertTrue(txt.contains("... --- ..."))
        }
    }

    @Test
    fun watermarkAndPageNumbersPreserveContent() = runTest {
        val src = createTextPdf("wm_src.pdf", listOf("Cover page", "Body text"))
        val wm = engine.watermark(
            src,
            WatermarkOptions(text = "DRAFT", opacity = 0.25f, pageRangeText = "2"),
            "wm1",
            scratch.createWorkDir("wm1"),
            scratch.createOutputDir("wm1"),
        ) {}
        Loader.loadPDF(File(wm.outputs.single().stagingPath)).use { doc ->
            val p1 = PDFTextStripper().apply { startPage = 1; endPage = 1 }.getText(doc)
            val p2 = PDFTextStripper().apply { startPage = 2; endPage = 2 }.getText(doc)
            assertTrue(p1.contains("Cover page") && !p1.contains("DRAFT"))
            assertTrue(p2.contains("Body text") && p2.contains("DRAFT"))
        }

        val numbered = engine.addPageNumbers(
            src,
            PageNumberOptions(
                position = PageNumberPosition.BOTTOM_CENTER,
                format = PageNumberFormat.PAGE_X_OF_N,
                skipFirstPage = true,
            ),
            "num1",
            scratch.createWorkDir("num1"),
            scratch.createOutputDir("num1"),
        ) {}
        Loader.loadPDF(File(numbered.outputs.single().stagingPath)).use { doc ->
            val p1 = PDFTextStripper().apply { startPage = 1; endPage = 1 }.getText(doc)
            val p2 = PDFTextStripper().apply { startPage = 2; endPage = 2 }.getText(doc)
            assertFalse(p1.contains("Page 1 of 2"))
            assertTrue(p2.contains("Page 2 of 2"))
        }
    }

    @Test
    fun redactPagesFlattensAndRemovesUnderlyingText() = runTest {
        val src = createTextPdf("sensitive.pdf", listOf("CONFIDENTIAL SSN 123-45-6789", "Safe page"))
        val res = engine.redactPages(
            src,
            listOf(RedactionRect(pageIndex = 0, leftFraction = 0.0f, topFraction = 0.0f, rightFraction = 1.0f, bottomFraction = 0.25f)),
            "red1",
            scratch.createWorkDir("red1"),
            scratch.createOutputDir("red1"),
            DeviceTier.BALANCED,
        ) {}
        Loader.loadPDF(File(res.outputs.single().stagingPath)).use { doc ->
            assertEquals(2, doc.numberOfPages)
            val p1 = PDFTextStripper().apply { startPage = 1; endPage = 1 }.getText(doc)
            val p2 = PDFTextStripper().apply { startPage = 2; endPage = 2 }.getText(doc)
            // Flattened page must no longer contain selectable/copyable secret text.
            assertFalse(p1.contains("CONFIDENTIAL"), "Expected redacted page text to be destroyed, got: [$p1]")
            assertFalse(p1.contains("123-45-6789"))
            assertTrue(p2.contains("Safe page"))
        }
    }

    @Test
    fun convertDocxToPdfReadsHeadingsBulletsAndTable() = runTest {
        val docx = File(tempRoot, "sample.docx")
        val docXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                <w:p><w:pPr><w:pStyle w:val="Heading1"/></w:pPr><w:r><w:t>Project Brief</w:t></w:r></w:p>
                <w:p><w:pPr><w:numPr/></w:pPr><w:r><w:t>Offline ready</w:t></w:r></w:p>
                <w:tbl><w:tr>
                  <w:tc><w:p><w:r><w:t>Item</w:t></w:r></w:p></w:tc>
                  <w:tc><w:p><w:r><w:t>Status</w:t></w:r></w:p></w:tc>
                </w:tr></w:tbl>
              </w:body>
            </w:document>
        """.trimIndent()
        ZipOutputStream(docx.outputStream()).use { zos ->
            zos.putNextEntry(ZipEntry("word/document.xml"))
            zos.write(docXml.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }

        val res = engine.convertDocxToPdf(
            PickedFile("d1", docx.name, docx.length(), docx.absolutePath),
            "docx1",
            scratch.createWorkDir("docx1"),
            scratch.createOutputDir("docx1"),
        ) {}
        Loader.loadPDF(File(res.outputs.single().stagingPath)).use { doc ->
            val txt = PDFTextStripper().getText(doc)
            assertTrue(txt.contains("Project Brief"))
            assertTrue(txt.contains("Offline ready"))
            assertTrue(txt.contains("Item") && txt.contains("Status"))
        }
    }

    @Test
    fun convertDocxToPdfRejectsInvalidArchive() = runTest {
        val fake = File(tempRoot, "fake.docx")
        ZipOutputStream(fake.outputStream()).use { zos ->
            zos.putNextEntry(ZipEntry("not_docx.txt"))
            zos.write("hello".toByteArray())
            zos.closeEntry()
        }
        assertFailsWith<DrakduException.CorruptOrUnsupportedPdf> {
            engine.convertDocxToPdf(
                PickedFile("d2", fake.name, fake.length(), fake.absolutePath),
                "docx2",
                scratch.createWorkDir("docx2"),
                scratch.createOutputDir("docx2"),
            ) {}
        }
    }

    @Test
    fun rotateUpdatesAllPageRotations() = runTest {
        val src = createTextPdf("rot_src.pdf", listOf("First page", "Second page"))
        val res = engine.rotate(
            file = src,
            degrees = 90,
            jobId = "rot1",
            workDir = scratch.createWorkDir("rot1"),
            outputDir = scratch.createOutputDir("rot1"),
        ) {}
        Loader.loadPDF(File(res.outputs.single().stagingPath)).use { doc ->
            assertEquals(2, doc.numberOfPages)
            assertEquals(90, doc.getPage(0).rotation)
            assertEquals(90, doc.getPage(1).rotation)
        }
    }

    @Test
    fun extractTextReturnsAllPagesText() = runTest {
        val src = createTextPdf("text_src.pdf", listOf("Alpha line", "Beta line"))
        val extracted = engine.extractText(
            file = src,
            workDir = scratch.createWorkDir("txt1"),
        )
        assertTrue(extracted.contains("Alpha line"), "Missing page 1 text: [$extracted]")
        assertTrue(extracted.contains("Beta line"), "Missing page 2 text: [$extracted]")
    }

    @Test
    fun exportImagesRendersOnePngPerPage() = runTest {
        val src = createTextPdf("img_export_src.pdf", listOf("Slide One", "Slide Two"))
        val res = engine.exportImages(
            file = src,
            jobId = "imgexp1",
            workDir = scratch.createWorkDir("imgexp1"),
            outputDir = scratch.createOutputDir("imgexp1"),
            tier = DeviceTier.LITE,
        ) {}
        assertEquals(2, res.outputs.size)
        res.outputs.forEach { out ->
            val file = File(out.stagingPath)
            assertTrue(file.isFile && file.length() > 100L, "Expected non-empty exported PNG: ${out.suggestedName}")
            val header = file.inputStream().use { it.readNBytes(4) }
            val isPng = header.size == 4 &&
                (header[0].toInt() and 0xFF) == 0x89 &&
                header[1] == 0x50.toByte() &&
                header[2] == 0x4E.toByte() &&
                header[3] == 0x47.toByte()
            assertTrue(isPng, "Expected PNG signature for ${out.suggestedName}")
            val img = ImageIO.read(file)
            assertTrue(img != null && img.width > 0 && img.height > 0, "Expected readable PNG dimensions")
        }
    }

    @Test
    fun redactPagesRejectsOutOfRangePages() = runTest {
        val src = createTextPdf("short_sensitive.pdf", listOf("Secret line", "Page two"))
        assertFailsWith<DrakduException.InvalidPageRange> {
            engine.redactPages(
                src,
                listOf(RedactionRect(pageIndex = 98, leftFraction = 0.1f, topFraction = 0.1f, rightFraction = 0.9f, bottomFraction = 0.3f)),
                "red_oob",
                scratch.createWorkDir("red_oob"),
                scratch.createOutputDir("red_oob"),
                DeviceTier.BALANCED,
            ) {}
        }
    }

    @Test
    fun imagesToPdfRejectsCorruptFileWithDisplayName() = runTest {
        val fake = File(tempRoot, "internal_tmp_123.bin")
        fake.writeBytes(byteArrayOf(0x01, 0x02, 0x03, 0x04))
        val ex = assertFailsWith<DrakduException.CorruptOrUnsupportedPdf> {
            engine.imagesToPdf(
                listOf(PickedFile("img1", "bad_scan.png", fake.length(), fake.absolutePath)),
                ImagePdfFit.FIT_A4,
                "img_bad",
                scratch.createWorkDir("img_bad"),
                scratch.createOutputDir("img_bad"),
                DeviceTier.BALANCED,
            ) {}
        }
        assertTrue(ex.message?.contains("bad_scan.png") == true, "Expected displayName in error, got: ${ex.message}")
    }
}
