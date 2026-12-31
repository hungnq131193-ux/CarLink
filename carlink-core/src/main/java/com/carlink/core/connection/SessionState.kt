package com.carlink.core.connection

import android.content.Intent
import com.carlink.core.core.Engine
import com.carlink.core.core.PhoneKind
import com.carlink.core.core.Transport
import com.carlink.core.detect.KindEvidence
import com.carlink.core.settings.WirelessPath

/** One session the driver or a trigger asked for. */
data class SessionRequest(
    val engine: Engine,
    val transport: Transport,
    val phoneAddress: String?,
    val phoneName: String?,
    val usbAttach: Intent? = null,
    /**
     * Experimental: Android Auto runs on this screen itself (DiAuto's Self Mode against Android
     * Auto's head unit server, 127.0.0.1:5277); no phone, no Bluetooth, no wireless path.
     * Carried as [Transport.WIRELESS] with no path, so USB unplug rules never end it.
     */
    val selfMode: Boolean = false,
    /** The engine tried first, when the phone turned out to be the other kind and CarLink switched by itself (once). */
    val correctedFrom: Engine? = null,
    /**
     * Wi-Fi Direct for this attempt only ([SessionManager.connectDirectOnce]), whatever connection type is saved.
     * CarLink's own retries copy the request and so keep it; every new request starts without it.
     */
    val directOnce: Boolean = false,
)

/** Something that must be fixed before a session can start; each has a one-tap fix in the UI. */
enum class Problem {
    BLUETOOTH_OFF,
    PHONE_NOT_PAIRED,
    WIFI_OFF,
    LOCATION_OFF,
    PERMISSIONS,
    OVERLAY,
    VPN_CONSENT,
    CARPLAY_AUTH_MISSING,
    NO_IPHONE_SELECTED,
    /** Same Wi-Fi: no saved network, or no password for a secured one. */
    SAME_WIFI_DETAILS,
    /** Same Wi-Fi: this device is not on the saved network (another one, none, or two at once). */
    SAME_WIFI_NOT_JOINED,
    /** Same Wi-Fi is chosen, and this device is on the connecting phone's own hotspot, which that phone cannot join (PhoneHotspot). */
    SAME_WIFI_PHONE_HOTSPOT,
    CAR_HOTSPOT_DETAILS,
    CAR_HOTSPOT_OFF,
    /**
     * Wireless only: this stereo's Bluetooth is an external module the app cannot reach
     * ([SessionManager.Environment.wirelessUnavailable] for the engine); USB works. No one-tap fix.
     */
    EXTERNAL_BLUETOOTH,
    /** Android 16+ lost this phone's Bluetooth key (`ACTION_KEY_MISSING`): pair again. See detect/PairingLoss. */
    PAIRING_LOST,
    /** USB phone that records audio, Microphone access (Quick settings) is off: Android blocks the USB device. */
    MIC_PRIVACY,
    /** USB phone that records video, Camera access is off. */
    CAMERA_PRIVACY,
}

/** What CarLink shows. Exactly one session exists at a time. */
sealed interface SessionState {
    data object Idle : SessionState

    /** The request cannot start until the driver fixes [problems]. */
    data class Blocked(
        val request: SessionRequest,
        val problems: List<Problem>,
        /** CarLink is switching the car hotspot on itself; the driver only needs its settings if that fails. */
        val turningOnHotspot: Boolean = false,
        /** The wireless paths this request tried before the one that is blocked. */
        val tried: List<WirelessPath> = emptyList(),
    ) : SessionState

    data class Active(
        val request: SessionRequest,
        val path: WirelessPath?,
        /** 1 for the first path, 2+ while trying the next path after a path-related failure. */
        val attempt: Int,
        val phase: Phase,
        /** Why the current phase takes long, or what the stall watchdog is doing about it; null while on time. */
        val notice: Notice? = null,
        /** How long each finished phase of this attempt took (ms), for Home's live steps. Read-only. */
        val stageMillis: Map<ProgressStage, Long> = emptyMap(),
        /** When the picture came (the manager's uptime clock), while connected; null before. Read-only. */
        val connectedAt: Long? = null,
    ) : SessionState

    data class Failed(
        val request: SessionRequest,
        val path: WirelessPath?,
        val reason: FailureReason,
        val detail: String?,
        /** The step the attempt was on when it failed (Home names it); null when it never started. */
        val stage: ProgressStage? = null,
        /** The kind the phone's own signals point to, when it is not this engine's (KindEvidence.wrongType). */
        val likelyKind: PhoneKind? = null,
        /** Wireless attempts in a row this phone did not answer, this one included. */
        val bluetoothFailures: Int = 0,
        /** The joined Wi-Fi's name when the phone did not get onto it and it may be the phone's own hotspot (PhoneHotspot). */
        val ownHotspot: String? = null,
        /** Every wireless path of this request that was tried, [path] included. */
        val tried: List<WirelessPath> = emptyList(),
    ) : SessionState

