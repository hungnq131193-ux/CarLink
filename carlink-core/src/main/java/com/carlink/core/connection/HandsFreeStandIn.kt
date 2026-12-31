package com.carlink.core.connection

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.andrerinas.openheadunit.aap.BluetoothWakePolicy
import com.andrerinas.openheadunit.connection.HfpLink
import com.andrerinas.openheadunit.connection.HfpServiceRecordPolicy
import com.carlink.core.core.Engine
import com.carlink.core.core.Transport
import com.carlink.core.detect.HeadUnitDetector
import com.carlink.core.diagnostics.EventLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

/**
 * Answers a phone's hands-free ("phone calls") connection on this screen's own Bluetooth while no session runs.
 *
 * An FYT stereo's Android Bluetooth has no hands-free role: its module has it. Android Auto's engine publishes a
 * stand-in, but only while a wireless try runs. A phone pairing before that read no hands-free service, and one that
 * connected by itself found nobody there: it said the stereo refused call audio, and wireless Android Auto needs
 * that very link (WINCA uis8581a, 2026-12-31). The engine takes over once its own listeners are up.
 *
 * It carries no call audio, so a completed link is let go after [HOLD_MILLIS]. FYT stereos only; main process.
 */
object HandsFreeStandIn {
    private const val HOLD_MILLIS = 15_000L
    private val HANDS_FREE: UUID = UUID.fromString(HfpServiceRecordPolicy.HANDS_FREE_UUID)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var app: Context? = null
    private var job: Job? = null
    @Volatile private var server: BluetoothServerSocket? = null
    @Volatile private var link: BluetoothSocket? = null

    /** Between sessions, and until a wireless Android Auto start has its own listeners. */
    fun wanted(state: SessionState): Boolean = state !is SessionState.Active ||
        state.request.engine == Engine.ANDROID_AUTO && state.request.transport == Transport.WIRELESS &&
        state.phase == SessionState.Phase.Starting

    internal fun install(context: Context) {
        if (app != null || !HeadUnitDetector.isFyt) return
        app = context.applicationContext
        ContextCompat.registerReceiver(context.applicationContext, object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = refresh()
        }, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED), ContextCompat.RECEIVER_EXPORTED)
        CoroutineScope(SupervisorJob() + Dispatchers.Main).launch {
            Connection.get(context).state.collect { refresh() }
        }
    }

    /** Listens or stops as the session, Bluetooth and the driver's Bluetooth choice now ask. */
    @Synchronized
    fun refresh() {
        val app = app ?: return
        val adapter = app.getSystemService(BluetoothManager::class.java)?.adapter ?: return
        val on = runCatching { adapter.isEnabled }.getOrDefault(false) && wanted(Connection.get(app).state.value) &&
            !DeviceEnvironment.moduleCarriesBluetooth(app, Engine.ANDROID_AUTO)
        if (!on) {
            job?.cancel()
            job = null
            // accept() and read() cannot be cancelled: closing their sockets ends them.
            runCatching { server?.close() }
            runCatching { link?.close() }
        } else if (job?.isActive != true) {
            job = scope.launch { listen(adapter) }
        }
    }

    @SuppressLint("MissingPermission") // Without it the calls throw, and the log says so.
    private suspend fun CoroutineScope.listenOnce(adapter: BluetoothAdapter) {
        val open = adapter.listenUsingRfcommWithServiceRecord("Hands-Free Unit", HANDS_FREE)
        server = open
        try {
            if (!isActive) return
            EventLog.add("CarLink", "hands-free: ready for the phone on this screen's Bluetooth")
            while (isActive) {
                val socket = open.accept()
                launch { serve(socket) }
            }
        } finally {
            runCatching { open.close() }
        }
    }

    private suspend fun listen(adapter: BluetoothAdapter) = coroutineScope {
        // A stack with a hands-free role of its own answers calls itself.
        val own = runCatching { (adapter.javaClass.getMethod("getUuids").invoke(adapter) as? Array<*>)?.map { it.toString() } }.getOrNull()
        if (!HfpServiceRecordPolicy.shouldRegisterDummyHfp(own)) return@coroutineScope
        var attempt = 1
        while (isActive) {
            val error = runCatching { listenOnce(adapter) }.exceptionOrNull()
            if (!isActive) break
            if (HfpServiceRecordPolicy.registrationRefused(attempt++)) {
                EventLog.add("CarLink", "hands-free: this screen's Bluetooth does not listen (${error?.message})")
                break
            }
            delay(HfpServiceRecordPolicy.REGISTRATION_RETRY_GAP_MS)
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun serve(socket: BluetoothSocket) {
        val device = socket.remoteDevice
        val apple = BluetoothWakePolicy.looksLikeApple(runCatching { device.uuids?.map { it.uuid } }.getOrNull(), runCatching { device.name }.getOrNull())
        val progress = HfpLink.Progress()
        var failure: String? = null
        link = socket
        try {
            if (apple || device.bondState != BluetoothDevice.BOND_BONDED) return
            EventLog.add("CarLink", "hands-free: the phone connected")
            withTimeoutOrNull(HOLD_MILLIS) {
                HfpLink.serve(socket.inputStream ?: error("no input stream"), socket.outputStream ?: error("no output stream"),
                    initiate = true, isOpen = { socket.isConnected }, progress = progress)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failure = e.message
        } finally {
            runCatching { socket.close() }
            if (link === socket) link = null
            if (!apple) EventLog.add("CarLink", "hands-free: ended at ${progress.stage}${failure?.let { " ($it)" } ?: ""}")
        }
    }
}
