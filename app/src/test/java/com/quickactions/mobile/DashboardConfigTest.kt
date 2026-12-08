package com.quickactions.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardConfigTest {
    @Test
    fun defaultsShowEveryControl() {
        assertEquals(DashboardAction.entries.toSet(), DashboardConfig().visibleActions)
    }

    @Test
    fun togglingActionAddsAndRemovesItWithoutChangingOthers() {
        val config = DashboardConfig()
        val withoutVolume = config.toggleAction(DashboardAction.VOLUME)

        assertFalse(DashboardAction.VOLUME in withoutVolume.visibleActions)
        assertTrue(DashboardAction.BRIGHTNESS in withoutVolume.visibleActions)
        assertEquals(config, withoutVolume.toggleAction(DashboardAction.VOLUME))
    }

    @Test
    fun togglingPinnedAppAddsItOnceAndThenRemovesIt() {
        val config = DashboardConfig().toggleApp("com.example.reader")

        assertEquals(listOf("com.example.reader"), config.pinnedApps)
        assertEquals(config, config.toggleApp("com.example.reader").toggleApp("com.example.reader"))
        assertEquals(emptyList<String>(), config.toggleApp("com.example.reader").pinnedApps)
    }

    @Test
    fun volumeWidgetMutesActiveVolumeAndRestoresLastLevel() {
        assertEquals(0, nextMediaVolume(currentVolume = 4, maxVolume = 15, lastNonZeroVolume = 4))
        assertEquals(4, nextMediaVolume(currentVolume = 0, maxVolume = 15, lastNonZeroVolume = 4))
    }

    @Test
    fun volumeWidgetClampsRestoredLevelToDeviceRange() {
        assertEquals(1, nextMediaVolume(currentVolume = 0, maxVolume = 10, lastNonZeroVolume = 0))
        assertEquals(10, nextMediaVolume(currentVolume = 0, maxVolume = 10, lastNonZeroVolume = 20))
    }

    @Test
    fun volumeWidgetDoesNotAttemptChangesWhenDeviceHasNoVolumeSteps() {
        assertEquals(0, nextMediaVolume(currentVolume = 0, maxVolume = 0, lastNonZeroVolume = 5))
    }

    @Test
    fun volumeWidgetButtonsAdjustOneStepAndRespectDeviceLimits() {
        assertEquals(5, adjustMediaVolume(currentVolume = 4, maxVolume = 15, direction = 1))
        assertEquals(3, adjustMediaVolume(currentVolume = 4, maxVolume = 15, direction = -1))
        assertEquals(0, adjustMediaVolume(currentVolume = 0, maxVolume = 15, direction = -1))
        assertEquals(15, adjustMediaVolume(currentVolume = 15, maxVolume = 15, direction = 1))
    }

    @Test
    fun callModeWidgetCyclesRingVibrateSilentAndBack() {
        assertEquals(CallRingerMode.VIBRATE, nextCallRingerMode(CallRingerMode.NORMAL))
        assertEquals(CallRingerMode.SILENT, nextCallRingerMode(CallRingerMode.VIBRATE))
        assertEquals(CallRingerMode.NORMAL, nextCallRingerMode(CallRingerMode.SILENT))
    }
}
