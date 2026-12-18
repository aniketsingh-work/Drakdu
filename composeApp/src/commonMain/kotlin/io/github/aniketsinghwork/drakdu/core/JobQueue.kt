package io.github.aniketsinghwork.drakdu.core

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

interface ScratchStorage {
    val rootPath: String
    fun createWorkDir(jobId: String): String
    fun createOutputDir(jobId: String): String
    fun deleteWorkDir(jobId: String)
    fun deleteOutputDir(jobId: String)
    fun sweepOrphans(): Int
    fun usedBytes(): Long
    fun clearAll(): Int
}

sealed interface JobQueueState {
    data object Idle : JobQueueState
    data class Running(val jobId: String, val toolId: String, val progress: JobProgress) : JobQueueState
}

/**
 * Single heavy job queue enforcing concurrency = 1, pre-flight disk check,
 * deterministic work-directory wipe in finally, and cooperative cancellation.
 */
class JobQueue(
    private val scratchStorage: ScratchStorage,
    private val freeSpaceProvider: () -> Long,
) {
    private val mutex = Mutex()
    private var activeCoroutineJob: Job? = null
    private var nextSeq: Long = 1L

    private val _state = MutableStateFlow<JobQueueState>(JobQueueState.Idle)
    val state: StateFlow<JobQueueState> = _state.asStateFlow()

    fun cancelCurrent() {
        activeCoroutineJob?.cancel()
    }

    suspend fun <T> runHeavyJob(
        toolId: String,
        inputSizesBytes: List<Long>,
        block: suspend (
            jobId: String,
            workDir: String,
            outputDir: String,
            onProgress: (JobProgress) -> Unit,
        ) -> T,
    ): T = mutex.withLock {
        val preflight = DiskPreflight.check(inputSizesBytes, freeSpaceProvider())
        if (preflight is PreflightResult.InsufficientSpace) {
            throw DrakduException.InsufficientSpace(
                requiredBytes = preflight.requiredBytes,
                freeBytes = preflight.freeBytes,
                shortfallBytes = preflight.shortfallBytes,
            )
        }

        val jobId = "job-${nextSeq++}"
        val workDir = scratchStorage.createWorkDir(jobId)
        val outputDir = scratchStorage.createOutputDir(jobId)
        val thisJob = currentCoroutineContext()[Job]
        activeCoroutineJob = thisJob
        _state.value = JobQueueState.Running(
            jobId = jobId,
            toolId = toolId,
            progress = JobProgress(0f, JobStage.PREPARING),
        )

        var succeeded = false
        try {
            val result = block(jobId, workDir, outputDir) { progress ->
                _state.value = JobQueueState.Running(jobId, toolId, progress)
            }
            succeeded = true
            return@withLock result
        } catch (cancel: CancellationException) {
            throw DrakduException.Cancelled()
        } finally {
            withContext(NonCancellable) {
                scratchStorage.deleteWorkDir(jobId)
                if (!succeeded) {
                    scratchStorage.deleteOutputDir(jobId)
                }
                if (activeCoroutineJob === thisJob) {
                    activeCoroutineJob = null
                }
                _state.value = JobQueueState.Idle
            }
        }
    }

    fun releaseJobOutputs(jobId: String) {
        scratchStorage.deleteOutputDir(jobId)
    }
}
