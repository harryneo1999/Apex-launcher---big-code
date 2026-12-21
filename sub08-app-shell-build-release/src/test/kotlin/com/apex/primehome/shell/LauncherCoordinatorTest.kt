package com.apex.primehome.shell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherCoordinatorTest {

    @Test
    fun `manages idempotent start resume pause stop lifecycle and catalog revisions`() {
        var hostStarts = 0
        var hostStops = 0
        var regCount = 0
        var unregCount = 0

        val bridge = object : HostLifecycleBridge {
            override fun startHostListening() { hostStarts++ }
            override fun stopHostListening() { hostStops++ }
            override fun registerReceivers() { regCount++ }
            override fun unregisterReceivers() { unregCount++ }
        }
        val coord = LauncherCoordinator(
            lifecycleBridge = bridge,
            releaseMetadata = ReleaseMetadata("1.0.0-beta.1", 2, ReleaseChannel.BETA)
        )

        coord.onStart()
        coord.onStart()
        coord.onResume()
        coord.onResume()
        assertTrue(coord.isStarted.value)
        assertTrue(coord.isResumed.value)
        assertEquals(1, hostStarts)
        assertEquals(1, regCount)

        coord.recordCatalogChange()
        assertEquals(1, coord.catalogRevision.value)

        coord.onStop()
        coord.onStop()
        assertFalse(coord.isStarted.value)
        assertFalse(coord.isResumed.value)
        assertEquals(1, hostStops)
        assertEquals(1, unregCount)
    }
}
