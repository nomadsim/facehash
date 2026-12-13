package im.nmds.oss.facehash.core

import kotlin.math.sqrt

private const val Center = 0.5f
private const val FullTurnDistance = 0.5f

/**
 * Continuous pose of the face. [x] tips the face up (positive) or down (negative), [y] turns it
 * right (positive) or left (negative). Each axis is meant to be in [-1, 1]; values outside are
 * clamped when projected, so spring overshoot is harmless.
 *
 * The seeded [Rotation] of a name maps to `FacehashRotation(rotation.x, rotation.y)`.
 */
data class FacehashRotation(val x: Float, val y: Float) {

    /** This rotation with each axis clamped to [-1, 1]. */
    fun clamped(): FacehashRotation = FacehashRotation(x.coerceIn(-1f, 1f), y.coerceIn(-1f, 1f))

    companion object {
        /** Looking straight ahead. */
        val FRONT: FacehashRotation = FacehashRotation(0f, 0f)

        /**
         * Rotation that makes the face look toward a point given in fractions of the avatar side
         * ((0, 0) is the top-left corner, (0.5, 0.5) the centre). The centre gives [FRONT], a
         * point 0.5 from the centre gives a full turn, and the result is clamped to the unit disc.
         */
        fun lookAt(x: Float, y: Float): FacehashRotation {
            var turnRight = (x - Center) / FullTurnDistance
            var tipUp = (Center - y) / FullTurnDistance
            val length = sqrt(turnRight * turnRight + tipUp * tipUp)
            if (length > 1f) {
                turnRight /= length
                tipUp /= length
            }
            return FacehashRotation(x = tipUp, y = turnRight)
        }
    }
}

/** Converts a seeded integer rotation to a continuous one. */
fun Rotation.toFacehashRotation(): FacehashRotation = FacehashRotation(x.toFloat(), y.toFloat())

/** Which rotation a face rests at when nothing else drives it. */
enum class FacehashRestPose {
    /** The seeded rotation, which is straight ahead for one name in nine. */
    SEED,

    /**
     * The seeded rotation, except that a straight-ahead seed is replaced by one of the 8
     * non-zero positions, chosen deterministically from the name's hash.
     */
    SEED_AVOID_FRONT
}

/** The 8 sphere positions other than the centre, in [SpherePositions] order. */
internal val NonFrontPositions: List<Rotation> = SpherePositions.filter { it.x != 0 || it.y != 0 }

/**
 * Resting rotation of [name] under [restPose]. Identical on every platform: it only depends on
 * [stringHash]. For [FacehashRestPose.SEED_AVOID_FRONT], a (0, 0) seed becomes
 * `NonFrontPositions[(hash / 9) % 8]`, which uses hash bits the seed position did not.
 */
fun facehashRestRotation(name: String, restPose: FacehashRestPose = FacehashRestPose.SEED): FacehashRotation =
    restRotationForHash(stringHash(name), restPose)

/** [facehashRestRotation] for an already computed name [hash]. */
internal fun restRotationForHash(hash: Int, restPose: FacehashRestPose): FacehashRotation {
    val seed = SpherePositions[hash % SpherePositions.size]
    val avoid = restPose == FacehashRestPose.SEED_AVOID_FRONT && seed.x == 0 && seed.y == 0
    val position = if (avoid) NonFrontPositions[(hash / SpherePositions.size) % NonFrontPositions.size] else seed
    return position.toFacehashRotation()
}
