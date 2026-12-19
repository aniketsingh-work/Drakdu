package io.github.aniketsinghwork.drakdu

import io.github.aniketsinghwork.drakdu.core.DeviceTier
import io.github.aniketsinghwork.drakdu.core.DrakduException
import io.github.aniketsinghwork.drakdu.core.PhotoCompressOptions
import io.github.aniketsinghwork.drakdu.core.PhotoOutputFormat
import io.github.aniketsinghwork.drakdu.core.PhotoResizePreset
import io.github.aniketsinghwork.drakdu.core.PickedFile
import kotlinx.coroutines.test.runTest
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import java.nio.file.Files
import java.util.Random
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DesktopPhotoEngineTest {
    private lateinit var tempRoot: File
    private lateinit var scratch: FileScratchStorage
    private val engine = DesktopPhotoEngine()

    @BeforeTest
    fun setup() {
        tempRoot = Files.createTempDirectory("drakdu-photo-test").toFile()
        scratch = FileScratchStorage(File(tempRoot, "scratch"))
    }

    @AfterTest
    fun cleanup() {
        tempRoot.deleteRecursively()
    }

    private fun createNoisyJpeg(name: String, w: Int, h: Int): PickedFile {
        val file = File(tempRoot, name)
        val rng = Random(99L)
        val img = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
        for (y in 0 until h) {
            for (x in 0 until w) {
                img.setRGB(x, y, Color(rng.nextInt(256), rng.nextInt(256), rng.nextInt(256)).rgb)
            }
        }
        ImageIO.write(img, "jpg", file)
        return PickedFile(name, name, file.length(), file.absolutePath)
    }

    @Test
    fun compressPhotoTargetsExactKbAndProducesValidJpeg() = runTest {
        val src = createNoisyJpeg("large_scan.jpg", 1200, 900)
        val res = engine.compressPhoto(
            src,
            PhotoCompressOptions(
                format = PhotoOutputFormat.JPEG,
                resizePreset = PhotoResizePreset.MAX_1600,
                targetSizeKb = 45,
                stripExif = true,
            ),
            jobId = "p1",
            workDir = scratch.createWorkDir("p1"),
            outputDir = scratch.createOutputDir("p1"),
            tier = DeviceTier.BALANCED,
        ) {}
        val out = File(res.outputs.single().stagingPath)
        assertTrue(out.isFile && out.length() > 0L)
        assertTrue(out.length() <= 45L * 1024L, "Expected <= 45 KB, got ${out.length()} bytes")
        val decoded = ImageIO.read(out)
        assertTrue(decoded != null && decoded.width > 0 && decoded.height > 0)
    }

    @Test
    fun passportPresetOutputsExact35x45PixelDimensions() = runTest {
        val src = createNoisyJpeg("portrait.jpg", 900, 900)
        val res = engine.compressPhoto(
            src,
            PhotoCompressOptions(
                format = PhotoOutputFormat.JPEG,
                resizePreset = PhotoResizePreset.PASSPORT_35X45,
            ),
            jobId = "p2",
            workDir = scratch.createWorkDir("p2"),
            outputDir = scratch.createOutputDir("p2"),
            tier = DeviceTier.PRO,
        ) {}
        val decoded = ImageIO.read(File(res.outputs.single().stagingPath))
        assertEquals(413, decoded.width)
        assertEquals(531, decoded.height)
    }

    @Test
    fun rejectsCorruptImageFile() = runTest {
        val bad = File(tempRoot, "corrupt.jpg").apply { writeBytes(byteArrayOf(1, 2, 3, 4, 5)) }
        assertFailsWith<DrakduException.CorruptOrUnsupportedPdf> {
            engine.compressPhoto(
                PickedFile("b", bad.name, bad.length(), bad.absolutePath),
                PhotoCompressOptions(),
                jobId = "p3",
                workDir = scratch.createWorkDir("p3"),
                outputDir = scratch.createOutputDir("p3"),
                tier = DeviceTier.LITE,
            ) {}
        }
    }
}
