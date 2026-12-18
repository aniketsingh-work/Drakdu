package io.github.aniketsinghwork.drakdu.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme

/**
 * Refined 24dp Lucide-proportioned rounded vector icons (uniform 1.8 stroke, round caps/joins).
 */
object CalmIcons {
    private val paint = SolidColor(Color.Black)

    private fun icon(
        name: String,
        autoMirror: Boolean = false,
        builder: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror,
    ).apply(builder).build()

    private fun ImageVector.Builder.strokePath(
        width: Float = 1.85f,
        pathData: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit,
    ) {
        path(
            stroke = paint,
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = pathData,
        )
    }

    val Back: ImageVector by lazy {
        icon("Back", autoMirror = true) {
            strokePath {
                moveTo(15f, 18f)
                lineTo(9f, 12f)
                lineTo(15f, 6f)
            }
        }
    }

    val ArrowRight: ImageVector by lazy {
        icon("ArrowRight", autoMirror = true) {
            strokePath {
                moveTo(5f, 12f)
                lineTo(19f, 12f)
                moveTo(13f, 6f)
                lineTo(19f, 12f)
                lineTo(13f, 18f)
            }
        }
    }

    val ChevronForward: ImageVector by lazy {
        icon("ChevronForward", autoMirror = true) {
            strokePath {
                moveTo(9f, 18f)
                lineTo(15f, 12f)
                lineTo(9f, 6f)
            }
        }
    }

    // Proper rounded gear contour (sliders style is ultra-clean & calm in modern utilities)
    val Settings: ImageVector by lazy {
        icon("Settings") {
            strokePath(1.8f) {
                moveTo(4f, 7f); lineTo(10f, 7f)
                moveTo(14f, 7f); lineTo(20f, 7f)
                moveTo(12f, 5f); arcToRelative(2f, 2f, 0f, true, false, 0f, 4f); arcToRelative(2f, 2f, 0f, true, false, 0f, -4f)
                moveTo(4f, 12f); lineTo(14f, 12f)
                moveTo(18f, 12f); lineTo(20f, 12f)
                moveTo(16f, 10f); arcToRelative(2f, 2f, 0f, true, false, 0f, 4f); arcToRelative(2f, 2f, 0f, true, false, 0f, -4f)
                moveTo(4f, 17f); lineTo(6f, 17f)
                moveTo(10f, 17f); lineTo(20f, 17f)
                moveTo(8f, 15f); arcToRelative(2f, 2f, 0f, true, false, 0f, 4f); arcToRelative(2f, 2f, 0f, true, false, 0f, -4f)
            }
        }
    }

    // Layered pages combining cleanly
    val Merge: ImageVector by lazy {
        icon("Merge") {
            strokePath(1.8f) {
                moveTo(8f, 3f); lineTo(16f, 3f); quadTo(18f, 3f, 18f, 5f); lineTo(18f, 13f); quadTo(18f, 15f, 16f, 15f); lineTo(8f, 15f); quadTo(6f, 15f, 6f, 13f); lineTo(6f, 5f); quadTo(6f, 3f, 8f, 3f)
                moveTo(6f, 9f); lineTo(5f, 9f); quadTo(3f, 9f, 3f, 11f); lineTo(3f, 19f); quadTo(3f, 21f, 5f, 21f); lineTo(13f, 21f); quadTo(15f, 21f, 15f, 19f); lineTo(15f, 18f)
                moveTo(12f, 6.5f); lineTo(12f, 11.5f)
                moveTo(9.5f, 9f); lineTo(14.5f, 9f)
            }
        }
    }

    // Clean vertical cut separating two balanced halves
    val Split: ImageVector by lazy {
        icon("Split") {
            strokePath(1.8f) {
                moveTo(12f, 3.5f); lineTo(12f, 6.5f)
                moveTo(12f, 10.5f); lineTo(12f, 13.5f)
                moveTo(12f, 17.5f); lineTo(12f, 20.5f)
                moveTo(8f, 6f); lineTo(5f, 6f); quadTo(3f, 6f, 3f, 8f); lineTo(3f, 16f); quadTo(3f, 18f, 5f, 18f); lineTo(8f, 18f)
                moveTo(16f, 6f); lineTo(19f, 6f); quadTo(21f, 6f, 21f, 8f); lineTo(21f, 16f); quadTo(21f, 18f, 19f, 18f); lineTo(16f, 18f)
            }
        }
    }

    // Four crisp inward compression corners
    val Compress: ImageVector by lazy {
        icon("Compress") {
            strokePath(1.85f) {
                moveTo(4f, 14f); lineTo(10f, 14f); lineTo(10f, 20f)
                moveTo(20f, 10f); lineTo(14f, 10f); lineTo(14f, 4f)
                moveTo(14f, 10f); lineTo(20f, 4f)
                moveTo(4f, 20f); lineTo(10f, 14f)
            }
        }
    }

    // Refined padlock
    val Lock: ImageVector by lazy {
        icon("Lock") {
            strokePath(1.8f) {
                moveTo(7f, 11f); lineTo(17f, 11f); quadTo(19f, 11f, 19f, 13f); lineTo(19f, 19f); quadTo(19f, 21f, 17f, 21f); lineTo(7f, 21f); quadTo(5f, 21f, 5f, 19f); lineTo(5f, 13f); quadTo(5f, 11f, 7f, 11f)
                moveTo(8f, 11f); lineTo(8f, 7.5f); arcToRelative(4f, 4f, 0f, false, true, 8f, 0f); lineTo(16f, 11f)
                moveTo(12f, 15f); lineTo(12f, 17f)
            }
        }
    }

