package com.carlink.core.connection

import android.bluetooth.BluetoothDevice.BOND_BONDED
import android.bluetooth.BluetoothDevice.BOND_BONDING
import android.bluetooth.BluetoothDevice.BOND_NONE
import com.carlink.core.connection.PairingRenewal.Step
import org.junit.Assert.assertEquals
import org.junit.Test

class PairingRenewalTest {
    @Test fun theOldPairingGoesThenANewOneIsAskedForAndUsed() {
        assertEquals(Step.PAIR, PairingRenewal.step(BOND_NONE, BOND_BONDED, pairing = false))
        assertEquals("the removal reported twice", Step.WAIT, PairingRenewal.step(BOND_NONE, BOND_BONDED, pairing = true))
        assertEquals(Step.WAIT, PairingRenewal.step(BOND_BONDING, BOND_NONE, pairing = true))
        assertEquals(Step.CONNECT, PairingRenewal.step(BOND_BONDED, BOND_BONDING, pairing = true))
    }

    @Test fun aPairingTheDriverRefusedEndsIt() =
        assertEquals(Step.GIVE_UP, PairingRenewal.step(BOND_NONE, BOND_BONDING, pairing = true))
}
