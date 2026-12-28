package com.ajasra.nowclock

import com.ajasra.nowclock.eink.ClockState
import com.ajasra.nowclock.eink.EInkBuffer
import com.ajasra.nowclock.eink.NowConfig
import com.ajasra.nowclock.eink.WatchfaceId
import com.ajasra.nowclock.faces.FeelingAliveFace
import com.ajasra.nowclock.faces.ReEntryFace
import com.ajasra.nowclock.faces.SagacityFace
import com.ajasra.nowclock.faces.WatchfaceEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchfacesTest {

    private fun countInk(buf: EInkBuffer): Int = buf.pixels.count { it.toInt() != 0 }

    @Test
    fun einkRotationMapsCornersCorrectly() {
        val buf = EInkBuffer(200, 200)
        buf.setRotation(1)
        buf.setPixel(10, 5, 1)
        buf.setRotation(0)
        assertEquals(1, buf.getPixel(194, 10))
    }

    @Test
    fun feelingAliveMatches365By30Approximation() {
        val cfg = NowConfig(birthYear = 1988, birthMonth = 5, birthDay = 10, targetWeeks = 4000)
        val state = ClockState(12, 0, 0, day = 10, month = 5, year = 2026, dayOfYear = 130)
        val passed = FeelingAliveFace.computeDaysPassed(state, cfg)
        assertEquals(38 * 365, passed)
        val pct = FeelingAliveFace.computeLifeProgressPercent(passed, 4000)
        assertTrue(pct in 49.0..50.0)
        val left = FeelingAliveFace.computeWeeksLeft(passed, 4000)
        assertEquals(4000 - (passed / 7), left)
    }

    @Test
    fun sagacityNeverReturnsNaNOrInfinity() {
        for (count in 0..100) {
            val c = SagacityFace.computeCoeff(count, 14)
            assertFalse("NaN at count=$count", c.isNaN())
            assertTrue("Infinite at count=$count", c.isFinite())
        }
    }

    @Test
    fun reentryCycleHasExactlyTwelveCoincidences() {
        val cycleComplete = ReEntryFace.buildCycle(true)
        val cycleAbsent = ReEntryFace.buildCycle(false)
        assertEquals(720, cycleComplete.size)
        assertEquals(12, cycleComplete.count { it.distance == 0 })
        assertEquals(12, cycleAbsent.count { it.distance == 0 })
        // At 04:20 (index 260), distance must be 0
        assertEquals(0, cycleComplete[4 * 60 + 20].distance)
    }

    @Test
    fun allSixWatchfacesRenderNonEmptyFramesAcrossEdgeTimes() {
        val times = listOf(
            ClockState(0, 0, 0, 1, 1, 2026, 1),
            ClockState(4, 20, 0, 15, 6, 2026, 166),
            ClockState(12, 30, 0, 31, 12, 2026, 365),
            ClockState(23, 59, 0, 28, 12, 2026, 362)
        )
        val buf = EInkBuffer(200, 200)
        val dummyBase = ByteArray(5000)
        for (face in WatchfaceId.entries) {
            for (t in times) {
                val cfg = NowConfig(activeFace = face, reentryTrace = 50, reentryScale = "minutes")
                WatchfaceEngine.render(buf, face, t, cfg, showDigital = false, balanceBases = List(3) { dummyBase })
                assertEquals("Rotation leaked by ${face.code}", 0, buf.rotation)
                // Text-only faces (Feeling Alive) need a text rasterizer; all geometric faces must draw ink
                if (face != WatchfaceId.FEELING_ALIVE) {
                    assertTrue("Empty frame for ${face.code} at ${t.hour}:${t.minute}", countInk(buf) > 0)
                }
            }
        }
    }
}
