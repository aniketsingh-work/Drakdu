package io.github.aniketsinghwork.drakdu.core

import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

private class FakeScratchStorage : ScratchStorage {
    override val rootPath: String = "/fake"
    val activeWork = mutableSetOf<String>()
    val activeOut = mutableSetOf<String>()

    override fun createWorkDir(jobId: String): String = "/fake/work/$jobId".also { activeWork.add(jobId) }
    override fun createOutputDir(jobId: String): String = "/fake/out/$jobId".also { activeOut.add(jobId) }
    override fun deleteWorkDir(jobId: String) { activeWork.remove(jobId) }
    override fun deleteOutputDir(jobId: String) { activeOut.remove(jobId) }
    override fun sweepOrphans(): Int = (activeWork.size + activeOut.size).also { activeWork.clear(); activeOut.clear() }
    override fun usedBytes(): Long = 0L
    override fun clearAll(): Int = sweepOrphans()
}

class JobQueueTest {
    @Test
    fun rejectsInsufficientSpaceBeforeCreatingDirs() = runTest {
        val scratch = FakeScratchStorage()
        val queue = JobQueue(scratch) { 50L * 1024L * 1024L }

        assertFailsWith<DrakduException.InsufficientSpace> {
            queue.runHeavyJob("merge", listOf(10L * 1024L * 1024L)) { _, _, _, _ -> "never" }
        }
        assertTrue(scratch.activeWork.isEmpty())
        assertTrue(scratch.activeOut.isEmpty())
    }

    @Test
    fun wipesWorkDirOnSuccessAndFailureAndSerializesJobs() = runTest {
        val scratch = FakeScratchStorage()
        val queue = JobQueue(scratch) { 10L * 1024L * 1024L * 1024L }
        var concurrent = 0
        var maxConcurrent = 0

        val job1 = async {
            queue.runHeavyJob("j1", listOf(1024L)) { id, _, _, _ ->
                concurrent++
                maxConcurrent = maxOf(maxConcurrent, concurrent)
                delay(20)
                concurrent--
                id
            }
        }
        val job2 = async {
            queue.runHeavyJob("j2", listOf(1024L)) { id, _, _, _ ->
                concurrent++
                maxConcurrent = maxOf(maxConcurrent, concurrent)
                delay(10)
                concurrent--
                id
            }
        }

        val id1 = job1.await()
        val id2 = job2.await()
        assertEquals(1, maxConcurrent)
        assertTrue(scratch.activeWork.isEmpty())
        assertEquals(setOf(id1, id2), scratch.activeOut)

        queue.releaseJobOutputs(id1)
        queue.releaseJobOutputs(id2)
        assertTrue(scratch.activeOut.isEmpty())

        assertFailsWith<IllegalStateException> {
            queue.runHeavyJob("fail", listOf(1024L)) { _, _, _, _ ->
                error("boom")
            }
        }
        assertTrue(scratch.activeWork.isEmpty())
        assertTrue(scratch.activeOut.isEmpty())
    }
}
