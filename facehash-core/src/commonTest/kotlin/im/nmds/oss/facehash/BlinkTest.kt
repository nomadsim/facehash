package im.nmds.oss.facehash

import im.nmds.oss.facehash.core.BlinkTiming
import im.nmds.oss.facehash.core.CubicBezier
import im.nmds.oss.facehash.core.FacehashStyle
import im.nmds.oss.facehash.core.scaleAt
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BlinkTest {
    private fun near(e: Float, a: Float) = assertTrue(abs(e - a) < 1e-3f, "expected $e but was $a")

    private val timing = BlinkTiming(delay = 1f, duration = 4f)

    @Test
    fun openBeforeDelay() = assertEquals(1f, timing.scaleAt(0.5f))

    @Test
    fun openMidCycle() = near(1f, timing.scaleAt(1f + 0.5f * 4f))

    @Test
    fun closedAtClosedPhase() = near(FacehashStyle.BLINK_CLOSED_SCALE, timing.scaleAt(1f + FacehashStyle.BLINK_CLOSED_AT * 4f))

    @Test
    fun midClosingSegmentIsBetween() {
        val phase = (FacehashStyle.BLINK_OPEN_UNTIL + FacehashStyle.BLINK_CLOSED_AT) / 2f
        val v = timing.scaleAt(1f + phase * 4f)
        assertTrue(v > FacehashStyle.BLINK_CLOSED_SCALE && v < 1f, "was $v")
    }

    @Test
    fun zeroDurationIsOpen() = assertEquals(1f, BlinkTiming(0f, 0f).scaleAt(3f))

    @Test
    fun linearBezierIsIdentity() {
        val linear = CubicBezier(0f, 0f, 1f, 1f)
        for (x in listOf(0.1f, 0.25f, 0.5f, 0.9f)) near(x, linear.ease(x))
        assertEquals(0f, linear.ease(0f))
        assertEquals(1f, linear.ease(1f))
        assertEquals(0f, linear.ease(-1f))
        assertEquals(1f, linear.ease(2f))
    }

    @Test
    fun easingIsMonotonicAndSymmetric() {
        near(0.5f, FacehashStyle.BLINK_EASING.ease(0.5f))
        assertTrue(FacehashStyle.HOVER_EASING.ease(0.3f) < FacehashStyle.HOVER_EASING.ease(0.6f))
    }
}
