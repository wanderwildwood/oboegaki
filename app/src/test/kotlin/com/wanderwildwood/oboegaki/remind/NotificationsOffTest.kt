package com.wanderwildwood.oboegaki.remind

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationsOffTest {

    @Test
    fun nothingIsSaidWhileTheyAreOn() {
        assertFalse(saysOff(enabled = true, sdk = 31, hasChannel = true))
        assertFalse(saysOff(enabled = true, sdk = 36, hasChannel = true))
    }

    @Test
    fun android12StartsWithThemOnSoOffWasChosen() {
        assertTrue(saysOff(enabled = false, sdk = 31, hasChannel = false))
    }

    @Test
    fun laterAndroidsHaveNotAskedUntilThereIsAChannel() {
        assertFalse(saysOff(enabled = false, sdk = 36, hasChannel = false))
        assertTrue(saysOff(enabled = false, sdk = 36, hasChannel = true))
    }
}
