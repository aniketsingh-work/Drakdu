package io.github.aniketsinghwork.drakdu.platform

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

@Composable
actual fun DrakduBackHandler(enabled: Boolean, onBack: () -> Unit) {
    val currentOnBack by rememberUpdatedState(onBack)
    DisposableEffect(enabled) {
        if (enabled) {
            AndroidBackInterceptor.activeHandler = {
                currentOnBack()
                true
            }
        } else {
            AndroidBackInterceptor.activeHandler = null
        }
        onDispose {
            AndroidBackInterceptor.activeHandler = null
        }
    }
}

object AndroidBackInterceptor {
    @Volatile
    var activeHandler: (() -> Boolean)? = null
}

actual fun decodeImageBytes(bytes: ByteArray): ImageBitmap? = runCatching {
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}.getOrNull()
