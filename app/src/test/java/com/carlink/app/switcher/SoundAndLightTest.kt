package com.carlink.app.switcher

import android.app.AppOpsManager
import android.app.Application
import android.os.Process
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class SoundAndLightTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private fun mayWrite(allowed: Boolean) = shadowOf(app.getSystemService(AppOpsManager::class.java)).setMode(
        AppOpsManager.OPSTR_WRITE_SETTINGS, Process.myUid(), app.packageName,
        if (allowed) AppOpsManager.MODE_ALLOWED else AppOpsManager.MODE_ERRORED)
    private fun setting(name: String) = Settings.System.getInt(app.contentResolver, name)

    @Test fun everyVolumeStepSurvivesPercent() {
        for (range in listOf(0..15, 1..7, 0..40)) for (step in range)
            assertEquals(step, SoundAndLight.value(SoundAndLight.percent(step, range), range))
        assertEquals(100, SoundAndLight.percent(9, 1..7))
        assertEquals(0, SoundAndLight.percent(5, 4..4)) // a stereo that reports no range
        assertEquals(7, SoundAndLight.value(140, 1..7))
    }

    @Test fun automaticBrightnessComesBackAfterTheSession() {
        mayWrite(true)
        Settings.System.putInt(app.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC)
        SoundAndLight.setBrightness(app, 100)
        assertEquals(255, setting(Settings.System.SCREEN_BRIGHTNESS))
        assertEquals(Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL, setting(Settings.System.SCREEN_BRIGHTNESS_MODE))
        SoundAndLight.onSessionOver(app)
        assertEquals(Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC, setting(Settings.System.SCREEN_BRIGHTNESS_MODE))
        // Manual before: it stays manual.
        Settings.System.putInt(app.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        SoundAndLight.setBrightness(app, 0)
        SoundAndLight.onSessionOver(app)
        assertEquals(Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL, setting(Settings.System.SCREEN_BRIGHTNESS_MODE))
    }

    @Test fun withoutTheGrantThereIsNoLevel() {
        mayWrite(false)
        assertNull(SoundAndLight.brightness(app))
    }
}
