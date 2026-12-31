package com.andrerinas.openheadunit.connection.blink

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** CarLink: when the host is asked to make the phone's hands-free link again. */
class BlinkPhoneSilentTest {
    private fun ask(openFor: Long = BlinkAaCarrier.PHONE_SILENT_MS, asked: Boolean = false, seen: Boolean = false, up: Boolean = false) =
        BlinkAaCarrier.askForPhone(openFor, asked, seen, up)

    @Test fun onceAfterTheWaitAndOnlyWhileNoPhoneShowedUp() {
        assertFalse(ask(openFor = BlinkAaCarrier.PHONE_SILENT_MS - 1))
        assertTrue(ask())
        assertFalse(ask(asked = true))
        assertFalse(ask(seen = true))
        assertFalse(ask(up = true))
    }
}
