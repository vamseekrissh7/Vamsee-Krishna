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
}
