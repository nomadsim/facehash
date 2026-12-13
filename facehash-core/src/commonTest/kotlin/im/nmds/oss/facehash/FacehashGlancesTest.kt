package im.nmds.oss.facehash

import im.nmds.oss.facehash.core.FacehashGlances
import kotlin.math.sqrt
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FacehashGlancesTest {

    @Test
    fun drawsStayInRangeAndCoverBothSigns() {
        val random = Random(42)
        var xPos = false
        var xNeg = false
        var yPos = false
        var yNeg = false
        repeat(5000) {
            val g = FacehashGlances.next(random)
            assertTrue(g.waitMillis in 4000L..10000L, "wait ${g.waitMillis}")
            assertTrue(g.holdMillis in 700L..1600L, "hold ${g.holdMillis}")
            val mag = sqrt(g.target.x * g.target.x + g.target.y * g.target.y)
            assertTrue(mag >= 0.55f - 1e-4f && mag <= 1.0f + 1e-4f, "magnitude $mag")
            if (g.target.x > 0) xPos = true else xNeg = true
            if (g.target.y > 0) yPos = true else yNeg = true
        }
        assertTrue(xPos && xNeg && yPos && yNeg)
    }

    @Test
    fun seededDrawIsReproducible() {
        for (seed in 0L..50L) {
            assertEquals(FacehashGlances.next(seed), FacehashGlances.next(seed))
            assertEquals(FacehashGlances.next(Random(seed)), FacehashGlances.next(seed))
        }
        assertTrue(FacehashGlances.next(1L) != FacehashGlances.next(2L))
    }

    @Test
    fun unseededNextIsInRange() {
        repeat(100) {
            val g = FacehashGlances.next()
            assertTrue(g.waitMillis in FacehashGlances.MIN_WAIT_MILLIS..FacehashGlances.MAX_WAIT_MILLIS)
            assertTrue(g.holdMillis in FacehashGlances.MIN_HOLD_MILLIS..FacehashGlances.MAX_HOLD_MILLIS)
        }
    }
}
