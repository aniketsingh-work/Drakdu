package io.github.aniketsinghwork.drakdu

import io.github.aniketsinghwork.drakdu.core.DeviceProfile
import io.github.aniketsinghwork.drakdu.core.KeyValueStore
import io.github.aniketsinghwork.drakdu.core.PackBlobStore
import io.github.aniketsinghwork.drakdu.core.ScratchStorage
import java.io.File
import java.lang.management.ManagementFactory
import java.util.prefs.Preferences

class FileScratchStorage(rootDir: File) : ScratchStorage {
    private val root: File = rootDir.apply { mkdirs() }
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
        val removed = sweepOrphans()
        workRoot.mkdirs()
        outputRoot.mkdirs()
        return removed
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

class FilePackBlobStore(private val rootDir: File) : PackBlobStore {
    init {
        rootDir.mkdirs()
    }

    private fun targetFile(packId: String): File {
        val safe = packId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(rootDir, "$safe.articles.json").canonicalFile
        val rootCanonical = rootDir.canonicalFile
        require(file.parentFile == rootCanonical) { "Unsafe pack path" }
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

class JavaPrefsKeyValueStore(nodeName: String = "io.github.aniketsinghwork.drakdu") : KeyValueStore {
    private val prefs: Preferences = Preferences.userRoot().node(nodeName)

    override fun getBoolean(key: String, default: Boolean): Boolean = prefs.getBoolean(key, default)
    override fun putBoolean(key: String, value: Boolean) {
        prefs.putBoolean(key, value)
        prefs.flush()
    }

    override fun getString(key: String, default: String): String = prefs.get(key, default)
    override fun putString(key: String, value: String) {
        prefs.put(key, value)
        prefs.flush()
    }

    override fun remove(key: String) {
        prefs.remove(key)
        prefs.flush()
    }
}

object DesktopDeviceProbe {
    fun profile(storageDir: File): DeviceProfile {
        val ramMb = runCatching {
            val bean = ManagementFactory.getOperatingSystemMXBean()
            val sunBean = bean as? com.sun.management.OperatingSystemMXBean
            val bytes = sunBean?.totalMemorySize ?: run {
                val method = bean.javaClass.getMethod("getTotalMemorySize")
                method.isAccessible = true
                method.invoke(bean) as Long
            }
            bytes / (1024L * 1024L)
        }.getOrElse {
            Runtime.getRuntime().maxMemory() / (1024L * 1024L)
        }
        val arch = System.getProperty("os.arch").orEmpty()
        val osName = System.getProperty("os.name").orEmpty()
        val is64Bit = arch.contains("64")
        return DeviceProfile(
            totalRamMb = ramMb.coerceAtLeast(512L),
            isLowRamDevice = ramMb in 1L until 3072L,
            cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            is64Bit = is64Bit,
            freeStorageBytes = storageDir.usableSpace.coerceAtLeast(0L),
            platformLabel = "$osName ($arch)",
        )
    }
}
