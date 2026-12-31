package com.carlink.core.connection

import com.carlink.core.core.Engine
import com.carlink.core.core.Transport
import org.junit.Assert.assertEquals
import org.junit.Test

class HandsFreeStandInTest {
    private fun active(engine: Engine, transport: Transport, phase: SessionState.Phase) =
        SessionState.Active(SessionRequest(engine, transport, null, null), null, 1, phase)

    @Test fun thePhoneIsAnsweredUntilTheEnginesOwnListenersAreUp() {
        val waiting = SessionState.Phase.Progress(1, 4, ProgressStage.WAITING_FOR_PHONE)
        assertEquals(true, HandsFreeStandIn.wanted(SessionState.Idle))
        assertEquals(true, HandsFreeStandIn.wanted(active(Engine.ANDROID_AUTO, Transport.WIRELESS, SessionState.Phase.Starting)))
        assertEquals("the engine listens now", false, HandsFreeStandIn.wanted(active(Engine.ANDROID_AUTO, Transport.WIRELESS, waiting)))
        assertEquals("a cable session", false, HandsFreeStandIn.wanted(active(Engine.ANDROID_AUTO, Transport.USB, SessionState.Phase.Starting)))
        assertEquals("CarPlay", false, HandsFreeStandIn.wanted(active(Engine.CARPLAY, Transport.WIRELESS, SessionState.Phase.Starting)))
    }
}
