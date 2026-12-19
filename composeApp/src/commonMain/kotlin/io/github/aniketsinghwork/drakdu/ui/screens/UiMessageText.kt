package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.runtime.Composable
import io.github.aniketsinghwork.drakdu.core.DiskPreflight
import io.github.aniketsinghwork.drakdu.core.PdfInspectInfo
import io.github.aniketsinghwork.drakdu.core.PickedFile
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.error_cancelled
import io.github.aniketsinghwork.drakdu.resources.error_corrupt_pdf
import io.github.aniketsinghwork.drakdu.resources.error_incoming_shared
import io.github.aniketsinghwork.drakdu.resources.error_invalid_range
import io.github.aniketsinghwork.drakdu.resources.error_io
import io.github.aniketsinghwork.drakdu.resources.error_not_encrypted
import io.github.aniketsinghwork.drakdu.resources.error_password_required
import io.github.aniketsinghwork.drakdu.resources.error_platform_ios
import io.github.aniketsinghwork.drakdu.resources.error_save_failed
import io.github.aniketsinghwork.drakdu.resources.error_space
import io.github.aniketsinghwork.drakdu.resources.error_wrong_password
import io.github.aniketsinghwork.drakdu.resources.label_encrypted
import io.github.aniketsinghwork.drakdu.resources.label_pages_count
import io.github.aniketsinghwork.drakdu.resources.label_single_page
import io.github.aniketsinghwork.drakdu.resources.notice_notes_import_empty
import io.github.aniketsinghwork.drakdu.resources.notice_notes_imported
import io.github.aniketsinghwork.drakdu.resources.notice_utility_saved
import io.github.aniketsinghwork.drakdu.resources.security_password_mismatch
import io.github.aniketsinghwork.drakdu.resources.settings_cache_cleared
import io.github.aniketsinghwork.drakdu.ui.state.UiMessage
import org.jetbrains.compose.resources.stringResource

@Composable
fun UiMessage.localizedText(): String = when (this) {
    is UiMessage.InsufficientSpace -> stringResource(
        Res.string.error_space,
        DiskPreflight.formatBytes(requiredBytes),
        DiskPreflight.formatBytes(freeBytes),
        DiskPreflight.formatBytes(shortfallBytes),
    )
    UiMessage.WrongPassword -> stringResource(Res.string.error_wrong_password)
    UiMessage.PasswordRequired -> stringResource(Res.string.error_password_required)
    UiMessage.NotEncrypted -> stringResource(Res.string.error_not_encrypted)
    is UiMessage.InvalidRange -> stringResource(Res.string.error_invalid_range, detail)
    UiMessage.CorruptPdf -> stringResource(Res.string.error_corrupt_pdf)
    UiMessage.Cancelled -> stringResource(Res.string.error_cancelled)
    UiMessage.IoFailure -> stringResource(Res.string.error_io)
    is UiMessage.SaveFailed -> stringResource(Res.string.error_save_failed, reason)
    UiMessage.PasswordMismatch -> stringResource(Res.string.security_password_mismatch)
    UiMessage.PlatformIosPending -> stringResource(Res.string.error_platform_ios)
    UiMessage.CacheCleared -> stringResource(Res.string.settings_cache_cleared)
    is UiMessage.IncomingShared -> stringResource(Res.string.error_incoming_shared, count)
    is UiMessage.UtilitySaved -> stringResource(Res.string.notice_utility_saved, fileName)
    is UiMessage.NotesImported -> stringResource(Res.string.notice_notes_imported, noteCount, checklistCount)
    UiMessage.NotesImportEmpty -> stringResource(Res.string.notice_notes_import_empty)
}

@Composable
fun formatFileMetadata(file: PickedFile, inspect: PdfInspectInfo?): String {
    val sizeText = DiskPreflight.formatBytes(file.sizeBytes)
    if (inspect == null) return sizeText
    val extra = if (inspect.isEncrypted) {
        stringResource(Res.string.label_encrypted)
    } else if (inspect.pageCount == 1) {
        stringResource(Res.string.label_single_page)
    } else {
        stringResource(Res.string.label_pages_count, inspect.pageCount)
    }
    return "$sizeText · $extra"
}
