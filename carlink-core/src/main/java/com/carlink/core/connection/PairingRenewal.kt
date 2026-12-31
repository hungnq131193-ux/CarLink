package com.carlink.core.connection

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.carlink.core.R
import com.carlink.core.core.Engine
import com.carlink.core.core.PhoneKind
import com.carlink.core.detect.KnownPhones
import com.carlink.core.detect.PhonesRepository
import com.carlink.core.diagnostics.EventLog
import com.carlink.core.settings.CarLinkPreferences

/**
 * A pairing only this screen still has. The phone forgot it, takes the hands-free connection and never answers on
 * it, so Android Auto cannot start, and before Android 16 nothing tells the screen (WINCA uis8581a: "hfp-slc-failed
 * stage=BRSF" at the second the phone's own log said "not paired", 2026-12-31). The old pairing is removed and the
 * phone asked to pair again; the driver confirms, and the connection starts again.
 *
 * Once per phone while CarLink runs, and never for one that has connected wirelessly here: its silence has
 * other reasons (its hands-free link is with another device). Main process, main thread.
 */
internal object PairingRenewal {
    private const val GIVE_UP_MILLIS = 60_000L
    /** The phone reads this screen's services right after pairing. */
    private const val SETTLE_MILLIS = 2_000L
    private val asked = HashSet<String>()

    enum class Step { PAIR, CONNECT, GIVE_UP, WAIT }

    /** What a bond change of the phone from [before] to [bond] asks for; [pairing]: the new pairing was already requested. */
    fun step(bond: Int, before: Int, pairing: Boolean): Step = when {
        bond == BluetoothDevice.BOND_NONE && !pairing -> Step.PAIR
        // The removal may be reported twice; only a pairing that had begun can fail.
        bond == BluetoothDevice.BOND_NONE && before == BluetoothDevice.BOND_BONDING -> Step.GIVE_UP
        bond == BluetoothDevice.BOND_BONDED && pairing -> Step.CONNECT
        else -> Step.WAIT
    }

    @SuppressLint("MissingPermission") // A session over this phone's Bluetooth runs; without the permission the reads throw.
    fun renew(context: Context, address: String) {
        val app = context.applicationContext
        val key = KnownPhones.normalize(address)
        if (PathMemory(app).wasWireless(Engine.ANDROID_AUTO, address) || !asked.add(key)) return
        val device = runCatching { app.getSystemService(BluetoothManager::class.java)?.adapter?.getRemoteDevice(key) }.getOrNull() ?: return
        if (runCatching { device.bondState }.getOrNull() != BluetoothDevice.BOND_BONDED) return
        val name = runCatching { device.name }.getOrNull()
        val handler = Handler(Looper.getMainLooper())
        var pairing = false
        lateinit var receiver: BroadcastReceiver
        fun end(why: String, failed: Boolean) {
            handler.removeCallbacksAndMessages(null)
            runCatching { app.unregisterReceiver(receiver) }
            EventLog.add("CarLink", "pairing with the silent phone: $why")
            if (failed) say(app, R.string.carlink_core_pairing_renew_failed)
        }
        receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                @Suppress("DEPRECATION") val changed: BluetoothDevice? = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                if (changed?.address?.equals(device.address, ignoreCase = true) != true) return
                when (step(intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.ERROR),
                    intent.getIntExtra(BluetoothDevice.EXTRA_PREVIOUS_BOND_STATE, BluetoothDevice.ERROR), pairing)) {
                    Step.PAIR -> {
                        pairing = true
                        if (!runCatching { device.createBond() }.getOrDefault(false)) end("could not ask for a new one", failed = true)
                    }
                    Step.CONNECT -> {
                        end("made again; connecting", failed = false)
                        handler.postDelayed({
                            // The driver may have stopped meanwhile.
                            if (!CarLinkPreferences(app).autoConnectPaused) Connection.get(app).connect(address, PhoneKind.ANDROID, name)
                        }, SETTLE_MILLIS)
                    }
                    Step.GIVE_UP -> end("not confirmed", failed = true)
                    Step.WAIT -> Unit
                }
            }
        }
        ContextCompat.registerReceiver(app, receiver, IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED), ContextCompat.RECEIVER_EXPORTED)
        handler.postDelayed({ end("no answer", failed = true) }, GIVE_UP_MILLIS)
        EventLog.add("CarLink", "the phone took the hands-free connection and never answered; pairing it again")
        if (PhonesRepository.unpair(device)) say(app, R.string.carlink_core_pairing_renew)
        else end("this stereo does not let CarLink remove the old one", failed = true)
    }

    private fun say(app: Context, text: Int) = Toast.makeText(app, text, Toast.LENGTH_LONG).show()
}
