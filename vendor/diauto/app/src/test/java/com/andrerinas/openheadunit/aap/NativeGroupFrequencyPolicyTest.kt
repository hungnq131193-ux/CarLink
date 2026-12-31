package com.andrerinas.openheadunit.aap

import org.junit.Assert.assertEquals
import org.junit.Test

class NativeGroupFrequencyPolicyTest {
    @Test fun prefersAssociatedNonDfsChannel() {
        for (frequency in listOf(5180, 5200, 5240, 5745, 5825))
            assertEquals(frequency, NativeGroupFrequencyPolicy.preferredFrequency(frequency, true, false, 0, 0))
    }
    @Test fun leavesUnsupportedAndDfsChannelsToDriver() {
        for (frequency in listOf(0, 2412, 5260, 5500, 5181, 5955))
            assertEquals(0, NativeGroupFrequencyPolicy.preferredFrequency(frequency, true, false, 0, 0))
    }
    @Test fun preservesForcedBandAndFallsBackOnRecovery() {
        assertEquals(0, NativeGroupFrequencyPolicy.preferredFrequency(5200, false, false, 0, 0))
        assertEquals(0, NativeGroupFrequencyPolicy.preferredFrequency(5200, true, true, 0, 0))
        assertEquals(0, NativeGroupFrequencyPolicy.preferredFrequency(5200, true, false, 1, 0))
        assertEquals(0, NativeGroupFrequencyPolicy.preferredFrequency(5200, true, false, 0, 1))
    }
    // CarLink: the Pixel 3a XL case, station on 2417 MHz.
    @Test fun sharesTheStationsChannelOnceAGroupWasLostOnAnother() {
        val shared = { f: Int, retry: Int, recreate: Int -> NativeGroupFrequencyPolicy.preferredFrequency(f, true, false, retry, recreate, true) }
        assertEquals(2417, shared(2417, 0, 0))
        assertEquals("a recreate keeps it", 2417, shared(2417, 0, 1))
        assertEquals("a refused request falls back to the band", 0, shared(2417, 1, 0))
        for (f in listOf(0, 2467, 2472, 5260)) assertEquals("$f", 0, shared(f, 0, 0))
        assertEquals(0, NativeGroupFrequencyPolicy.preferredFrequency(2417, false, false, 0, 0, true))
        assertEquals(0, NativeGroupFrequencyPolicy.preferredFrequency(2417, true, true, 0, 0, true))
    }
    @Test fun aLossDecidesTheNextChannel() {
        val after = { now: Boolean?, station: Int, group: Int -> NativeGroupFrequencyPolicy.shareAfterLoss(now, station, true, group) }
        assertEquals(true, after(null, 2417, 5220))
        assertEquals("sharing did not help", false, after(true, 2417, 2417))
        assertEquals("and stays off", false, after(false, 2417, 5220))
        assertEquals("the channel was not the difference", null, after(null, 5180, 5180))
        assertEquals("unknown channel", null, after(null, 2417, 0))
        assertEquals(null, NativeGroupFrequencyPolicy.shareAfterLoss(null, 0, false, 5220))
    }
}
