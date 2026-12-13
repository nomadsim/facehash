package im.nmds.oss.facehash.core

import kotlin.math.abs

private const val NewtonIterations = 8
private const val BisectionIterations = 40
private const val Tolerance = 1e-6
private const val MinSlope = 1e-6
private const val Three = 3.0

/** CSS-style cubic-bezier easing through (0,0), ([x1],[y1]), ([x2],[y2]), (1,1). */
data class CubicBezier(val x1: Float, val y1: Float, val x2: Float, val y2: Float) {
    /** Maps [x] (clamped to 0..1) to the eased value; `ease(0) == 0` and `ease(1) == 1`. */
    fun ease(x: Float): Float {
        if (x <= 0f) return 0f
        if (x >= 1f) return 1f
        val target = x.toDouble()
        var t = target
        var solved = false
        for (i in 0 until NewtonIterations) {
            val err = sample(t, x1.toDouble(), x2.toDouble()) - target
            if (abs(err) < Tolerance) { solved = true; break }
            val slope = slope(t, x1.toDouble(), x2.toDouble())
            if (abs(slope) < MinSlope) break
            t -= err / slope
            if (t < 0.0 || t > 1.0) break
        }
        if (!solved && (t < 0.0 || t > 1.0 || abs(sample(t, x1.toDouble(), x2.toDouble()) - target) >= Tolerance)) {
            var low = 0.0
            var high = 1.0
            t = target
            for (i in 0 until BisectionIterations) {
                val v = sample(t, x1.toDouble(), x2.toDouble())
                if (abs(v - target) < Tolerance) break
                if (v < target) low = t else high = t
                t = (low + high) / 2.0
            }
        }
        return sample(t, y1.toDouble(), y2.toDouble()).toFloat()
    }

    private fun sample(t: Double, p1: Double, p2: Double): Double {
        val u = 1.0 - t
        return Three * u * u * t * p1 + Three * u * t * t * p2 + t * t * t
    }

    private fun slope(t: Double, p1: Double, p2: Double): Double {
        val u = 1.0 - t
        return Three * u * u * p1 + 6.0 * u * t * (p2 - p1) + Three * t * t * (1.0 - p2)
    }
}

/**
 * Vertical eye scale [elapsedSeconds] after the start. Stays 1 until [BlinkTiming.delay], then
 * loops every [BlinkTiming.duration]: 1 -> 1 (open until) -> closed scale (closed at) -> 1, with
 * each segment eased by [FacehashStyle.BLINK_EASING].
 */
fun BlinkTiming.scaleAt(elapsedSeconds: Float): Float {
    val local = elapsedSeconds - delay
    if (local < 0f || duration <= 0f) return 1f
    val phase = (local % duration) / duration
    val open = FacehashStyle.BLINK_OPEN_UNTIL
    val closed = FacehashStyle.BLINK_CLOSED_AT
    val closedScale = FacehashStyle.BLINK_CLOSED_SCALE
    val easing = FacehashStyle.BLINK_EASING
    return when {
        phase < open -> 1f
        phase < closed -> 1f + (closedScale - 1f) * easing.ease((phase - open) / (closed - open))
        else -> closedScale + (1f - closedScale) * easing.ease((phase - closed) / (1f - closed))
    }
}
