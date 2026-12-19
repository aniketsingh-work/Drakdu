package io.github.aniketsinghwork.drakdu

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import android.provider.OpenableColumns
import android.provider.Settings
import android.net.Uri
import io.github.aniketsinghwork.drakdu.core.DeviceProfile
import io.github.aniketsinghwork.drakdu.core.KeyValueStore
import io.github.aniketsinghwork.drakdu.core.PackBlobStore
import io.github.aniketsinghwork.drakdu.core.PickedFile
import io.github.aniketsinghwork.drakdu.core.ScratchStorage
import java.io.File
import java.util.UUID

class AndroidScratchStorage(context: Context) : ScratchStorage {
    private val root: File = File(context.cacheDir, "drakdu-scratch").apply { mkdirs() }
    private val workRoot: File = File(root, "work").apply { mkdirs() }
    private val outputRoot: File = File(root, "out").apply { mkdirs() }

    override val rootPath: String
        get() = root.absolutePath

    override fun createWorkDir(jobId: String): String {
        val dir = File(workRoot, safeSegment(jobId))
        if (dir.exists()) dir.deleteRecursively()
        dir.mkdirs()
        return dir.absolutePath
    }

    override fun createOutputDir(jobId: String): String {
        val dir = File(outputRoot, safeSegment(jobId))
        if (dir.exists()) dir.deleteRecursively()
        dir.mkdirs()
        return dir.absolutePath
    }

    override fun deleteWorkDir(jobId: String) {
        File(workRoot, safeSegment(jobId)).deleteRecursively()
    }

    override fun deleteOutputDir(jobId: String) {
        File(outputRoot, safeSegment(jobId)).deleteRecursively()
    }

    override fun sweepOrphans(): Int {
        var removed = 0
        for (parent in listOf(workRoot, outputRoot)) {
            parent.listFiles()?.forEach { child ->
                if (child.deleteRecursively()) removed++
            }
        }
        return removed
    }

    override fun usedBytes(): Long = directorySize(workRoot) + directorySize(outputRoot)

    override fun clearAll(): Int {
        val count = sweepOrphans()
        workRoot.mkdirs()
        outputRoot.mkdirs()
        return count
    }

    private fun safeSegment(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "job" }

    private fun directorySize(dir: File): Long {
        if (!dir.exists()) return 0L
        var total = 0L
        dir.walkTopDown().forEach { f ->
            if (f.isFile) total += f.length()
        }
        return total
    }
}

class AndroidPackBlobStore(context: Context) : PackBlobStore {
    private val rootDir = File(context.noBackupFilesDir, "drakdu-packs").apply { mkdirs() }

    private fun targetFile(packId: String): File {
        val safe = packId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(rootDir, "$safe.articles.json").canonicalFile
        require(file.parentFile == rootDir.canonicalFile) { "Unsafe pack path" }
        return file
    }

    override fun writePayload(packId: String, payloadJson: String) {
        rootDir.mkdirs()
        targetFile(packId).writeText(payloadJson, Charsets.UTF_8)
    }

    override fun readPayload(packId: String): String? =
        runCatching { targetFile(packId).takeIf { it.isFile }?.readText(Charsets.UTF_8) }.getOrNull()

    override fun deletePayload(packId: String) {
        runCatching { targetFile(packId).delete() }
    }
}

class SharedPrefsKeyValueStore(context: Context) : KeyValueStore {
    private val prefs = context.getSharedPreferences("drakdu_prefs", Context.MODE_PRIVATE)

    override fun getBoolean(key: String, default: Boolean): Boolean = prefs.getBoolean(key, default)
    override fun putBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    override fun getString(key: String, default: String): String = prefs.getString(key, default) ?: default
    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    override fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }
}

object AndroidDeviceProbe {
    fun freeStorageBytes(context: Context): Long = runCatching {
        val stat = StatFs(context.filesDir.absolutePath)
        stat.availableBytes.coerceAtLeast(0L)
    }.getOrDefault(0L)

    fun reducedMotion(context: Context): Boolean = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }.getOrDefault(false)

    fun profile(context: Context): DeviceProfile {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        val ramMb = (info.totalMem / (1024L * 1024L)).coerceAtLeast(512L)
        val is64Bit = Build.SUPPORTED_64_BIT_ABIS.isNotEmpty()
        val abi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
        return DeviceProfile(
            totalRamMb = ramMb,
            isLowRamDevice = am?.isLowRamDevice ?: (ramMb < 3072L),
            cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            is64Bit = is64Bit,
            freeStorageBytes = freeStorageBytes(context),
            platformLabel = "Android ${Build.VERSION.RELEASE} ($abi)",
        )
    }

    fun resolvePickedFile(context: Context, uri: Uri): PickedFile {
        var displayName = "document.pdf"
        var sizeBytes = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        displayName = cursor.getString(nameIdx)
                    }
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                    }
                }
            }
        }
        return PickedFile(
            id = UUID.randomUUID().toString(),
            displayName = displayName,
            sizeBytes = sizeBytes,
            uriOrPath = uri.toString(),
        )
    }
}
