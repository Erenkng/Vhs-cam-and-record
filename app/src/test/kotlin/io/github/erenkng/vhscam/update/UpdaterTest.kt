package io.github.erenkng.vhscam.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdaterTest {
    @Test
    fun onlyALaterVersionIsAnUpdate() {
        assertTrue(Updater.isNewer("1.5", "1.4"))
        assertTrue(Updater.isNewer("v1.4.1", "1.4"))
        assertTrue(Updater.isNewer("1.10", "1.9"))
        assertFalse(Updater.isNewer("1.4", "1.4"))
        assertFalse(Updater.isNewer("1.4", "1.5"))
        assertFalse(Updater.isNewer("1.4.0", "1.4"))
    }
}
