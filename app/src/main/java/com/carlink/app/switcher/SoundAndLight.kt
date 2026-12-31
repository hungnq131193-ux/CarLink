package com.carlink.app.switcher

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import kotlin.math.roundToInt

/**
 * The panel's Volume and Brightness (upstream #161; after reason706's pull request #163): the stereo's
 * own volume and screen brightness, set without leaving the picture. Main thread.
 *
 * Volume is the stream that is playing: the call's during a call, otherwise music's. Brightness is
 * Android's setting, which needs "Modify system settings" once. Automatic brightness would undo the
 * driver's level at its next reading, so it is switched off for the session and on again after it.
 */
object SoundAndLight {
    private const val TAG = "CarLink-Switcher"
    private const val PREFS = "carlink_switcher"
    /** Automatic brightness was on before the driver set a level here, and is still owed back. */
    private const val KEY_AUTOMATIC_OWED = "automatic_brightness_owed"
    private const val BRIGHTNESS_MAX = 255
    /** The screen stays readable; the dimmer goes further and ends with the session. */
    private const val BRIGHTNESS_MIN = 10

    private fun audio(context: Context): AudioManager? = context.getSystemService(AudioManager::class.java)

    private fun stream(audio: AudioManager): Int = when (audio.mode) {
        AudioManager.MODE_IN_CALL, AudioManager.MODE_IN_COMMUNICATION -> AudioManager.STREAM_VOICE_CALL
        else -> AudioManager.STREAM_MUSIC
    }

    private fun range(audio: AudioManager, stream: Int): IntRange =
        (if (Build.VERSION.SDK_INT >= 28) audio.getStreamMinVolume(stream) else 0)..audio.getStreamMaxVolume(stream)

    /** The playing stream's volume, 0 when muted; null when the stereo has no volume an app can change. */
    fun volume(context: Context): Int? = runCatching {
        val audio = audio(context)?.takeUnless { it.isVolumeFixed } ?: return null
        val stream = stream(audio)
        if (audio.isStreamMute(stream)) 0 else percent(audio.getStreamVolume(stream), range(audio, stream))
    }.getOrNull()

    /** Sets the playing stream without the system's volume bar, which would cover the picture. */
    fun setVolume(context: Context, percent: Int) {
        runCatching {
            val audio = audio(context) ?: return
            val stream = stream(audio)
            if (percent > 0 && audio.isStreamMute(stream)) audio.adjustStreamVolume(stream, AudioManager.ADJUST_UNMUTE, 0)
            audio.setStreamVolume(stream, value(percent, range(audio, stream)), 0)
        }.onFailure { Log.w(TAG, "cannot change the volume", it) }
    }

    fun toggleMute(context: Context) {
        runCatching { audio(context)?.let { it.adjustStreamVolume(stream(it), AudioManager.ADJUST_TOGGLE_MUTE, 0) } }
            .onFailure { Log.w(TAG, "cannot mute", it) }
    }

    /** The screen's brightness; null until Android lets CarLink change it. */
    fun brightness(context: Context): Int? = runCatching {
        if (!Settings.System.canWrite(context)) return null
        percent(Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS), BRIGHTNESS_MIN..BRIGHTNESS_MAX)
    }.getOrNull()

    fun setBrightness(context: Context, percent: Int) {
        runCatching {
            if (!Settings.System.canWrite(context)) return
            val resolver = context.contentResolver
            if (mode(context) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC) {
                prefs(context).edit().putBoolean(KEY_AUTOMATIC_OWED, true).commit() // before the change: a kill must find it
                Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
            }
            Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, value(percent, BRIGHTNESS_MIN..BRIGHTNESS_MAX))
        }.onFailure { Log.w(TAG, "cannot change the brightness", it) }
    }

    /** No session is running: automatic brightness goes back on if [setBrightness] switched it off. */
    fun onSessionOver(context: Context) {
        if (!prefs(context).getBoolean(KEY_AUTOMATIC_OWED, false)) return
        runCatching {
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC)
            prefs(context).edit().remove(KEY_AUTOMATIC_OWED).apply()
        }.onFailure { Log.w(TAG, "cannot switch automatic brightness on again", it) }
    }

    /** Android's "Modify system settings" page for CarLink. */
    fun askForBrightness(context: Context) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure { Log.w(TAG, "cannot open Modify system settings", it) }
    }

    private fun mode(context: Context): Int =
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    internal fun percent(value: Int, range: IntRange): Int =
        if (range.last <= range.first) 0 else ((value.coerceIn(range) - range.first) * 100f / (range.last - range.first)).roundToInt()

    internal fun value(percent: Int, range: IntRange): Int =
        if (range.last <= range.first) range.first
        else range.first + (percent.coerceIn(0, 100) / 100f * (range.last - range.first)).roundToInt()
}
