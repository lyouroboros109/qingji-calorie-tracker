package com.jlsw.calorietracker.core.calc

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVersionComparatorTest {

    @Test
    fun `detects newer semantic versions including multi digit minor versions`() {
        assertTrue(AppVersionComparator.isNewer(remoteTag = "v0.2.0", currentVersion = "0.1.1"))
        assertTrue(AppVersionComparator.isNewer(remoteTag = "v0.10.0", currentVersion = "0.2.9"))
        assertTrue(AppVersionComparator.isNewer(remoteTag = "1.0.0", currentVersion = "0.9.9"))
        assertFalse(AppVersionComparator.isNewer(remoteTag = "v0.2.0", currentVersion = "0.2.0"))
        assertFalse(AppVersionComparator.isNewer(remoteTag = "v0.1.9", currentVersion = "0.2.0"))
    }
}
