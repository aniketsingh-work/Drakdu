package io.github.aniketsinghwork.drakdu.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class ToolAccent(
    val container: Color,
    val content: Color,
)

@Immutable
data class CalmColors(
    val skyMistTop: Color,
    val skyMistMid: Color,
    val skyHalo: Color,
    val warmHalo: Color,
    val canvas: Color,
    val surfaceCard: Color,
    val surfaceCardHover: Color,
    val surfaceSubtle: Color,
    val surfaceDropzone: Color,
    val primary: Color,
    val primaryHover: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val outlineSoft: Color,
    val outlineHover: Color,
    val outlineDashed: Color,
    val focusRing: Color,
    val shadowAmbient: Color,
    val shadowSpot: Color,
    val positive: Color,
    val positiveContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val toolMerge: ToolAccent,
    val toolSplit: ToolAccent,
    val toolCompress: ToolAccent,
    val toolSecurity: ToolAccent,
    val isDark: Boolean,
)

object CalmPalette {
    val Light = CalmColors(
        skyMistTop = Color(0xFFCDE5EE),
        skyMistMid = Color(0xFFE4F1F4),
        skyHalo = Color(0x66A9D4DF),
        warmHalo = Color(0x45EDE8E0),
        canvas = Color(0xFFF3F7F7),
        surfaceCard = Color(0xFFFFFFFF),
        surfaceCardHover = Color(0xFFFAFCFD),
        surfaceSubtle = Color(0xFFECF1F3),
        surfaceDropzone = Color(0xFFEFF5F6),
        primary = Color(0xFF1A5A64),
        primaryHover = Color(0xFF144B53),
        onPrimary = Color(0xFFF7FBFC),
        primaryContainer = Color(0xFFD6E9EC),
        onPrimaryContainer = Color(0xFF113F46),
        textPrimary = Color(0xFF122328),
        textSecondary = Color(0xFF475D64), // > 6:1 on white, > 5:1 on mist
        outlineSoft = Color(0xFFDCE6E9),
        outlineHover = Color(0xFF9AC0C7),
        outlineDashed = Color(0xFFA7C1C8),
        focusRing = Color(0xFF1A5A64),
        shadowAmbient = Color(0x14122328),
        shadowSpot = Color(0x221A5A64),
        positive = Color(0xFF23664E),
        positiveContainer = Color(0xFFD9EDE4),
        warning = Color(0xFF81531E),
        warningContainer = Color(0xFFF7EBD8),
        danger = Color(0xFF963838),
        dangerContainer = Color(0xFFF6E2E2),
        toolMerge = ToolAccent(Color(0xFFD7EBEE), Color(0xFF165660)),
        toolSplit = ToolAccent(Color(0xFFDCE8F4), Color(0xFF285678)),
        toolCompress = ToolAccent(Color(0xFFD8ECE3), Color(0xFF215E49)),
        toolSecurity = ToolAccent(Color(0xFFE2E6F3), Color(0xFF394976)),
        isDark = false,
    )

    val Dark = CalmColors(
        skyMistTop = Color(0xFF102830),
        skyMistMid = Color(0xFF0E1D23),
        skyHalo = Color(0x441E5C65),
        warmHalo = Color(0x2220323A),
        canvas = Color(0xFF0B1316),
        surfaceCard = Color(0xFF142126),
        surfaceCardHover = Color(0xFF18282E),
        surfaceSubtle = Color(0xFF1B2C32),
        surfaceDropzone = Color(0xFF122026),
        primary = Color(0xFF77C1CA),
        primaryHover = Color(0xFF8ED0D8),
        onPrimary = Color(0xFF092125),
        primaryContainer = Color(0xFF1B3C43),
        onPrimaryContainer = Color(0xFFD1ECF0),
        textPrimary = Color(0xFFEAF1F3),
        textSecondary = Color(0xFFA0B6BC), // > 7:1 on canvas, > 6:1 on card
        outlineSoft = Color(0xFF23373E),
        outlineHover = Color(0xFF45747E),
        outlineDashed = Color(0xFF34525B),
        focusRing = Color(0xFF8ED0D8),
        shadowAmbient = Color(0x40000000),
        shadowSpot = Color(0x38000000),
        positive = Color(0xFF7ECBA9),
        positiveContainer = Color(0xFF17362B),
        warning = Color(0xFFDFB276),
        warningContainer = Color(0xFF362918),
        danger = Color(0xFFE49292),
        dangerContainer = Color(0xFF3A1F21),
        toolMerge = ToolAccent(Color(0xFF1A3B42), Color(0xFF82CBD4)),
        toolSplit = ToolAccent(Color(0xFF1B3347), Color(0xFF8FBEEC)),
        toolCompress = ToolAccent(Color(0xFF183A2F), Color(0xFF82CEA9)),
        toolSecurity = ToolAccent(Color(0xFF232C45), Color(0xFFA8B8E8)),
        isDark = true,
    )
}

@Immutable
data class CalmSpacing(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val screenHorizontal: Dp = 24.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val sectionGap: Dp = 28.dp,
    val maxHomeWidth: Dp = 920.dp,
    val maxContentWidth: Dp = 740.dp,
    val minTouchTarget: Dp = 48.dp,
)

@Immutable
data class CalmRadii(
    val card: Dp = 24.dp,
    val iconTile: Dp = 16.dp,
    val row: Dp = 16.dp,
    val input: Dp = 14.dp,
    val pill: Dp = 999.dp,
)

@Immutable
data class CalmTypography(
    val displayTitle: TextStyle,
    val screenTitle: TextStyle,
    val sectionTitle: TextStyle,
    val cardTitle: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
) {
    companion object {
        fun fromFamily(family: FontFamily): CalmTypography = CalmTypography(
            displayTitle = TextStyle(
                fontFamily = family,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                lineHeight = 38.sp,
                letterSpacing = (-0.6).sp,
            ),
            screenTitle = TextStyle(
                fontFamily = family,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                lineHeight = 32.sp,
                letterSpacing = (-0.35).sp,
            ),
            sectionTitle = TextStyle(
                fontFamily = family,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.05.sp,
            ),
            cardTitle = TextStyle(
                fontFamily = family,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                lineHeight = 23.sp,
                letterSpacing = (-0.15).sp,
            ),
            body = TextStyle(
                fontFamily = family,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                lineHeight = 22.sp,
            ),
            bodySmall = TextStyle(
                fontFamily = family,
                fontWeight = FontWeight.Normal,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
            ),
            label = TextStyle(
                fontFamily = family,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 18.sp,
            ),
            caption = TextStyle(
                fontFamily = family,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.1.sp,
            ),
        )
    }
}

object CalmMotion {
    const val HOVER_MS: Int = 150
    const val STANDARD_MS: Int = 220
}
