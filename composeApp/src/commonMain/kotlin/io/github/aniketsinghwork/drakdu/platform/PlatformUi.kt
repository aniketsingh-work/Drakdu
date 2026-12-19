package io.github.aniketsinghwork.drakdu.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

/**
 * Intercepts hardware/gesture back navigation on Android. No-op on Desktop/iOS.
 */
@Composable
expect fun DrakduBackHandler(enabled: Boolean, onBack: () -> Unit)

/**
 * Decodes PNG/JPEG bytes into a Compose [ImageBitmap] for real PDF page thumbnails and viewer previews.
 */
expect fun decodeImageBytes(bytes: ByteArray): ImageBitmap?
