package com.supernova.launcher.fork

import android.view.ContextThemeWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.fork.dialogs.DialogContext
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DialogContextTest {

    private val app = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun aThemeWithoutAppCompatGetsTheAppTheme() {
        val plain = ContextThemeWrapper(app, android.R.style.Theme_DeviceDefault)
        assertFalse(DialogContext.hasAppCompatTheme(plain))
        val fixed = checkNotNull(DialogContext.of(plain))
        assertTrue(DialogContext.hasAppCompatTheme(fixed))
        // The builder that threw on Android 9 now builds.
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            assertNotNull(MaterialAlertDialogBuilder(fixed).setTitle("t").create())
        }
    }

    @Test
    fun theAppThemeIsKept() {
        val themed = ContextThemeWrapper(app, com.supernova.launcher.R.style.Theme_Supernova)
        assertTrue(DialogContext.of(themed) === themed)
    }
}
