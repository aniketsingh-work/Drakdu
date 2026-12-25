package io.github.aniketsinghwork.drakdu

import io.github.aniketsinghwork.drakdu.core.CompressOptions
import io.github.aniketsinghwork.drakdu.core.DeviceProfile
import io.github.aniketsinghwork.drakdu.core.DeviceTier
import io.github.aniketsinghwork.drakdu.core.DrakduException
import io.github.aniketsinghwork.drakdu.core.JobProgress
import io.github.aniketsinghwork.drakdu.core.KeyValueStore
import io.github.aniketsinghwork.drakdu.core.PasswordChars
import io.github.aniketsinghwork.drakdu.core.PdfEngine
import io.github.aniketsinghwork.drakdu.core.PdfInspectInfo
import io.github.aniketsinghwork.drakdu.core.PdfOperationResult
import io.github.aniketsinghwork.drakdu.core.PdfOutputFile
import io.github.aniketsinghwork.drakdu.core.PickedFile
import io.github.aniketsinghwork.drakdu.core.ScratchStorage
import io.github.aniketsinghwork.drakdu.core.SplitOptions
import io.github.aniketsinghwork.drakdu.platform.PlatformBridge
import io.github.aniketsinghwork.drakdu.platform.SaveResult
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.Foundation.NSDate
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDefaults
import platform.Foundation.timeIntervalSince1970

/**
 * Ensures app data, scratch, and future offline pack directories stay excluded from iCloud backups.
 */
@OptIn(ExperimentalForeignApi::class)
fun excludeFromBackup(path: String) {
    val url = NSURL.fileURLWithPath(path)
    url.setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = null)
}

class IosKeyValueStore : KeyValueStore {
    private val defaults = NSUserDefaults.standardUserDefaults
    override fun getBoolean(key: String, default: Boolean): Boolean =
        if (defaults.objectForKey(key) == null) default else defaults.boolForKey(key)

    override fun putBoolean(key: String, value: Boolean) {
        defaults.setBool(value, forKey = key)
    }

    override fun getString(key: String, default: String): String =
        defaults.stringForKey(key) ?: default

    override fun putString(key: String, value: String) {
        defaults.setObject(value, forKey = key)
    }

    override fun remove(key: String) {
        defaults.removeObjectForKey(key)
    }
}

@OptIn(ExperimentalForeignApi::class)
class IosScratchStorage : ScratchStorage {
    private val fm = NSFileManager.defaultManager
    override val rootPath: String = NSTemporaryDirectory() + "drakdu-scratch"

    init {
        fm.createDirectoryAtPath(rootPath, withIntermediateDirectories = true, attributes = null, error = null)
        excludeFromBackup(rootPath)
    }

    override fun createWorkDir(jobId: String): String {
        val path = "$rootPath/work_$jobId"
        fm.createDirectoryAtPath(path, withIntermediateDirectories = true, attributes = null, error = null)
        excludeFromBackup(path)
        return path
    }

    override fun createOutputDir(jobId: String): String {
        val path = "$rootPath/out_$jobId"
        fm.createDirectoryAtPath(path, withIntermediateDirectories = true, attributes = null, error = null)
        excludeFromBackup(path)
        return path
    }

    override fun deleteWorkDir(jobId: String) {
        fm.removeItemAtPath("$rootPath/work_$jobId", error = null)
    }

    override fun deleteOutputDir(jobId: String) {
        fm.removeItemAtPath("$rootPath/out_$jobId", error = null)
    }

    override fun sweepOrphans(): Int {
        val items = fm.contentsOfDirectoryAtPath(rootPath, error = null) ?: return 0
        var count = 0
        items.forEach { entry ->
            fm.removeItemAtPath("$rootPath/$entry", error = null)
            count++
        }
        return count
    }

    override fun usedBytes(): Long = 0L
    override fun clearAll(): Int = sweepOrphans()
}

/**
 * Compiling contract implementation for iOS. Full PDFKit + CoreGraphics engine
 * will be wired on macOS / Xcode CI.
 */
class IosPdfEngine : PdfEngine {
    private fun unsupported(): Nothing =
        throw DrakduException.PlatformUnsupported("PDFKit engine pending macOS CI")

    override suspend fun inspect(file: PickedFile, workDir: String, password: PasswordChars?): PdfInspectInfo =
        unsupported()

    override suspend fun merge(
        files: List<PickedFile>,
        jobId: String,
        workDir: String,
        outputDir: String,
        tier: DeviceTier,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = unsupported()

    override suspend fun split(
        file: PickedFile,
        options: SplitOptions,
        jobId: String,
        workDir: String,
        outputDir: String,
        password: PasswordChars?,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = unsupported()

    override suspend fun compress(
        file: PickedFile,
        options: CompressOptions,
        jobId: String,
        workDir: String,
        outputDir: String,
        tier: DeviceTier,
        password: PasswordChars?,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = unsupported()

    override suspend fun unlock(
        file: PickedFile,
        password: PasswordChars,
        jobId: String,
        workDir: String,
        outputDir: String,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = unsupported()

    override suspend fun lock(
        file: PickedFile,
        newPassword: PasswordChars,
        jobId: String,
        workDir: String,
        outputDir: String,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = unsupported()
}

class IosPlatformBridge : PlatformBridge {
    private val info = NSProcessInfo.processInfo
    override val scratchStorage: ScratchStorage = IosScratchStorage()
    override val preferences: KeyValueStore = IosKeyValueStore()
    override val pdfEngine: PdfEngine = IosPdfEngine()
    override val reducedMotion: Boolean = false
    override val deviceProfile: DeviceProfile = DeviceProfile(
        totalRamMb = (info.physicalMemory / (1024uL * 1024uL)).toLong(),
        isLowRamDevice = info.physicalMemory < 3uL * 1024uL * 1024uL * 1024uL,
        cpuCores = info.processorCount.toInt().coerceAtLeast(1),
        is64Bit = true,
        freeStorageBytes = 0L,
        platformLabel = "iOS",
    )

    private val _incomingFiles = MutableStateFlow<List<PickedFile>>(emptyList())
    override val incomingFiles: StateFlow<List<PickedFile>> = _incomingFiles.asStateFlow()

    override fun currentEpochMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()
    override fun freeStorageBytes(): Long = 0L
    override fun consumeIncomingFiles() {
        _incomingFiles.value = emptyList()
    }

    override suspend fun pickPdfFiles(allowMultiple: Boolean): List<PickedFile> = emptyList()
    override suspend fun saveOutputs(outputs: List<PdfOutputFile>): SaveResult = SaveResult.Cancelled
}
