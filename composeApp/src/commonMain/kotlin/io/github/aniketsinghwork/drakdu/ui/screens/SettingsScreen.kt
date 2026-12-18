package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.aniketsinghwork.drakdu.core.DeviceProfile
import io.github.aniketsinghwork.drakdu.core.DiskPreflight
import io.github.aniketsinghwork.drakdu.core.ThemeMode
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.action_clear_cache
import io.github.aniketsinghwork.drakdu.resources.home_recent_clear
import io.github.aniketsinghwork.drakdu.resources.settings_about_engines
import io.github.aniketsinghwork.drakdu.resources.settings_about_pledge
import io.github.aniketsinghwork.drakdu.resources.settings_cache_desc
import io.github.aniketsinghwork.drakdu.resources.settings_cache_title
import io.github.aniketsinghwork.drakdu.resources.settings_history_desc
import io.github.aniketsinghwork.drakdu.resources.settings_history_title
import io.github.aniketsinghwork.drakdu.resources.settings_section_about
import io.github.aniketsinghwork.drakdu.resources.settings_section_device
import io.github.aniketsinghwork.drakdu.resources.settings_section_privacy
import io.github.aniketsinghwork.drakdu.resources.settings_section_theme
import io.github.aniketsinghwork.drakdu.resources.settings_subtitle
import io.github.aniketsinghwork.drakdu.resources.settings_tier_desc
import io.github.aniketsinghwork.drakdu.resources.settings_tier_title
import io.github.aniketsinghwork.drakdu.resources.settings_title
import io.github.aniketsinghwork.drakdu.resources.theme_dark
import io.github.aniketsinghwork.drakdu.resources.theme_light
import io.github.aniketsinghwork.drakdu.resources.theme_system
import io.github.aniketsinghwork.drakdu.ui.components.CalloutTone
import io.github.aniketsinghwork.drakdu.ui.components.CalmCallout
import io.github.aniketsinghwork.drakdu.ui.components.CalmSecondaryButton
import io.github.aniketsinghwork.drakdu.ui.components.CalmSectionCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmSegmentedToggle
import io.github.aniketsinghwork.drakdu.ui.components.CalmSwitchRow
import io.github.aniketsinghwork.drakdu.ui.components.SanctuaryScaffold
import io.github.aniketsinghwork.drakdu.ui.state.DrakduUiState
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsScreen(
    state: DrakduUiState,
    profile: DeviceProfile,
    onBack: () -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onSetHistoryEnabled: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onClearCache: () -> Unit,
) {
    val spacing = DrakduTheme.spacing
    val colors = DrakduTheme.colors

    SanctuaryScaffold(
        title = stringResource(Res.string.settings_title),
        subtitle = stringResource(Res.string.settings_subtitle),
        onBack = onBack,
    ) {
        if (state.notice != null) {
            CalmCallout(state.notice.localizedText(), CalloutTone.POSITIVE)
            Spacer(modifier = Modifier.height(spacing.md))
        }

        CalmSectionCard(title = stringResource(Res.string.settings_section_theme)) {
            CalmSegmentedToggle(
                options = listOf(
                    ThemeMode.SYSTEM to stringResource(Res.string.theme_system),
                    ThemeMode.LIGHT to stringResource(Res.string.theme_light),
                    ThemeMode.DARK to stringResource(Res.string.theme_dark),
                ),
                selected = state.themeMode,
                onSelect = onSetTheme,
            )
        }

        Spacer(modifier = Modifier.height(spacing.lg))

        CalmSectionCard(title = stringResource(Res.string.settings_section_privacy)) {
            CalmSwitchRow(
                title = stringResource(Res.string.settings_history_title),
                description = stringResource(Res.string.settings_history_desc),
                checked = state.historyEnabled,
                onCheckedChange = onSetHistoryEnabled,
            )
            if (state.recentFiles.isNotEmpty()) {
                Spacer(modifier = Modifier.height(spacing.sm))
                CalmSecondaryButton(
                    text = stringResource(Res.string.home_recent_clear),
                    onClick = onClearHistory,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(modifier = Modifier.height(spacing.lg))

        CalmSectionCard(title = stringResource(Res.string.settings_section_device)) {
            Text(
                text = stringResource(Res.string.settings_tier_title, state.deviceTier.displayName),
                style = DrakduTheme.typography.body,
                color = colors.textPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(
                    Res.string.settings_tier_desc,
                    profile.platformLabel,
                    profile.totalRamMb,
                    profile.cpuCores,
                    DiskPreflight.formatBytes(state.freeStorageBytes),
                ),
                style = DrakduTheme.typography.bodySmall,
                color = colors.textSecondary,
            )

            Spacer(modifier = Modifier.height(spacing.lg))

            Text(
                text = stringResource(Res.string.settings_cache_title),
                style = DrakduTheme.typography.body,
                color = colors.textPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(
                    Res.string.settings_cache_desc,
                    DiskPreflight.formatBytes(state.scratchUsedBytes),
                ),
                style = DrakduTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Spacer(modifier = Modifier.height(spacing.md))
            CalmSecondaryButton(
                text = stringResource(Res.string.action_clear_cache),
                onClick = onClearCache,
            )
        }

        Spacer(modifier = Modifier.height(spacing.lg))

        CalmSectionCard(title = stringResource(Res.string.settings_section_about)) {
            Text(
                text = stringResource(Res.string.settings_about_pledge),
                style = DrakduTheme.typography.bodySmall,
                color = colors.textPrimary,
            )
            Spacer(modifier = Modifier.height(spacing.sm))
            Text(
                text = stringResource(Res.string.settings_about_engines),
                style = DrakduTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}
