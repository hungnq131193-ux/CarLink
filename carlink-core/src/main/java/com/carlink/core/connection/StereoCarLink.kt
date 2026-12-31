package com.carlink.core.connection

import android.content.Context
import android.os.Process
import com.andrerinas.openheadunit.connection.blink.StockCarLink
import com.carlink.core.diagnostics.EventLog
import com.carlink.core.settings.CarLinkPreferences
import com.carlink.core.settings.RootMode
import com.shilapi.xcertplay.adb.AdbKeys
import com.shilapi.xcertplay.adb.LocalAdb
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The stereo's own Car Link 2.0 (com.syu.carlink, FYT units), switched off and on again on the driver's
 * tap (Settings › Connection). While it is enabled it reads the Bluetooth module's serial port
 * (/dev/rf_serial, /dev/auto_serial), so CarLink refuses that route: two readers split the phone's bytes.
 * Force stop frees it only until something starts the app again, which FYT's com.syu.ms can do within
 * seconds (it keeps the app bound); Android's own "Disable" is hidden on some firmware.
 *
 * An app may not disable another one, so the command runs in the stereo's own adb shell
 * (127.0.0.1:5555, the car may ask to allow debugging) or, without that, through `su`. The result is
 * always what the package manager says afterwards, never what the command printed.
 *
 * The stereo's own CarPlay and Android Auto do not work while the app is off, so it is automatic only
 * where the driver chose that ("Pause only while connected"): [borrow] switches it off as a session
 * needs the port, and [giveBack] on again after the session.
 */
object StereoCarLink {
    private const val TAG = "CarLink"
    private const val PER_USER_RANGE = 100_000
    /** `pm` starts a Java process and force-stops the app: many seconds on a slow stereo. */
    private const val SHELL_TIMEOUT_MILLIS = 30_000
    private const val SETTLE_TRIES = 6
    private const val SETTLE_MILLIS = 500L
    /** A reconnect or the next phone within this time finds the port still free. */
    private const val GIVE_BACK_MILLIS = 30_000L

    /** Counts [borrow]'s pauses, for [install]. */
    private val pauses = MutableStateFlow(0)

    enum class Result {
        DONE,
        /** Off, but a persistent system app: it keeps running, and reading the port, until the stereo restarts. */
        RESTART,
        /** adb is there but the driver has not allowed debugging yet. */
        NOT_APPROVED,
        /** No adb on this stereo's own address and no root. */
        NO_ACCESS,
        /** The command ran and the app is still as it was. */
        REFUSED,
    }

    fun state(context: Context): StockCarLink.State = StockCarLink.state(context.packageManager)

    /** Off as the package manager says; null where the app is not on this stereo (or cannot be read). */
    fun off(state: StockCarLink.State): Boolean? = when (state) {
        StockCarLink.State.ENABLED, StockCarLink.State.STOPPED -> false
        StockCarLink.State.DISABLED, StockCarLink.State.DISABLED_PERSISTENT -> true
        StockCarLink.State.ABSENT, StockCarLink.State.UNKNOWN -> null
    }

    /** Off by the driver's own choice: a pause for the running session ([borrow]) is not one. Null as in [off]. */
    fun frozen(context: Context): Boolean? =
        off(state(context))?.let { it && !CarLinkPreferences(context).stereoCarLinkBorrowed }

    /** Switches the app off or on for this Android user, for good. Blocking; the car or the root manager may ask. */
    @Synchronized
    fun set(context: Context, off: Boolean): Result {
        val app = context.applicationContext
        // The driver's word replaces a pause's owed restore.
        CarLinkPreferences(app).stereoCarLinkBorrowed = false
        // Before the command: switching it on again must not be announced as the stereo's doing.
        if (!off) CarLinkPreferences(app).stereoCarLinkOff = false
        val result = run(app, off, mayAsk = true)
        if (off && (result == Result.DONE || result == Result.RESTART)) CarLinkPreferences(app).stereoCarLinkOff = true
        EventLog.add(TAG, "stereo's Car Link ${if (off) "off" else "on"}: $result (now ${state(app)})")
        return result
    }

    /**
     * A session is about to read the module's port: pauses the app if the driver chose "Pause only while
     * connected". [ask]: the driver tapped for it, so the car may show its debugging question. Null when
     * there is nothing to pause (not chosen, frozen for good, not on this stereo). Blocking; on the session's worker.
     */
    @Synchronized
    fun borrow(context: Context, ask: Boolean = false): Result? {
        val app = context.applicationContext
        val preferences = CarLinkPreferences(app)
        if (!ask && !preferences.borrowStereoCarLink) return null
        if (preferences.stereoCarLinkBorrowed && off(state(app)) == true) return Result.DONE // still paused from the last session
        val result = borrow({ state(app) }, { preferences.stereoCarLinkBorrowed = it }) { off -> run(app, off, mayAsk = ask) } ?: return null
        // A persistent app only stops with the stereo: pausing it for a session cannot work here.
        if (result == Result.RESTART) preferences.borrowStereoCarLink = false
        pauses.update { it + 1 }
        EventLog.add(TAG, "stereo's Car Link paused for the session: $result (now ${state(app)})")
        return result
    }

