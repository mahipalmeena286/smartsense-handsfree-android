package com.smartsense.handsfree.engine

import com.smartsense.handsfree.data.model.ScrollSettings
import com.smartsense.handsfree.data.model.ScrollState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScrollSafetyTest {

    private val ownPkg = "com.smartsense.handsfree"

    @Test
    fun packageAllowlistBlocksOwnAppSystemAndUnselectedApps() {
        val s = ScrollSettings(
            restrictToSelectedApps = true,
            allowedPackages = setOf("com.instagram.android", "com.google.android.youtube")
        )
        val home = setOf("com.google.android.apps.nexuslauncher", "com.miui.home")
        assertFalse(s.isPackageAllowed(null, ownPkg, home))
        assertFalse(s.isPackageAllowed("", ownPkg, home))
        assertFalse(s.isPackageAllowed(ownPkg, ownPkg, home))
        assertFalse(s.isPackageAllowed("com.android.systemui", ownPkg, home))
        assertFalse(s.isPackageAllowed("com.android.settings", ownPkg, home))
        assertFalse(s.isPackageAllowed("com.miui.home", ownPkg, home))
        assertFalse(s.isPackageAllowed("com.whatsapp", ownPkg, home))
        assertTrue(s.isPackageAllowed("com.instagram.android", ownPkg, home))
        assertTrue(s.isPackageAllowed("com.google.android.youtube", ownPkg, home))
    }

    @Test
    fun gesturePauseToggleDoesNotStartInfiniteScrollFromIdleOrStopped() = runTest {
        var steps = 0
        val engine = ScrollEngine(
            scope = this,
            settingsProvider = { ScrollSettings() },
            activePackageProvider = { "com.instagram.android" },
            canScrollNow = { true },
            performScrollStep = { _, _, _ -> steps++ }
        )

        engine.togglePauseResumeSafe()
        assertEquals(ScrollState.IDLE, engine.scrollState.value)
        assertEquals(0, steps)

        engine.stop()
        engine.togglePauseResumeSafe()
        assertEquals(ScrollState.STOPPED, engine.scrollState.value)
        assertEquals(0, steps)
    }

    @Test
    fun autoScrollWaitsForAllowedAppAndStopsOnExitOrScreenOff() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(dispatcher)
        var allowed = false
        var steps = 0
        val settings = ScrollSettings(restrictToSelectedApps = true, pauseOnScreenOff = true)

        val engine = ScrollEngine(
            scope = scope,
            settingsProvider = { settings },
            activePackageProvider = { if (allowed) "com.instagram.android" else ownPkg },
            canScrollNow = { allowed },
            performScrollStep = { _, _, _ -> steps++ }
        )

        // User tapped Start inside SmartSense -> waits, zero scrolls
        engine.startContinuous()
        scope.runCurrent()
        assertEquals(ScrollState.WAITING_FOR_APP, engine.scrollState.value)
        assertEquals(0, steps)

        // User opens Instagram -> starts scrolling smoothly
        allowed = true
        engine.onEnvironmentChanged()
        scope.runCurrent()
        assertEquals(ScrollState.SCROLLING, engine.scrollState.value)
        assertTrue(steps >= 1)

        // User switches back out -> immediately returns to WAITING_FOR_APP
        allowed = false
        engine.onEnvironmentChanged()
        scope.runCurrent()
        assertEquals(ScrollState.WAITING_FOR_APP, engine.scrollState.value)

        // User opens Instagram then locks phone -> pauses cleanly
        allowed = true
        engine.onEnvironmentChanged()
        scope.runCurrent()
        assertEquals(ScrollState.SCROLLING, engine.scrollState.value)

        engine.onScreenOff()
        scope.runCurrent()
        assertEquals(ScrollState.PAUSED, engine.scrollState.value)

        engine.stop()
    }

    @Test
    fun autoStopSafetyTimerStopsScrollAfterMaxMinutes() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(dispatcher)
        var nowMs = 0L
        var steps = 0
        val settings = ScrollSettings(maxAutoScrollMinutes = 1)

        val engine = ScrollEngine(
            scope = scope,
            settingsProvider = { settings },
            activePackageProvider = { "com.google.android.youtube" },
            canScrollNow = { true },
            clockMs = { nowMs },
            performScrollStep = { _, _, _ -> steps++ }
        )

        engine.startContinuous()
        scope.runCurrent()
        assertEquals(ScrollState.SCROLLING, engine.scrollState.value)

        // Jump clock past 1-minute safety timeout and advance coroutine scheduler
        nowMs = 65_000L
        dispatcher.scheduler.advanceTimeBy(3_000L)
        scope.runCurrent()
        assertEquals(ScrollState.STOPPED, engine.scrollState.value)
    }
}