    sealed interface Phase {
        data object Starting : Phase
        data class Progress(val step: Int, val stepCount: Int, val stage: ProgressStage) : Phase
        /**
         * Retrying after [reason], on the [stage] it happened in (not back to the start), with
         * [detail] in the driver's words ("the iPhone did not answer over Bluetooth").
         */
        data class Retrying(
            val attempt: Int,
            val reason: FailureReason,
            val stage: ProgressStage = ProgressStage.WAITING_FOR_PHONE,
            val detail: String? = null,
        ) : Phase
        data object Connected : Phase
    }

    val engine: Engine?
        get() = when (this) {
            Idle -> null
            is Blocked -> request.engine
            is Active -> request.engine
            is Failed -> request.engine
        }

    /** A session is running or being set up (not idle, blocked or failed). */
    val isActive: Boolean get() = this is Active
}

/** A phase is late: what the driver is told, and the recovery under way ([action]). */
data class Notice(
    val kind: Kind,
    val stage: ProgressStage?,
    val message: String,
    val action: RecoveryAction? = null,
) {
    enum class Kind {
        /** Still waiting for the phone after [AdaptiveDeadlines.HINT_MILLIS] (or its deadline). */
        PHONE_NOT_ANSWERING,
        /** A later phase is past [AdaptiveDeadlines.HINT_MILLIS] but not yet past its deadline. */
        SLOW,
        /** A phase passed its deadline and the watchdog applied [Notice.action]. */
        RECOVERING,
    }
}

/** What the engine is retrying after, in the driver's words (for [SessionState.Phase.Retrying.detail]). */
fun FailureReason.retryText(engine: Engine): String {
    val phone = if (engine == Engine.CARPLAY) "iPhone" else "phone"
    return when (this) {
        FailureReason.PHONE_REFUSED_WIFI -> "the $phone refused the car's Wi-Fi"
        FailureReason.PHONE_NEVER_REACHED_CAR -> "the $phone did not connect over the car's Wi-Fi"
        FailureReason.PHONE_WIFI_OFF, FailureReason.PHONE_DID_NOT_JOIN -> "the $phone did not join the car's Wi-Fi"
        FailureReason.NOT_PAIRED -> "the $phone is not paired with this screen"
        FailureReason.VPN_CONSENT_DENIED -> "the wired CarPlay link was not allowed"
        FailureReason.LOCATION_OFF -> "Location is off"
        FailureReason.BLUETOOTH_OFF -> "Bluetooth is off"
        FailureReason.WIFI_OFF -> "Wi-Fi is off"
        FailureReason.BLUETOOTH_UNUSABLE -> "this unit's Bluetooth cannot reach phones"
        FailureReason.LINK_TOO_WEAK -> "the connection dropped"
        FailureReason.PICTURE_DECODER -> "this screen's video decoder could not show the picture"
        FailureReason.WIFI_SETUP_FAILED -> "the car's Wi-Fi link could not be set up"
        FailureReason.WIFI_DIRECT_TAKEN -> "another Wi-Fi Direct connection is still open here"
        FailureReason.BLUETOOTH -> "the $phone did not answer over Bluetooth"
        FailureReason.WRONG_PHONE_TYPE -> "it looks like ${if (engine == Engine.CARPLAY) "an Android phone" else "an iPhone"}"
        FailureReason.EXTERNAL_BLUETOOTH -> "this stereo's Bluetooth cannot be used for wireless"
        FailureReason.EXTERNAL_MODULE -> "the stereo's Bluetooth module could not be reached"
        FailureReason.PHONE_DID_NOT_ANSWER -> "the $phone did not answer"
        FailureReason.USB -> "the USB link restarted"
        FailureReason.BLOCKED -> "a permission or switch is missing"
        FailureReason.AUTHENTICATION -> "authentication failed"
        FailureReason.MFI_CHIP -> "this device's MFi chip does not answer"
        FailureReason.HEAD_UNIT_SERVER_OFF -> "Android Auto's head unit server is not running"
        FailureReason.HEAD_UNIT_SERVER_STUCK -> "Android Auto's head unit server is stuck"
        FailureReason.ENGINE_STOPPED, FailureReason.ENGINE -> "the engine restarted"
    }
}

/** Where an attempt runs, for the log: the wireless path, "USB", or "SELF_MODE" (Android Auto on this screen; one word for report.py). */
internal fun where(path: WirelessPath?, selfMode: Boolean): String = if (selfMode) "SELF_MODE" else path?.name ?: "USB"
