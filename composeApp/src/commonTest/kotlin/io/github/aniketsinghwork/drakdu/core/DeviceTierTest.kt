package io.github.aniketsinghwork.drakdu.core

import kotlin.test.Test
import kotlin.test.assertEquals

class DeviceTierTest {
    private val gb = 1024L * 1024L * 1024L

    @Test
    fun classifiesLowRamDeviceAsLite() {
        val profile = DeviceProfile(
            totalRamMb = 4096,
            isLowRamDevice = true,
            cpuCores = 4,
            is64Bit = true,
            freeStorageBytes = 10 * gb,
            platformLabel = "test",
        )
        assertEquals(DeviceTier.LITE, DeviceTierClassifier.classify(profile))
    }

    @Test
    fun classifies32BitOrTightStorageAsLite() {
        val arm32 = DeviceProfile(4096, false, 4, false, 8 * gb, "test")
        val tight = DeviceProfile(6144, false, 8, true, 500L * 1024L * 1024L, "test")
        val smallRam = DeviceProfile(2048, false, 4, true, 8 * gb, "test")
        assertEquals(DeviceTier.LITE, DeviceTierClassifier.classify(arm32))
        assertEquals(DeviceTier.LITE, DeviceTierClassifier.classify(tight))
        assertEquals(DeviceTier.LITE, DeviceTierClassifier.classify(smallRam))
    }

    @Test
    fun classifiesMidRangeAsBalanced() {
        val profile = DeviceProfile(4096, false, 8, true, 3 * gb, "test")
        assertEquals(DeviceTier.BALANCED, DeviceTierClassifier.classify(profile))
    }

    @Test
    fun classifiesHighSpecAsPro() {
        val profile = DeviceProfile(8192, false, 8, true, 20 * gb, "test")
        assertEquals(DeviceTier.PRO, DeviceTierClassifier.classify(profile))
    }
}
