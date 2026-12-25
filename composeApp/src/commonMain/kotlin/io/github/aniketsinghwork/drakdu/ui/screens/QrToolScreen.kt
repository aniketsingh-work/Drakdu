package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aniketsinghwork.drakdu.core.QrEncoder
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.cd_back
import io.github.aniketsinghwork.drakdu.resources.qr_contact_email
import io.github.aniketsinghwork.drakdu.resources.qr_contact_name
import io.github.aniketsinghwork.drakdu.resources.qr_contact_org
import io.github.aniketsinghwork.drakdu.resources.qr_contact_phone
import io.github.aniketsinghwork.drakdu.resources.qr_empty_hint
import io.github.aniketsinghwork.drakdu.resources.qr_input_label
import io.github.aniketsinghwork.drakdu.resources.qr_save_png
import io.github.aniketsinghwork.drakdu.resources.qr_tab_contact
import io.github.aniketsinghwork.drakdu.resources.qr_tab_text
import io.github.aniketsinghwork.drakdu.resources.qr_tab_wifi
import io.github.aniketsinghwork.drakdu.resources.qr_title
import io.github.aniketsinghwork.drakdu.resources.qr_too_long
import io.github.aniketsinghwork.drakdu.resources.qr_wifi_password
import io.github.aniketsinghwork.drakdu.resources.qr_wifi_ssid
import io.github.aniketsinghwork.drakdu.ui.components.CalloutTone
import io.github.aniketsinghwork.drakdu.ui.components.CalmCallout
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.CalmPasswordField
import io.github.aniketsinghwork.drakdu.ui.components.CalmPrimaryButton
import io.github.aniketsinghwork.drakdu.ui.components.CalmTextField
import io.github.aniketsinghwork.drakdu.ui.components.IosCircleIconButton
import io.github.aniketsinghwork.drakdu.ui.components.IosSegmentedPill
import io.github.aniketsinghwork.drakdu.ui.state.DrakduUiState
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource

private enum class QrTab { TEXT, WIFI, CONTACT }

/**
 * Pure offline QR Code Generator (Text / URL / Wi-Fi / vCard Contact) with
 * zero-dependency PNG export.
 */
@Composable
fun QrToolScreen(
    state: DrakduUiState,
    onBack: () -> Unit,
    onSavePng: (QrEncoder.QrMatrix, String) -> Unit,
) {
    val colors = DrakduTheme.colors
    var tab by remember { mutableStateOf(QrTab.TEXT) }
    var textInput by remember { mutableStateOf("") }
    var wifiSsid by remember { mutableStateOf("") }
    var wifiPassword by remember { mutableStateOf("") }
    var contactName by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var contactEmail by remember { mutableStateOf("") }
    var contactOrg by remember { mutableStateOf("") }

    val payload = when (tab) {
        QrTab.TEXT -> textInput.trim()
        QrTab.WIFI -> if (wifiSsid.isBlank()) "" else QrEncoder.wifiPayload(wifiSsid.trim(), wifiPassword)
        QrTab.CONTACT -> if (contactName.isBlank()) "" else QrEncoder.vCardPayload(
            fullName = contactName,
            phone = contactPhone,
            email = contactEmail,
            org = contactOrg,
        )
    }
    val fileHint = when (tab) {
        QrTab.TEXT -> "drakdu_qr"
        QrTab.WIFI -> "wifi_${wifiSsid.trim()}"
        QrTab.CONTACT -> "contact_${contactName.trim()}"
    }
    val matrix = remember(payload) { if (payload.isEmpty()) null else QrEncoder.encode(payload) }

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
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Spacer(modifier = Modifier.height(0.dp))

                IosCircleIconButton(
                    icon = CalmIcons.Back,
                    contentDescription = stringResource(Res.string.cd_back),
                    onClick = onBack,
                )

                Text(
                    text = stringResource(Res.string.qr_title),
                    style = DrakduTheme.typography.displayTitle.copy(
                        fontSize = 32.sp,
                        letterSpacing = (-0.8).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.textPrimary,
                )

                state.notice?.let { CalmCallout(it.localizedText(), CalloutTone.POSITIVE) }
                state.error?.let { CalmCallout(it.localizedText(), CalloutTone.ERROR) }

                IosSegmentedPill(
                    options = listOf(
                        QrTab.TEXT to stringResource(Res.string.qr_tab_text),
                        QrTab.WIFI to stringResource(Res.string.qr_tab_wifi),
                        QrTab.CONTACT to stringResource(Res.string.qr_tab_contact),
                    ),
                    selected = tab,
                    onSelect = { tab = it },
                )

                when (tab) {
                    QrTab.TEXT -> CalmTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        label = stringResource(Res.string.qr_input_label),
                        singleLine = false,
                    )
                    QrTab.WIFI -> {
                        CalmTextField(
                            value = wifiSsid,
                            onValueChange = { wifiSsid = it },
                            label = stringResource(Res.string.qr_wifi_ssid),
                        )
                        CalmPasswordField(
                            value = wifiPassword,
                            onValueChange = { wifiPassword = it },
                            label = stringResource(Res.string.qr_wifi_password),
                        )
                    }
                    QrTab.CONTACT -> {
                        CalmTextField(
                            value = contactName,
                            onValueChange = { contactName = it },
                            label = stringResource(Res.string.qr_contact_name),
                        )
                        CalmTextField(
                            value = contactPhone,
                            onValueChange = { contactPhone = it },
                            label = stringResource(Res.string.qr_contact_phone),
                            keyboardType = KeyboardType.Phone,
                        )
                        CalmTextField(
                            value = contactEmail,
                            onValueChange = { contactEmail = it },
                            label = stringResource(Res.string.qr_contact_email),
                            keyboardType = KeyboardType.Email,
                        )
                        CalmTextField(
                            value = contactOrg,
                            onValueChange = { contactOrg = it },
                            label = stringResource(Res.string.qr_contact_org),
                        )
                    }
                }

                // Live crisp white-framed QR preview card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    border = BorderStroke(0.5.dp, colors.hairline),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .padding(28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            payload.isEmpty() -> Text(
                                text = stringResource(Res.string.qr_empty_hint),
                                style = DrakduTheme.typography.bodySmall,
                                color = Color(0xFF5C6F76),
                                textAlign = TextAlign.Center,
                            )
                            matrix == null -> Text(
                                text = stringResource(Res.string.qr_too_long),
                                style = DrakduTheme.typography.bodySmall,
                                color = Color(0xFF963838),
                                textAlign = TextAlign.Center,
                            )
                            else -> Canvas(modifier = Modifier.fillMaxSize()) {
                                val quiet = 2
                                val total = matrix.size + quiet * 2
                                val cell = size.minDimension / total.toFloat()
                                val dark = Color(0xFF111E22)
                                for (r in 0 until matrix.size) {
                                    for (c in 0 until matrix.size) {
                                        if (matrix.get(r, c)) {
                                            drawRect(
                                                color = dark,
                                                topLeft = Offset((c + quiet) * cell, (r + quiet) * cell),
                                                size = Size(cell + 0.5f, cell + 0.5f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (matrix != null) {
                    CalmPrimaryButton(
                        text = stringResource(Res.string.qr_save_png),
                        onClick = { onSavePng(matrix, fileHint) },
                    )
                }
            }
        }
    }
}
