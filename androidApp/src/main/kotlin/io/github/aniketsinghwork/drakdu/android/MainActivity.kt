package io.github.aniketsinghwork.drakdu.android

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import io.github.aniketsinghwork.drakdu.platform.AndroidBackInterceptor
import io.github.aniketsinghwork.drakdu.AndroidDeviceProbe
import io.github.aniketsinghwork.drakdu.AndroidPackBlobStore
import io.github.aniketsinghwork.drakdu.AndroidPdfEngine
import io.github.aniketsinghwork.drakdu.AndroidPhotoEngine
import io.github.aniketsinghwork.drakdu.AndroidScratchStorage
import io.github.aniketsinghwork.drakdu.DrakduApp
import io.github.aniketsinghwork.drakdu.SharedPrefsKeyValueStore
import io.github.aniketsinghwork.drakdu.core.DeviceProfile
import io.github.aniketsinghwork.drakdu.core.KeyValueStore
import io.github.aniketsinghwork.drakdu.core.PackBlobStore
import io.github.aniketsinghwork.drakdu.core.PdfEngine
import io.github.aniketsinghwork.drakdu.core.PdfOutputFile
import io.github.aniketsinghwork.drakdu.core.PhotoEngine
import io.github.aniketsinghwork.drakdu.core.PickedFile
import io.github.aniketsinghwork.drakdu.core.ScratchStorage
import io.github.aniketsinghwork.drakdu.platform.PlatformBridge
import io.github.aniketsinghwork.drakdu.platform.SaveResult
import io.github.aniketsinghwork.drakdu.platform.mimeTypeForFileName
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

private data class SaveDocRequest(val suggestedName: String, val mimeType: String)

private class CreateDocumentWithMimeContract : ActivityResultContract<SaveDocRequest, Uri?>() {
    override fun createIntent(context: Context, input: SaveDocRequest): Intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = input.mimeType
            putExtra(Intent.EXTRA_TITLE, input.suggestedName)
        }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        if (resultCode == Activity.RESULT_OK) intent?.data else null
}

class MainActivity : ComponentActivity() {

    private var pendingPick: CancellableContinuation<List<PickedFile>>? = null
    private var pendingPackPick: CancellableContinuation<PickedFile?>? = null
    private var pendingTextPick: CancellableContinuation<PickedFile?>? = null
    private var pendingDocxPick: CancellableContinuation<PickedFile?>? = null
    private var pendingAnyPick: CancellableContinuation<PickedFile?>? = null
    private var pendingImagePick: CancellableContinuation<List<PickedFile>>? = null
    private var pendingSaveSingle: Pair<PdfOutputFile, CancellableContinuation<SaveResult>>? = null
    private var pendingSaveBytes: Triple<String, ByteArray, CancellableContinuation<SaveResult>>? = null
    private var pendingSaveTree: Pair<List<PdfOutputFile>, CancellableContinuation<SaveResult>>? = null

    private val incomingFlow = MutableStateFlow<List<PickedFile>>(emptyList())

