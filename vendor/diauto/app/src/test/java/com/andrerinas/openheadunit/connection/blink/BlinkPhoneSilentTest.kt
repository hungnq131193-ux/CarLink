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

    /** Two readers on one port take turns; the answers that go missing show the second one. */
    @Test fun aSecondReaderShowsByTheAnswersItTook() {
        assertTrue(BlinkAaCarrier.portShared(asked = 10, answered = 5))
        assertTrue(BlinkAaCarrier.portShared(asked = 10, answered = 1))
        assertFalse("alone", BlinkAaCarrier.portShared(asked = 10, answered = 10))
        assertFalse("one lost line", BlinkAaCarrier.portShared(asked = 10, answered = 9))
        assertFalse("a daemon that does not answer this", BlinkAaCarrier.portShared(asked = 10, answered = 0))
        assertTrue(BlinkAutoLine.parse("db0011aabbccdd") === BlinkAutoLine.Event.ModuleAddress)
        assertTrue("half a line", BlinkAutoLine.parse("DB0011AA") is BlinkAutoLine.Event.Other)
    }
}
