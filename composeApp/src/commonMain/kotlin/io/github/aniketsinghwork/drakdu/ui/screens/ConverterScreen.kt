package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aniketsinghwork.drakdu.core.UnitCategory
import io.github.aniketsinghwork.drakdu.core.UnitConverter
import io.github.aniketsinghwork.drakdu.core.UnitDef
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.cd_back
import io.github.aniketsinghwork.drakdu.resources.converter_all_units
import io.github.aniketsinghwork.drakdu.resources.converter_cat_area
import io.github.aniketsinghwork.drakdu.resources.converter_cat_data
import io.github.aniketsinghwork.drakdu.resources.converter_cat_length
import io.github.aniketsinghwork.drakdu.resources.converter_cat_speed
import io.github.aniketsinghwork.drakdu.resources.converter_cat_temp
import io.github.aniketsinghwork.drakdu.resources.converter_cat_time
import io.github.aniketsinghwork.drakdu.resources.converter_cat_volume
import io.github.aniketsinghwork.drakdu.resources.converter_cat_weight
import io.github.aniketsinghwork.drakdu.resources.converter_swap
import io.github.aniketsinghwork.drakdu.resources.converter_title
import io.github.aniketsinghwork.drakdu.resources.converter_value_label
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.CalmTextField
import io.github.aniketsinghwork.drakdu.ui.components.IosCircleIconButton
import io.github.aniketsinghwork.drakdu.ui.components.IosSegmentedPill
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Instant offline Unit Converter with uniform sliding category pill,
 * quick-value preset chips, and live ALL-units comparison preview table.
 */
@Composable
fun ConverterScreen(
    initialCategory: UnitCategory = UnitCategory.LENGTH,
    onSelectCategory: (UnitCategory) -> Unit = {},
    onBack: () -> Unit,
) {
    val colors = DrakduTheme.colors
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    val units = UnitConverter.units(category)
    var fromId by remember(category) { mutableStateOf(units.first().id) }
    var toId by remember(category) { mutableStateOf(units.getOrElse(1) { units.first() }.id) }
    var inputText by remember { mutableStateOf("1") }

    val numeric = inputText.toDoubleOrNull() ?: 0.0
    val outputValue = UnitConverter.convert(numeric, category, fromId, toId)
    val toUnitLabel = units.firstOrNull { it.id == toId }?.label.orEmpty()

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
                .verticalScroll(rememberScrollState())
                .padding(bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Spacer(modifier = Modifier.height(14.dp))

                IosCircleIconButton(
                    icon = CalmIcons.Back,
                    contentDescription = stringResource(Res.string.cd_back),
                    onClick = onBack,
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(Res.string.converter_title),
                    style = DrakduTheme.typography.displayTitle.copy(
                        fontSize = 32.sp,
                        letterSpacing = (-0.8).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.textPrimary,
                )

                Spacer(modifier = Modifier.height(14.dp))

                val categories = listOf(
                    UnitCategory.LENGTH to stringResource(Res.string.converter_cat_length),
                    UnitCategory.WEIGHT to stringResource(Res.string.converter_cat_weight),
                    UnitCategory.TEMPERATURE to stringResource(Res.string.converter_cat_temp),
                    UnitCategory.VOLUME to stringResource(Res.string.converter_cat_volume),
                    UnitCategory.SPEED to stringResource(Res.string.converter_cat_speed),
                    UnitCategory.DATA_SIZE to stringResource(Res.string.converter_cat_data),
                    UnitCategory.TIME to stringResource(Res.string.converter_cat_time),
                    UnitCategory.AREA to stringResource(Res.string.converter_cat_area),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    categories.forEach { (cat, label) ->
                        val selected = cat == category
                        Surface(
                            onClick = {
                                category = cat
                                onSelectCategory(cat)
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) colors.primary else colors.surfaceSubtle,
                            border = BorderStroke(0.5.dp, if (selected) colors.primary else colors.hairline),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .pointerHoverIcon(PointerIcon.Hand),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = DrakduTheme.typography.caption.copy(
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (selected) colors.onPrimary else colors.textSecondary,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Main Conversion Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surfaceCard,
                    border = BorderStroke(0.5.dp, colors.hairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "${UnitConverter.formatValue(outputValue)} $toUnitLabel",
                            style = DrakduTheme.typography.displayTitle.copy(
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-1.0).sp,
                            ),
                            color = colors.primary,
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        // Quick preset chips (zero tedious typing)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf("1", "5", "10", "50", "100").forEach { preset ->
                                val active = inputText == preset
                                Surface(
                                    onClick = { inputText = preset },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (active) colors.primaryContainer else colors.surfaceSubtle,
                                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                                ) {
                                    Text(
                                        text = preset,
                                        style = DrakduTheme.typography.caption.copy(
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = if (active) colors.primary else colors.textSecondary,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CalmTextField(
                                value = inputText,
                                onValueChange = { raw ->
                                    inputText = raw.filter { ch -> ch.isDigit() || ch == '.' || ch == '-' }.take(12)
                                },
                                label = stringResource(Res.string.converter_value_label),
                                keyboardType = KeyboardType.Decimal,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                onClick = {
                                    val prevFrom = fromId
                                    fromId = toId
                                    toId = prevFrom
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surfaceSubtle,
                                modifier = Modifier
                                    .size(52.dp)
                                    .pointerHoverIcon(PointerIcon.Hand),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = CalmIcons.SwapArrows,
                                        contentDescription = stringResource(Res.string.converter_swap),
                                        tint = colors.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        UnitChipRow(units = units, selectedId = fromId, onSelect = { fromId = it })
                        Spacer(modifier = Modifier.height(8.dp))
                        UnitChipRow(units = units, selectedId = toId, onSelect = { toId = it })
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Live ALL-units comparison preview table
                Text(
                    text = stringResource(Res.string.converter_all_units).uppercase(),
                    style = DrakduTheme.typography.caption.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp,
                    ),
                    color = colors.textSecondary,
                    modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceCard,
                    border = BorderStroke(0.5.dp, colors.hairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        units.forEachIndexed { idx, unit ->
                            val converted = UnitConverter.convert(numeric, category, fromId, unit.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = unit.label,
                                    style = DrakduTheme.typography.body.copy(
                                        fontSize = 15.sp,
                                        fontWeight = if (unit.id == toId) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = if (unit.id == toId) colors.primary else colors.textSecondary,
                                )
                                Text(
                                    text = UnitConverter.formatValue(converted),
                                    style = DrakduTheme.typography.body.copy(
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = colors.textPrimary,
                                )
                            }
                            if (idx < units.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 16.dp),
                                    thickness = 0.5.dp,
                                    color = colors.hairline,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnitChipRow(
    units: List<UnitDef>,
    selectedId: String,
    onSelect: (String) -> Unit,
) {
    val colors = DrakduTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        units.forEach { unit ->
            val selected = unit.id == selectedId
            Surface(
                onClick = { onSelect(unit.id) },
                shape = RoundedCornerShape(999.dp),
                color = if (selected) colors.primaryContainer else colors.surfaceSubtle,
                border = BorderStroke(0.5.dp, if (selected) colors.primary.copy(alpha = 0.35f) else colors.hairline),
                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
            ) {
                Text(
                    text = unit.label,
                    style = DrakduTheme.typography.caption.copy(
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (selected) colors.primary else colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}
