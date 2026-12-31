package com.carlink.app.ui

import com.carlink.app.ui.theme.RenderingMode
import com.carlink.app.ui.theme.ThemeMode
import com.carlink.app.ui.theme.UiProfileMode
import com.carlink.core.connection.Connection
import com.carlink.core.core.LinkState
import com.carlink.core.core.PhoneKind
import com.carlink.core.detect.BluetoothAvailability
import com.carlink.core.detect.PairedPhone
import com.carlink.core.settings.CarLinkPreferences
import com.carlink.core.settings.ConnectionMethod
import com.carlink.core.settings.UnifiedSettings
import com.carlink.core.settings.WirelessPath

/** CarLink's own preferences as the UI renders them. */
data class DisplayPrefs(
    val themeMode: ThemeMode,
    val uiProfileMode: UiProfileMode,
    val interfaceScale: Float,
    val renderingMode: RenderingMode = RenderingMode.AUTO,
    /** What [RenderingMode.AUTO] resolves to on this device. */
    val autoLite: Boolean = false,
) {
    val liteRendering: Boolean get() = when (renderingMode) {
        RenderingMode.AUTO -> autoLite
        RenderingMode.FULL -> false
        RenderingMode.LITE -> true
    }
}

data class ConnectionPrefs(
    val autoConnectUsb: Boolean,
    val autoConnectBluetooth: Boolean,
    val startOnBoot: Boolean,
    val autoConnectPaused: Boolean,
    /** "Turn on Bluetooth" (#255); null where Android does not let an app do it, and the row is hidden. */
    val turnBluetoothOn: Boolean? = null,
    /** The floating switcher over the projection (Settings › General). */
    val floatingSwitcher: Boolean = true,
    /** "Wireless through the stereo's Bluetooth module (experimental)" (Settings › Connection, advanced). */
    val wirelessOnExternalBluetooth: Boolean = false,
    /** Home's Bluetooth chooser: this screen's own Bluetooth instead of the stereo's module. */
    val useAndroidBluetooth: Boolean = false,
    /** Home's Bluetooth chooser / Settings: the stereo's module, even where the probe judged it a false positive. */
    val useStereoBluetooth: Boolean = false,
    /** Settings › Connection › Root mode (advanced). */
    val rootMode: Boolean = false,
    /** Settings › Connection › "Switch the car hotspot on" (advanced, #36). */
    val autoCarHotspot: Boolean = false,
    /** "Android Auto on this screen (experimental)" (Settings › Connection, advanced). */
    val androidAutoOnScreen: Boolean = false,
    /** Android Auto (Gearhead) is installed on this device: Self Mode needs it. */
    val androidAutoInstalled: Boolean = false,
    /**
     * Android Auto can run a car session here (its car-setup activity is enabled). On devices Google
     * does not support as phones, e.g. a Samsung tablet, it is off and Self Mode can only fail.
     */
    val androidAutoCanRunCar: Boolean = false,
    /** The stereo's zLink is installed and enabled: Settings › Connection offers to pause it. */
    val zLinkInstalled: Boolean = false,
    /** "Pause the stereo's zLink" (CarLinkPreferences.pauseZLink). */
    val pauseZLink: Boolean = false,
    /** An FYT unit with MainServer: Settings › Connection offers "Act as zLink for the stereo". */
    val zLinkBridgeOffered: Boolean = false,
    /** "Act as zLink for the stereo" (CarLinkPreferences.actAsZLink, on by default). */
    val actAsZLink: Boolean = true,
    /** The stereo's own Car Link 2.0 is switched off (connection/StereoCarLink); null where the stereo has none. */
    val stereoCarLinkOff: Boolean? = null,
    /** "Pause Car Link 2.0 only while connected" (CarLinkPreferences.borrowStereoCarLink). */
    val borrowStereoCarLink: Boolean = false,
)

/** Home's "Run Android Auto on this screen": the switch is on, Android Auto is here, and Home is idle. */
fun ConnectionPrefs.offersAndroidAutoOnScreen(idle: Boolean): Boolean =
    androidAutoOnScreen && androidAutoInstalled && androidAutoCanRunCar && idle

/** The wireless path the next session would use, for Home's Network chip. */
data class NetworkPreview(
    val path: WirelessPath,
    val ssid: String?,
    /** The car's current Wi-Fi when exactly one is joined and its name is readable. */
    val joinedSsid: String? = null,
    /** The saved Same Wi-Fi and car hotspot names ("" when none): Home's password prompt shows them. */
    val savedSameWifi: String = "",
    val savedHotspot: String = "",
    /** Same Wi-Fi is saved without a password and Android does not confirm that it is open. */
    val passwordUnsure: Boolean = false,
    /** Same Wi-Fi is saved without its password, and neither Android nor the driver called it open (as DevicePreflight checks). */
    val passwordMissing: Boolean = false,
    /** The driver's choice; [path] is what it resolves to right now. */
    val method: ConnectionMethod = ConnectionMethod.AUTOMATIC,
    /** The car hotspot's name and password are neither saved nor readable from the car. */
    val hotspotMissing: Boolean = false,
) {
    /** [method] cannot connect before the driver gives a Wi-Fi name or password. */
    fun missesWifi(method: ConnectionMethod): Boolean = when (method) {
        ConnectionMethod.SAME_WIFI -> savedSameWifi.isBlank() || passwordMissing
        ConnectionMethod.CAR_HOTSPOT -> hotspotMissing
        else -> false
    }
}

/** [settings] with [method] and the Wi-Fi it uses; [replaces]: the saved name the driver corrected. */
internal fun withWifi(settings: UnifiedSettings, method: ConnectionMethod, details: com.carlink.core.settings.WifiDetails, replaces: String?): UnifiedSettings =
    (if (method == ConnectionMethod.CAR_HOTSPOT) settings.copy(carHotspot = details)
    else com.carlink.core.settings.SameWifiNetworks.replace(settings, replaces, details)).copy(connectionMethod = method)

/**
 * The car-brand setting: the driver's [brand] (null until they choose) and what this screen was
 * [detected] as (BYD on a BYD DiLink unit, else null). [profile] is what the engines see.
 */
data class VehicleChoice(
    val brand: com.carlink.core.settings.CarBrand?,
    val detected: com.carlink.core.settings.CarBrand?,
) {
    val profile: com.carlink.core.settings.VehicleProfile
        get() = (brand ?: detected)?.profile ?: com.carlink.core.settings.VehicleProfile.GENERIC
}

/** What Home's hero shows (DESIGN_SPEC §6.1.1 hero states). */
data class HomeState(
    val link: LinkState,
    val phones: List<PairedPhone>,
    val bluetooth: BluetoothAvailability,
    /** The phone the primary button connects: the connected one, else the first known one. */
    val defaultPhone: PairedPhone?,
    /** elapsedRealtime when the current session reached CONNECTED, or null. */
    val connectedSince: Long?,
    /** UI only: the kinds of phone plugged in by USB right now, for "Plugged in (USB)" labels. */
    val usbKinds: Set<PhoneKind> = emptySet(),
) {
    /**
     * [defaultPhone], unless the session runs the other engine: a phone without a name in an Android Auto
     * session was shown as the driver's iPhone (#97).
     */
    val usualPhone: PairedPhone? get() = defaultPhone?.takeIf { link.engine == null || it.kind.engine == link.engine }
}
