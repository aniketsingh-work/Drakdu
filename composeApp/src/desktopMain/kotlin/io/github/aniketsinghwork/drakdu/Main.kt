package io.github.aniketsinghwork.drakdu

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Dimension
import java.awt.GradientPaint
import java.awt.RenderingHints
import java.awt.datatransfer.DataFlavor
import java.awt.dnd.DnDConstants
import java.awt.dnd.DropTarget
import java.awt.dnd.DropTargetAdapter
import java.awt.dnd.DropTargetDropEvent
import java.awt.geom.GeneralPath
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.File

private fun renderDrakduWindowIcon(): BufferedImage {
    val size = 128
    val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
    val g = img.createGraphics()
    try {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.paint = GradientPaint(0f, 0f, Color(0x1F, 0x66, 0x71), size.toFloat(), size.toFloat(), Color(0x13, 0x41, 0x49))
        g.fill(RoundRectangle2D.Float(6f, 6f, size - 12f, size - 12f, 38f, 38f))

        // Back card layer
        g.color = Color(0xDC, 0xEE, 0xF2, 0x66)
        g.fill(RoundRectangle2D.Float(30f, 36f, 52f, 62f, 12f, 12f))

        // Front folded document
        val page = GeneralPath().apply {
            moveTo(46f, 26f)
            lineTo(78f, 26f)
            lineTo(98f, 46f)
            lineTo(98f, 92f)
            quadTo(98f, 102f, 88f, 102f)
            lineTo(46f, 102f)
            quadTo(36f, 102f, 36f, 92f)
            lineTo(36f, 36f)
            quadTo(36f, 26f, 46f, 26f)
            closePath()
        }
        g.color = Color(0xF3, 0xFA, 0xFB)
        g.fill(page)

        g.stroke = BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.color = Color(0x1A, 0x5A, 0x64)
        g.drawLine(49, 64, 83, 64)
        g.color = Color(0x6B, 0xA6, 0xAE)
        g.drawLine(49, 80, 72, 80)
    } finally {
        g.dispose()
    }
    return img
}

fun main(args: Array<String>) {
    val bridge = DesktopPlatformBridge(initialFiles = args.map { File(it) })
    bridge.scratchStorage.sweepOrphans()

    application {
        val windowIcon = remember { BitmapPainter(renderDrakduWindowIcon().toComposeImageBitmap()) }
        Window(
            onCloseRequest = {
                bridge.scratchStorage.clearAll()
                exitApplication()
            },
            title = "Drakdu",
            icon = windowIcon,
            state = rememberWindowState(
                width = 960.dp,
                height = 760.dp,
                position = WindowPosition.Aligned(Alignment.Center),
            ),
            onPreviewKeyEvent = { event ->
                if (event.type == KeyEventType.KeyDown &&
                    event.key == Key.K &&
                    (event.isCtrlPressed || event.isMetaPressed)
                ) {
                    bridge.triggerGlobalSearch()
                    true
                } else {
                    false
                }
            },
        ) {
            DisposableEffect(window) {
                bridge.ownerFrame = window
                window.minimumSize = Dimension(420, 620)
                val dropTarget = DropTarget(
                    window,
                    object : DropTargetAdapter() {
                        override fun drop(dtde: DropTargetDropEvent) {
                            runCatching {
                                if (dtde.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                                    dtde.acceptDrop(DnDConstants.ACTION_COPY)
                                    @Suppress("UNCHECKED_CAST")
                                    val files = dtde.transferable.getTransferData(DataFlavor.javaFileListFlavor) as? List<File>
                                    if (files != null) {
                                        bridge.submitDroppedFiles(files)
                                    }
                                    dtde.dropComplete(true)
                                } else {
                                    dtde.rejectDrop()
                                }
                            }.onFailure {
                                runCatching { dtde.dropComplete(false) }
                            }
                        }
                    },
                )
                onDispose {
                    dropTarget.isActive = false
                    bridge.ownerFrame = null
                }
            }
            DrakduApp(bridge)
        }
    }
}
