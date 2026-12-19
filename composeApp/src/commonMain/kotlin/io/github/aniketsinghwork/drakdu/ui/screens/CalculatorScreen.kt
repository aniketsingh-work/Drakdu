package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aniketsinghwork.drakdu.core.SimpleCalculator
import io.github.aniketsinghwork.drakdu.core.UnitConverter
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.calculator_clear
import io.github.aniketsinghwork.drakdu.resources.calculator_error
import io.github.aniketsinghwork.drakdu.resources.calculator_title
import io.github.aniketsinghwork.drakdu.resources.cd_back
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.IosCircleIconButton
import io.github.aniketsinghwork.drakdu.ui.components.iosPressScale
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Sleek iOS-style offline Calculator with live preview and tactile spring key presses.
 */
@Composable
fun CalculatorScreen(
    onBack: () -> Unit,
) {
    val colors = DrakduTheme.colors
    val errLabel = stringResource(Res.string.calculator_error)
    val clearLabel = stringResource(Res.string.calculator_clear)
    var expression by remember { mutableStateOf("") }
    var lastError by remember { mutableStateOf(false) }

    val livePreview = remember(expression) {
        if (expression.isBlank()) ""
        else SimpleCalculator.evaluate(expression)?.let { UnitConverter.formatValue(it) }.orEmpty()
    }

    val rows = listOf(
        listOf(clearLabel, "(", ")", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "−"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "⌫", "="),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IosCircleIconButton(
                            icon = CalmIcons.Back,
                            contentDescription = stringResource(Res.string.cd_back),
                            onClick = onBack,
                        )
                        Text(
                            text = stringResource(Res.string.calculator_title),
                            style = DrakduTheme.typography.cardTitle,
                            color = colors.textSecondary,
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                    }
                }

                // Readout Display
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = if (lastError) errLabel else expression.ifEmpty { "0" },
                        style = DrakduTheme.typography.displayTitle.copy(
                            fontSize = 46.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-1.4).sp,
                        ),
                        color = if (lastError) colors.danger else colors.textPrimary,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (livePreview.isNotEmpty() && livePreview != expression) "= $livePreview" else " ",
                        style = DrakduTheme.typography.screenTitle.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                }

                // Tactile Key Grid
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            row.forEach { key ->
                                val isAccent = key == "="
                                val isOp = key in setOf("÷", "×", "−", "+")
                                val isTop = key in setOf(clearLabel, "(", ")")
                                val bg = when {
                                    isAccent -> colors.primary
                                    isOp -> colors.primaryContainer
                                    isTop -> colors.surfaceSubtle
                                    else -> colors.surfaceCard
                                }
                                val fg = when {
                                    isAccent -> colors.onPrimary
                                    isOp -> colors.primary
                                    else -> colors.textPrimary
                                }
                                val interaction = remember { MutableInteractionSource() }
                                Surface(
                                    onClick = {
                                        lastError = false
                                        when (key) {
                                            clearLabel -> expression = ""
                                            "⌫" -> if (expression.isNotEmpty()) expression = expression.dropLast(1)
                                            "=" -> {
                                                val res = SimpleCalculator.evaluate(expression)
                                                if (res != null) {
                                                    expression = UnitConverter.formatValue(res)
                                                } else {
                                                    lastError = true
                                                }
                                            }
                                            else -> expression += key
                                        }
                                    },
                                    interactionSource = interaction,
                                    shape = RoundedCornerShape(22.dp),
                                    color = bg,
                                    border = if (!isAccent) BorderStroke(0.5.dp, colors.hairline) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1.18f)
                                        .iosPressScale(interaction, 0.92f)
                                        .pointerHoverIcon(PointerIcon.Hand),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            style = DrakduTheme.typography.screenTitle.copy(
                                                fontSize = 23.sp,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = fg,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