    /** No session needs the port any more ([inUse] is asked under the lock): the app is switched on again if [borrow] paused it. */
    @Synchronized
    internal fun giveBack(context: Context, inUse: () -> Boolean) {
        val app = context.applicationContext
        val preferences = CarLinkPreferences(app)
        if (!preferences.stereoCarLinkBorrowed || inUse()) return
        val result = run(app, off = false, mayAsk = false)
        // Kept when it failed: the next session's end or the next start tries again.
        if (result == Result.DONE) preferences.stereoCarLinkBorrowed = false
        EventLog.add(TAG, "stereo's Car Link on again after the session: $result (now ${state(app)})")
    }

    /** Gives a paused app back once CarLink has been without a session for a moment; also what a killed CarLink still owes. */
    fun install(context: Context) {
        val app = context.applicationContext
        if (off(state(app)) == null) return
        val session = Connection.get(app).state
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            // A new pause restarts the wait too: the driver may leave the failed connection without another session.
            combine(session.map { it.isActive }.distinctUntilChanged(), pauses) { active, _ -> active }.collectLatest { active ->
                if (active) return@collectLatest
                delay(GIVE_BACK_MILLIS)
                giveBack(app) { session.value.isActive }
            }
        }
    }

    /** [borrow]'s steps: the marker is set before the command, and taken back when the pause did not work. */
    internal fun borrow(state: () -> StockCarLink.State, mark: (Boolean) -> Unit, change: (off: Boolean) -> Result): Result? {
        if (off(state()) != false) return null // already off (frozen, or still paused), or not on this stereo
        mark(true)
        val result = change(true)
        if (result == Result.RESTART) change(false)
        if (off(state()) != true) mark(false)
        return result
    }

    /**
     * True while the driver's last word here was "off" and the app is on again (the firmware or a factory
     * reset did it), until they closed the message ([seen]).
     */
    fun cameBack(context: Context): Boolean =
        CarLinkPreferences(context).stereoCarLinkOff && state(context) == StockCarLink.State.ENABLED

    /** The driver closed the message: a driver who enabled the app in Android's settings is not told at every start. */
    fun seen(context: Context) { CarLinkPreferences(context).stereoCarLinkOff = false }

    private fun run(app: Context, off: Boolean, mayAsk: Boolean): Result =
        set(off, command(off, Process.myUid() / PER_USER_RANGE), { state(app) }, { overAdb(app, it, mayAsk) }, RootMode::shell,
            settle = { Thread.sleep(SETTLE_MILLIS) })

    internal fun command(off: Boolean, user: Int): String =
        if (off) "pm disable-user --user $user ${StockCarLink.PACKAGE}" else "pm enable --user $user ${StockCarLink.PACKAGE}"

    internal fun set(off: Boolean, command: String, state: () -> StockCarLink.State, adb: (String) -> LocalAdb.Access,
                     root: (String) -> Boolean, settle: () -> Unit = {}): Result {
        fun outcome(): Result? = state().let { now ->
            when {
                off(now) != off -> null
                now == StockCarLink.State.DISABLED_PERSISTENT -> Result.RESTART
                else -> Result.DONE
            }
        }
        outcome()?.let { return it }
        // The command ran: Android may take a moment longer than the shell. Never "could not" for a change still under way.
        fun settled(): Result? {
            repeat(SETTLE_TRIES) { outcome()?.let { return it }; settle() }
            return outcome()
        }
        val access = adb(command)
        if (access == LocalAdb.Access.READY) settled()?.let { return it }
        val rooted = root(command)
        if (rooted) settled()?.let { return it }
        return when {
            rooted || access == LocalAdb.Access.READY -> Result.REFUSED
            access == LocalAdb.Access.NOT_APPROVED -> Result.NOT_APPROVED
            else -> Result.NO_ACCESS
        }
    }

    private fun overAdb(app: Context, command: String, mayAsk: Boolean): LocalAdb.Access = runCatching {
        LocalAdb(AdbKeys.load(app)).use { adb ->
            adb.connect(mayAsk).also { if (it == LocalAdb.Access.READY) adb.shell(command, SHELL_TIMEOUT_MILLIS) }
        }
    }.getOrDefault(LocalAdb.Access.UNREACHABLE)
}
