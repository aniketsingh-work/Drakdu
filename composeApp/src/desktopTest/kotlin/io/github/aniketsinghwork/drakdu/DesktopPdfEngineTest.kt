package io.github.aniketsinghwork.drakdu

import io.github.aniketsinghwork.drakdu.core.CompressMode
import io.github.aniketsinghwork.drakdu.core.CompressOptions
import io.github.aniketsinghwork.drakdu.core.DeviceTier
import io.github.aniketsinghwork.drakdu.core.DrakduException
import io.github.aniketsinghwork.drakdu.core.PasswordChars
import io.github.aniketsinghwork.drakdu.core.PickedFile
import io.github.aniketsinghwork.drakdu.core.SharpCompressPreset
import io.github.aniketsinghwork.drakdu.core.SplitMode
import io.github.aniketsinghwork.drakdu.core.SplitOptions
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
}
