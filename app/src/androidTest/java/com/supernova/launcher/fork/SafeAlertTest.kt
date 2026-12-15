package com.supernova.launcher.fork

import android.view.ContextThemeWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.R
import com.supernova.launcher.fork.dialogs.SafeAlert
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SafeAlertTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext

    // The theme that made MaterialAlertDialogBuilder throw on Android 9: no AppCompat colours.
    @Test
    fun aThemeWithoutAppCompatStillGetsTheDialog() {
        val plain = ContextThemeWrapper(app, android.R.style.Theme_DeviceDefault)
        assertFalse(SafeAlert.canUseMaterial(plain))
        instrumentation.runOnMainSync {
            assertNotNull(dialogOn(plain))
        }
    }

    @Test
    fun theAppThemeGetsTheMaterialDialog() {
        val themed = ContextThemeWrapper(app, R.style.Theme_Supernova)
        assertTrue(SafeAlert.canUseMaterial(themed))
        instrumentation.runOnMainSync {
            assertTrue(dialogOn(themed) is androidx.appcompat.app.AlertDialog)
        }
    }

    private fun dialogOn(context: android.content.Context) = SafeAlert.create(
        context,
        R.string.accessibility_needed_title,
        R.string.accessibility_needed_message,
        R.string.accessibility_agree,
        R.string.accessibility_decline,
    ) {}
}
