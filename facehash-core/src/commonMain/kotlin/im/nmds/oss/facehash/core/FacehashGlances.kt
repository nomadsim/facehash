package im.nmds.oss.facehash.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * One idle glance: wait [waitMillis] at rest, turn to [target], hold it for [holdMillis], then
 * return to rest. [target] is an absolute rotation, not an offset from the rest pose.
 */
data class FacehashGlance(val waitMillis: Long, val target: FacehashRotation, val holdMillis: Long)

/** Pure scheduler for idle glances. Renderers loop: `next()`, wait, turn, hold, return. */
object FacehashGlances {
    const val MIN_WAIT_MILLIS: Long = 4_000
    const val MAX_WAIT_MILLIS: Long = 10_000
    const val MIN_HOLD_MILLIS: Long = 700
    const val MAX_HOLD_MILLIS: Long = 1_600

    /** Smallest glance, as a fraction of a full turn. */
    const val MIN_TURN: Float = 0.55f

    /** Largest glance, as a fraction of a full turn. */
    const val MAX_TURN: Float = 1f

    /**
     * Next glance: wait uniform in [MIN_WAIT_MILLIS, MAX_WAIT_MILLIS], hold uniform in
     * [MIN_HOLD_MILLIS, MAX_HOLD_MILLIS], and a target of magnitude uniform in
     * [MIN_TURN, MAX_TURN] in a uniformly random direction (so it lies in the unit disc).
     */
    fun next(random: Random): FacehashGlance {
        val wait = random.nextLong(MIN_WAIT_MILLIS, MAX_WAIT_MILLIS + 1)
        val hold = random.nextLong(MIN_HOLD_MILLIS, MAX_HOLD_MILLIS + 1)
        val turn = MIN_TURN + (MAX_TURN - MIN_TURN) * random.nextFloat()
        val angle = random.nextDouble(0.0, 2.0 * PI)
        val target = FacehashRotation(x = (turn * sin(angle)).toFloat(), y = (turn * cos(angle)).toFloat())
        return FacehashGlance(waitMillis = wait, target = target, holdMillis = hold)
    }

    /** [next] with the default random source (convenient from Swift). */
    fun next(): FacehashGlance = next(Random.Default)

    /** [next] with a seeded random source, reproducible on every platform. */
    fun next(seed: Long): FacehashGlance = next(Random(seed))
}