    val ShieldCheck: ImageVector by lazy {
        icon("ShieldCheck") {
            strokePath(1.8f) {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                lineTo(19f, 11.5f)
                quadTo(19f, 17f, 12f, 21f)
                quadTo(5f, 17f, 5f, 11.5f)
                lineTo(5f, 6f)
                close()
                moveTo(9f, 12f)
                lineTo(11f, 14f)
                lineTo(15.2f, 9.8f)
            }
        }
    }

    val FileDrop: ImageVector by lazy {
        icon("FileDrop") {
            strokePath(1.8f) {
                moveTo(12f, 4f); lineTo(12f, 14f)
                moveTo(8f, 10f); lineTo(12f, 14f); lineTo(16f, 10f)
                moveTo(4f, 16f); lineTo(4f, 18.5f); quadTo(4f, 20f, 5.5f, 20f); lineTo(18.5f, 20f); quadTo(20f, 20f, 20f, 18.5f); lineTo(20f, 16f)
            }
        }
    }

    val Document: ImageVector by lazy {
        icon("Document") {
            strokePath(1.8f) {
                moveTo(14f, 3f); lineTo(7f, 3f); quadTo(5f, 3f, 5f, 5f); lineTo(5f, 19f); quadTo(5f, 21f, 7f, 21f); lineTo(17f, 21f); quadTo(19f, 21f, 19f, 19f); lineTo(19f, 8f); close()
                moveTo(14f, 3f); lineTo(14f, 8f); lineTo(19f, 8f)
                moveTo(9f, 13f); lineTo(15f, 13f)
                moveTo(9f, 16.5f); lineTo(13f, 16.5f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        icon("Plus") {
            strokePath(2f) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            strokePath(1.9f) {
                moveTo(6.5f, 6.5f); lineTo(17.5f, 17.5f)
                moveTo(17.5f, 6.5f); lineTo(6.5f, 17.5f)
            }
        }
    }

    val ArrowUp: ImageVector by lazy {
        icon("ArrowUp") {
            strokePath(1.9f) {
                moveTo(6f, 15f); lineTo(12f, 9f); lineTo(18f, 15f)
            }
        }
    }

    val ArrowDown: ImageVector by lazy {
        icon("ArrowDown") {
            strokePath(1.9f) {
                moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
            }
        }
    }

    val Check: ImageVector by lazy {
        icon("Check") {
            strokePath(2.2f) {
                moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f)
            }
        }
    }

    val Eye: ImageVector by lazy {
        icon("Eye") {
            strokePath(1.8f) {
                moveTo(2.5f, 12f)
                quadTo(12f, 4.5f, 21.5f, 12f)
                quadTo(12f, 19.5f, 2.5f, 12f)
                moveTo(12f, 9.2f); arcToRelative(2.8f, 2.8f, 0f, true, false, 0f, 5.6f); arcToRelative(2.8f, 2.8f, 0f, true, false, 0f, -5.6f)
            }
        }
    }

    val EyeOff: ImageVector by lazy {
        icon("EyeOff") {
            strokePath(1.8f) {
                moveTo(3f, 12f); quadTo(12f, 5.2f, 21f, 12f); quadTo(12f, 18.8f, 3f, 12f)
                moveTo(4f, 4f); lineTo(20f, 20f)
            }
        }
    }
}

/**
 * Calm Drakdu brand mark: layered folded document inside a deep slate-teal gradient squircle.
 */
@Composable
fun DrakduBrandMark(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    val start = if (colors.isDark) Color(0xFF21525D) else Color(0xFF1F6671)
    val end = if (colors.isDark) Color(0xFF14363E) else Color(0xFF134149)

    Box(
        modifier = modifier
            .size(size)
            .background(
                brush = Brush.linearGradient(listOf(start, end)),
                shape = RoundedCornerShape(size * 0.30f),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size * 0.56f)) {
            val w = this.size.width
            val h = this.size.height
            // Back calm card layer
            drawRoundRect(
                color = Color(0x66DCEEF2),
                topLeft = Offset(w * 0.08f, h * 0.14f),
                size = Size(w * 0.66f, h * 0.78f),
                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            )
            // Front folded page layer
            val page = Path().apply {
                moveTo(w * 0.28f, h * 0.06f)
                lineTo(w * 0.70f, h * 0.06f)
                lineTo(w * 0.94f, h * 0.30f)
                lineTo(w * 0.94f, h * 0.80f)
                quadraticTo(w * 0.94f, h * 0.94f, w * 0.80f, h * 0.94f)
                lineTo(w * 0.28f, h * 0.94f)
                quadraticTo(w * 0.14f, h * 0.94f, w * 0.14f, h * 0.80f)
                lineTo(w * 0.14f, h * 0.20f)
                quadraticTo(w * 0.14f, h * 0.06f, w * 0.28f, h * 0.06f)
                close()
            }
            drawPath(page, color = Color(0xFFF3FAFB))
            drawLine(
                color = Color(0xFF1A5A64),
                start = Offset(w * 0.32f, h * 0.50f),
                end = Offset(w * 0.74f, h * 0.50f),
                strokeWidth = w * 0.09f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color(0xFF6BA6AE),
                start = Offset(w * 0.32f, h * 0.68f),
                end = Offset(w * 0.60f, h * 0.68f),
                strokeWidth = w * 0.09f,
                cap = StrokeCap.Round,
            )
            drawArc(
                color = Color(0x00000000),
                startAngle = 0f,
                sweepAngle = 0f,
                useCenter = false,
                style = Stroke(width = 1f),
            )
        }
    }
}
