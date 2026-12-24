package com.example

import com.example.audio.IntroSoundEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class IntroSoundEngineTest {

    @Test
    fun synthesizeSamples_producesExpectedLengthAndSmoothHeadroom() {
        val sampleRate = 24_000
        val pcm = IntroSoundEngine.synthesizeSamples(sampleRate)

        assertEquals((sampleRate * 3.8f).toInt(), pcm.size)

        val peak = pcm.maxOf { abs(it.toInt()) }
        assertTrue("Expected audible sonic logo peak, got $peak", peak > 4_000)
        assertTrue("Expected soft-limited headroom without clipping, got $peak", peak < Short.MAX_VALUE)

        // Final sample should fade cleanly to silence to avoid audio pop
        val endAbs = abs(pcm.last().toInt())
        assertTrue("Expected clean fade-out at tail, got $endAbs", endAbs < 200)
    }

    @Test
    fun synthesizeSamples_isDeterministicAcrossRuns() {
        val a = IntroSoundEngine.synthesizeSamples(8_000)
        val b = IntroSoundEngine.synthesizeSamples(8_000)
        assertTrue(a.contentEquals(b))
    }
}