    private val pickPackLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val cont = pendingPackPick.also { pendingPackPick = null } ?: return@registerForActivityResult
        cont.resume(uri?.let { AndroidDeviceProbe.resolvePickedFile(this, it) })
    }

    private val pickTextLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val cont = pendingTextPick.also { pendingTextPick = null } ?: return@registerForActivityResult
        cont.resume(uri?.let { AndroidDeviceProbe.resolvePickedFile(this, it) })
    }

    private val pickDocxLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val cont = pendingDocxPick.also { pendingDocxPick = null } ?: return@registerForActivityResult
        cont.resume(uri?.let { AndroidDeviceProbe.resolvePickedFile(this, it) })
    }

    private val pickAnyLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val cont = pendingAnyPick.also { pendingAnyPick = null } ?: return@registerForActivityResult
        cont.resume(uri?.let { AndroidDeviceProbe.resolvePickedFile(this, it) })
    }

    private val pickImagesSingleLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val cont = pendingImagePick.also { pendingImagePick = null } ?: return@registerForActivityResult
        cont.resume(if (uri == null) emptyList() else listOf(AndroidDeviceProbe.resolvePickedFile(this, uri)))
    }

    private val pickImagesMultiLauncher = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        val cont = pendingImagePick.also { pendingImagePick = null } ?: return@registerForActivityResult
        cont.resume(uris.map { AndroidDeviceProbe.resolvePickedFile(this, it) })
    }

    private val pickSingleLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val cont = pendingPick.also { pendingPick = null } ?: return@registerForActivityResult
        if (uri == null) {
            cont.resume(emptyList())
        } else {
            cont.resume(listOf(AndroidDeviceProbe.resolvePickedFile(this, uri)))
        }
    }

    private val pickMultipleLauncher = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        val cont = pendingPick.also { pendingPick = null } ?: return@registerForActivityResult
        cont.resume(uris.map { AndroidDeviceProbe.resolvePickedFile(this, it) })
    }

    private val createDocumentLauncher = registerForActivityResult(
        CreateDocumentWithMimeContract(),
    ) { uri ->
        val pendingSingle = pendingSaveSingle.also { pendingSaveSingle = null }
        val pendingBytes = pendingSaveBytes.also { pendingSaveBytes = null }
        val appResolver = applicationContext.contentResolver
        if (pendingBytes != null) {
            val (name, bytes, cont) = pendingBytes
            if (uri == null) {
                if (cont.isActive) cont.resume(SaveResult.Cancelled)
                return@registerForActivityResult
            }
            lifecycleScope.launch(Dispatchers.IO + NonCancellable) {
                val ok = runCatching {
                    appResolver.openOutputStream(uri)?.use { out -> out.write(bytes) }
                        ?: error("Output stream unavailable")
                }
                if (cont.isActive) {
                    cont.resume(
                        if (ok.isSuccess) SaveResult.Saved(1, name)
                        else SaveResult.Failed(ok.exceptionOrNull()?.message ?: "Write error"),
                    )
                }
            }
            return@registerForActivityResult
        }
        val (output, cont) = pendingSingle ?: return@registerForActivityResult
        if (uri == null) {
            if (cont.isActive) cont.resume(SaveResult.Cancelled)
            return@registerForActivityResult
        }
        lifecycleScope.launch(Dispatchers.IO + NonCancellable) {
            val ok = runCatching {
                appResolver.openOutputStream(uri)?.use { out ->
                    File(output.stagingPath).inputStream().use { input ->
                        input.copyTo(out, bufferSize = 32 * 1024)
                    }
                } ?: error("Output stream unavailable")
            }
            if (cont.isActive) {
                cont.resume(
                    if (ok.isSuccess) SaveResult.Saved(1, output.suggestedName)
                    else SaveResult.Failed(ok.exceptionOrNull()?.message ?: "Write error"),
                )
            }
        }
    }

    private val openTreeLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        val pending = pendingSaveTree.also { pendingSaveTree = null } ?: return@registerForActivityResult
        val (outputs, cont) = pending
        if (treeUri == null) {
            if (cont.isActive) cont.resume(SaveResult.Cancelled)
            return@registerForActivityResult
        }
        val appResolver = applicationContext.contentResolver
        lifecycleScope.launch(Dispatchers.IO + NonCancellable) {
            val createdUris = mutableListOf<Uri>()
            val result = runCatching {
                val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
                val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
                outputs.forEach { output ->
                    val created = DocumentsContract.createDocument(
                        appResolver,
                        parentDocUri,
                        mimeTypeForFileName(output.suggestedName),
                        output.suggestedName,
                    ) ?: error("Could not create ${output.suggestedName}")
                    createdUris.add(created)
                    appResolver.openOutputStream(created)?.use { out ->
                        File(output.stagingPath).inputStream().use { input ->
                            input.copyTo(out, bufferSize = 32 * 1024)
                        }
                    } ?: error("Output stream unavailable")
                }
            }
            if (result.isFailure) {
                createdUris.forEach { created ->
                    runCatching { DocumentsContract.deleteDocument(appResolver, created) }
                }
            }
            if (cont.isActive) {
                cont.resume(
                    if (result.isSuccess) SaveResult.Saved(outputs.size, treeUri.lastPathSegment ?: "folder")
                    else SaveResult.Failed(result.exceptionOrNull()?.message ?: "Write error"),
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val consumed = AndroidBackInterceptor.activeHandler?.invoke() ?: false
                    if (!consumed) {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                        isEnabled = true
                    }
                }
            },
        )
        handleIncomingIntent(intent)

        val bridge = object : PlatformBridge {
            private val appCtx = applicationContext
            override val deviceProfile: DeviceProfile = AndroidDeviceProbe.profile(appCtx)
            override val scratchStorage: ScratchStorage = AndroidScratchStorage(appCtx)
            override val preferences: KeyValueStore = SharedPrefsKeyValueStore(appCtx)
            override val packBlobStore: PackBlobStore = AndroidPackBlobStore(appCtx)
            override val pdfEngine: PdfEngine = AndroidPdfEngine(appCtx)
            override val photoEngine: PhotoEngine = AndroidPhotoEngine(appCtx)
            override val reducedMotion: Boolean
                get() = AndroidDeviceProbe.reducedMotion(appCtx)
            override val incomingFiles: StateFlow<List<PickedFile>> = incomingFlow.asStateFlow()

            override fun currentEpochMillis(): Long = System.currentTimeMillis()
            override fun freeStorageBytes(): Long = AndroidDeviceProbe.freeStorageBytes(appCtx)
            override fun consumeIncomingFiles() {
                incomingFlow.value = emptyList()
            }

            override suspend fun pickPdfFiles(allowMultiple: Boolean): List<PickedFile> =
                withContext(Dispatchers.Main) {
                    suspendCancellableCoroutine { cont ->
                        pendingPick = cont
                        if (allowMultiple) {
                            pickMultipleLauncher.launch(arrayOf("application/pdf"))
                        } else {
                            pickSingleLauncher.launch(arrayOf("application/pdf"))
                        }
                        cont.invokeOnCancellation { pendingPick = null }
                    }
                }

            override suspend fun pickPackFile(): PickedFile? =
                withContext(Dispatchers.Main) {
                    suspendCancellableCoroutine { cont ->
                        pendingPackPick = cont
                        pickPackLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
                        cont.invokeOnCancellation { pendingPackPick = null }
                    }
                }

            override suspend fun readSmallTextFile(file: PickedFile, maxBytes: Int): String? =
                withContext(Dispatchers.IO) {
                    if (file.sizeBytes > maxBytes.toLong()) return@withContext null
                    runCatching {
                        val uri = file.uriOrPath.toUri()
                        contentResolver.openInputStream(uri)?.use { stream ->
                            val buf = java.io.ByteArrayOutputStream()
                            val chunk = ByteArray(8192)
                            var total = 0
                            while (true) {
                                val read = stream.read(chunk)
                                if (read <= 0) break
                                total += read
                                if (total > maxBytes) return@use null
                                buf.write(chunk, 0, read)
                            }
                            buf.toString(Charsets.UTF_8.name())
                        }
                    }.getOrNull()
                }

            override suspend fun pickAnyFile(): PickedFile? =
                withContext(Dispatchers.Main) {
                    suspendCancellableCoroutine { cont ->
                        pendingAnyPick = cont
                        pickAnyLauncher.launch(arrayOf("*/*"))
                        cont.invokeOnCancellation { pendingAnyPick = null }
                    }
                }

            override suspend fun pickImageFiles(allowMultiple: Boolean): List<PickedFile> =
                withContext(Dispatchers.Main) {
                    suspendCancellableCoroutine { cont ->
                        pendingImagePick = cont
                        if (allowMultiple) {
                            pickImagesMultiLauncher.launch(arrayOf("image/*"))
                        } else {
                            pickImagesSingleLauncher.launch(arrayOf("image/*"))
                        }
                        cont.invokeOnCancellation { pendingImagePick = null }
                    }
                }

            override suspend fun readFileBytes(file: PickedFile, maxBytes: Int): ByteArray? =
                withContext(Dispatchers.IO) {
                    if (file.sizeBytes > maxBytes.toLong()) return@withContext null
                    runCatching {
                        val uri = file.uriOrPath.toUri()
                        val stream = if (uri.scheme == "file" && uri.path != null) {
                            File(uri.path!!).inputStream()
                        } else {
                            contentResolver.openInputStream(uri)
                        }
                        stream?.use { input ->
                            val buf = java.io.ByteArrayOutputStream()
                            val chunk = ByteArray(16 * 1024)
                            var total = 0
                            while (true) {
                                val read = input.read(chunk)
                                if (read <= 0) break
                                total += read
                                if (total > maxBytes) return@use null
                                buf.write(chunk, 0, read)
                            }
                            buf.toByteArray()
                        }
                    }.getOrNull()
                }

            override suspend fun openExternalFile(file: PickedFile, mimeType: String): Boolean =
                withContext(Dispatchers.Main) {
                    runCatching {
                        val uri = file.uriOrPath.toUri()
                        if (uri.scheme != "content") return@runCatching false
                        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, mimeType)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        startActivity(viewIntent)
                        true
                    }.getOrDefault(false)
                }

            override suspend fun pickTextFile(): PickedFile? =
                withContext(Dispatchers.Main) {
                    suspendCancellableCoroutine { cont ->
                        pendingTextPick = cont
                        pickTextLauncher.launch(arrayOf("text/markdown", "text/plain", "*/*"))
                        cont.invokeOnCancellation { pendingTextPick = null }
                    }
                }

            override suspend fun pickDocxFile(): PickedFile? =
                withContext(Dispatchers.Main) {
                    suspendCancellableCoroutine { cont ->
                        pendingDocxPick = cont
                        pickDocxLauncher.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "*/*",
                            ),
                        )
                        cont.invokeOnCancellation { pendingDocxPick = null }
                    }
                }

            override suspend fun saveBytesFile(suggestedName: String, mimeType: String, bytes: ByteArray): SaveResult =
                withContext(Dispatchers.Main) {
                    if (pendingSaveBytes != null || pendingSaveSingle != null || pendingSaveTree != null) {
                        return@withContext SaveResult.Failed("Save already in progress")
                    }
                    suspendCancellableCoroutine<SaveResult> { cont ->
                        pendingSaveBytes = Triple(suggestedName, bytes, cont)
                        createDocumentLauncher.launch(SaveDocRequest(suggestedName, mimeType))
                        cont.invokeOnCancellation {
                            if (pendingSaveBytes?.third === cont) pendingSaveBytes = null
                        }
                    }
                }

            override suspend fun saveOutputs(outputs: List<PdfOutputFile>): SaveResult =
                withContext(Dispatchers.Main) {
                    if (outputs.isEmpty()) return@withContext SaveResult.Cancelled
                    if (pendingSaveBytes != null || pendingSaveSingle != null || pendingSaveTree != null) {
                        return@withContext SaveResult.Failed("Save already in progress")
                    }
                    suspendCancellableCoroutine<SaveResult> { cont ->
                        if (outputs.size == 1) {
                            val single = outputs.first()
                            pendingSaveSingle = single to cont
                            createDocumentLauncher.launch(
                                SaveDocRequest(single.suggestedName, mimeTypeForFileName(single.suggestedName)),
                            )
                            cont.invokeOnCancellation {
                                if (pendingSaveSingle?.second === cont) pendingSaveSingle = null
                            }
                        } else {
                            pendingSaveTree = outputs to cont
                            openTreeLauncher.launch(null)
                            cont.invokeOnCancellation {
                                if (pendingSaveTree?.second === cont) pendingSaveTree = null
                            }
                        }
                    }
                }
        }

        setContent {
            DrakduApp(bridge)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val uris = mutableListOf<Uri>()
        when (intent.action) {
            Intent.ACTION_VIEW -> intent.data?.let(uris::add)
            Intent.ACTION_SEND -> {
                val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                uri?.let(uris::add)
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                }
                if (list != null) uris.addAll(list)
            }
        }
        if (uris.isNotEmpty()) {
            incomingFlow.value = uris.map { AndroidDeviceProbe.resolvePickedFile(this, it) }
        }
    }
}
