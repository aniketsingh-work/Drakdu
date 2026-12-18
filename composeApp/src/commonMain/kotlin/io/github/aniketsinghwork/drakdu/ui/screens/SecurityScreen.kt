package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.aniketsinghwork.drakdu.core.JobQueueState
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.action_choose_another
import io.github.aniketsinghwork.drakdu.resources.action_choose_pdf
import io.github.aniketsinghwork.drakdu.resources.dropzone_choose_hint
import io.github.aniketsinghwork.drakdu.resources.dropzone_choose_one
import io.github.aniketsinghwork.drakdu.resources.security_confirm_label
import io.github.aniketsinghwork.drakdu.resources.security_cta_lock
import io.github.aniketsinghwork.drakdu.resources.security_cta_unlock
import io.github.aniketsinghwork.drakdu.resources.security_lock_label
import io.github.aniketsinghwork.drakdu.resources.security_mode_lock
import io.github.aniketsinghwork.drakdu.resources.security_mode_unlock
import io.github.aniketsinghwork.drakdu.resources.security_privacy_note
import io.github.aniketsinghwork.drakdu.resources.security_step_file
import io.github.aniketsinghwork.drakdu.resources.security_step_password
import io.github.aniketsinghwork.drakdu.resources.security_subtitle
import io.github.aniketsinghwork.drakdu.resources.security_title
import io.github.aniketsinghwork.drakdu.resources.security_unlock_label
import io.github.aniketsinghwork.drakdu.ui.components.CalloutTone
import io.github.aniketsinghwork.drakdu.ui.components.CalmCallout
import io.github.aniketsinghwork.drakdu.ui.components.CalmDropzoneCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmFileRow
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.CalmPasswordField
import io.github.aniketsinghwork.drakdu.ui.components.CalmPrimaryButton
import io.github.aniketsinghwork.drakdu.ui.components.CalmProgressCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmResultCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmSecondaryButton
import io.github.aniketsinghwork.drakdu.ui.components.CalmSectionCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmSegmentedToggle
import io.github.aniketsinghwork.drakdu.ui.components.SanctuaryScaffold
import io.github.aniketsinghwork.drakdu.ui.state.DrakduUiState
import io.github.aniketsinghwork.drakdu.ui.state.SecurityMode
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun SecurityScreen(
    state: DrakduUiState,
    jobState: JobQueueState,
    onBack: () -> Unit,
    onPickFile: () -> Unit,
    onSetMode: (SecurityMode) -> Unit,
    onRunUnlock: (String, () -> Unit) -> Unit,
    onRunLock: (String, String, () -> Unit) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
) {
    val spacing = DrakduTheme.spacing
    val running = jobState as? JobQueueState.Running
    val result = state.activeResult
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    fun clearAll() {
        password = ""
        confirmPassword = ""
    }

    DisposableEffect(Unit) {
        onDispose { clearAll() }
    }

    SanctuaryScaffold(
        title = stringResource(Res.string.security_title),
        subtitle = stringResource(Res.string.security_subtitle),
        onBack = {
            clearAll()
            onBack()
        },
    ) {
        if (state.error != null) {
            CalmCallout(state.error.localizedText(), CalloutTone.ERROR)
            Spacer(modifier = Modifier.height(spacing.md))
        }

        if (running != null) {
            CalmProgressCard(progress = running.progress, onCancel = onCancel)
            return@SanctuaryScaffold
        }

        if (result != null) {
            CalmResultCard(
                result = result,
                savedDestination = state.savedDestination,
                onSave = onSave,
                onDiscard = onDiscard,
                onDone = onBack,
            )
            return@SanctuaryScaffold
        }

        CalmSegmentedToggle(
            options = listOf(
                SecurityMode.UNLOCK to stringResource(Res.string.security_mode_unlock),
                SecurityMode.LOCK to stringResource(Res.string.security_mode_lock),
            ),
            selected = state.securityMode,
            onSelect = {
                clearAll()
                onSetMode(it)
            },
        )

        Spacer(modifier = Modifier.height(spacing.lg))

        val file = state.singleFile
        if (file == null) {
            CalmDropzoneCard(
                title = stringResource(Res.string.dropzone_choose_one),
                subtitle = stringResource(Res.string.dropzone_choose_hint),
                buttonText = stringResource(Res.string.action_choose_pdf),
                onClick = onPickFile,
            )
        } else {
            CalmSectionCard(title = stringResource(Res.string.security_step_file)) {
                CalmFileRow(
                    fileName = file.displayName,
                    metadata = formatFileMetadata(file, state.singleInspect),
                )
                Spacer(modifier = Modifier.height(spacing.md))
                CalmSecondaryButton(
                    text = stringResource(Res.string.action_choose_another),
                    icon = CalmIcons.Document,
                    onClick = onPickFile,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (state.singleFile != null) {
            Spacer(modifier = Modifier.height(spacing.lg))
            CalmSectionCard(title = stringResource(Res.string.security_step_password)) {
                CalmPasswordField(
                    value = password,
                    onValueChange = { password = it },
                    label = stringResource(
                        if (state.securityMode == SecurityMode.UNLOCK) {
                            Res.string.security_unlock_label
                        } else {
                            Res.string.security_lock_label
                        },
                    ),
                )
                if (state.securityMode == SecurityMode.LOCK) {
                    Spacer(modifier = Modifier.height(spacing.md))
                    CalmPasswordField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = stringResource(Res.string.security_confirm_label),
                    )
                }
                Spacer(modifier = Modifier.height(spacing.sm))
                Text(
                    text = stringResource(Res.string.security_privacy_note),
                    style = DrakduTheme.typography.caption,
                    color = DrakduTheme.colors.textSecondary,
                )
            }

            Spacer(modifier = Modifier.height(spacing.xl))

            if (state.securityMode == SecurityMode.UNLOCK) {
                CalmPrimaryButton(
                    text = stringResource(Res.string.security_cta_unlock),
                    enabled = password.isNotEmpty(),
                    onClick = { onRunUnlock(password) { clearAll() } },
                )
            } else {
                CalmPrimaryButton(
                    text = stringResource(Res.string.security_cta_lock),
                    enabled = password.isNotEmpty() && confirmPassword.isNotEmpty(),
                    onClick = { onRunLock(password, confirmPassword) { clearAll() } },
                )
            }
        }
    }
}
