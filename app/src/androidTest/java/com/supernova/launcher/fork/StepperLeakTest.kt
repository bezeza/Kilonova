package com.supernova.launcher.fork

import android.view.View
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.ui.Steppers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.lang.ref.WeakReference

// A settings page's minus and plus buttons must go with the page: held on to, each kept its whole screen in memory.
@RunWith(AndroidJUnit4::class)
class StepperLeakTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    private fun wiredAndDropped(): WeakReference<View> {
        var button: WeakReference<View>? = null
        instrumentation.runOnMainSync {
            val view = View(instrumentation.targetContext)
            Steppers.hold(view, { false })
            button = WeakReference(view)
        }
        return checkNotNull(button)
    }

    @Test
    fun aWiredButtonIsNotKeptAlive() {
        val button = wiredAndDropped()
        repeat(20) {
            if (button.get() == null) return
            Runtime.getRuntime().gc()
            Thread.sleep(100)
        }
        assertNull(button.get())
    }

    @Test
    fun aTapStillStepsAndSettles() {
        var steps = 0
        var settled = 0
        instrumentation.runOnMainSync {
            val view = View(instrumentation.targetContext)
            Steppers.hold(view, { steps++; true }, { settled++ })
            view.performClick()
        }
        assertEquals(1 to 1, steps to settled)
    }
}
