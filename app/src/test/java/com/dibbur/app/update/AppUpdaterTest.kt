package com.dibbur.app.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {

    @Test
    fun semverComparisonDetectsNewerReleasesAccurately() {
        assertTrue(AppUpdater.isRemoteNewer("v1.0.3", "1.0.2"))
        assertTrue(AppUpdater.isRemoteNewer("1.1.0", "1.0.9"))
        assertTrue(AppUpdater.isRemoteNewer("2.0.0", "1.9.9"))
        assertFalse(AppUpdater.isRemoteNewer("v1.0.2", "1.0.2"))
        assertFalse(AppUpdater.isRemoteNewer("1.0.1", "1.0.2"))
        assertFalse(AppUpdater.isRemoteNewer("parakeet-epoch1.5", "1.0.2"))
    }
}
