package com.supernova.launcher

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.data.Pref
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertNotNull
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

// Fork: DataStore before 1.3 lost a write for a collector that started while it ran (b/431787506): the settings
// read as they were until some later write.
@RunWith(AndroidJUnit4::class)
class DataStoreRaceTest {
    @Test
    fun aCollectorStartedDuringAWriteGetsIt() = runBlocking<Unit>(Dispatchers.Default) {
        assumeTrue(InstrumentationRegistry.getArguments().getString("supernovaDisposable") == "true")
        val store = InstrumentationRegistry.getInstrumentation().targetContext.appGraph.preferences
        val before = store.snapshot().labelColor
        try {
            repeat(ROUNDS) { round ->
                val wanted = "#FF%06X".format(round + 1)
                val write = launch { store.set(Pref.labelColor, wanted) }
                // A different moment of the write each round.
                delay((round % SPREAD_MS).toLong())
                val seen = withTimeoutOrNull(SEEN_MS) { store.flow.first { it.labelColor == wanted } }
                assertNotNull("round $round: the write of $wanted never reached the collector", seen)
                write.join()
            }
        } finally {
            store.set(Pref.labelColor, before)
        }
    }

    private companion object {
        const val ROUNDS = 1000
        const val SPREAD_MS = 8
        const val SEEN_MS = 5_000L
    }
}
