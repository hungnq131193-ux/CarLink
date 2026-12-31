package com.andrerinas.openheadunit.aap

/**
 * Prefer the associated station channel only on the initial native group attempt.
 *
 * CarLink: and on every bring-up once the system has taken a group down that ran on another channel than
 * the station ([shareStationChannel], 2.4 GHz included). A Pixel 3a XL on a 2417 MHz network ended every
 * 5 GHz group within 15 s, joined or not, so the picture never lasted (2026-12-31).
 */
object NativeGroupFrequencyPolicy {
    fun preferredFrequency(stationFrequency: Int, associated: Boolean, force24: Boolean,
                           retryCount: Int, recreateCount: Int, shareStationChannel: Boolean = false): Int {
        if (shareStationChannel && associated && !force24 && retryCount == 0 &&
            (stationFrequency in FIVE_GHZ || is24(stationFrequency))) return stationFrequency // CarLink
        if (!associated || force24 || retryCount != 0 || recreateCount != 0) return 0
        // Non-DFS 20 MHz primary channels; let the driver enforce its regulatory domain.
        return if (stationFrequency in FIVE_GHZ) stationFrequency else 0
    }

    private val FIVE_GHZ = setOf(5180, 5200, 5220, 5240, 5745, 5765, 5785, 5805, 5825)

    /** CarLink: channels 1-11, which every phone may join. */
    private fun is24(frequency: Int) = frequency in 2412..2462 && (frequency - 2412) % 5 == 0

    /**
     * CarLink: whether the next groups share the station's channel, after the system ended one of ours.
     * [current] is the answer so far: null until a group was lost on another channel than the station's,
     * then true; false for good once a group on the station's own channel was lost too, as sharing did not help.
     */
    fun shareAfterLoss(current: Boolean?, stationFrequency: Int, associated: Boolean, groupFrequency: Int): Boolean? = when {
        current == false || !associated || stationFrequency <= 0 || groupFrequency <= 0 -> current
        stationFrequency != groupFrequency -> true
        else -> if (current == true) false else current
    }

    /** CarLink: a group that barely lived is not remade at once: the ordinary recheck does it, so a radio that refuses groups is not hammered. */
    const val RECREATE_AFTER_MIN_LIFE_MS = 3_000L
}
