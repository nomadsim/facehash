package im.nmds.oss.facehash.core

import im.nmds.oss.facehash.faces.FaceType

/**
 * Rotation position for 3D effect (-1, 0, or 1 for each axis)
 */
data class Rotation(val x: Int, val y: Int)

/**
 * Result of computing a facehash from a name string.
 */
data class FacehashData(
    /** The face type to render */
    val faceType: FaceType,
    /** Index into the colors array */
    val colorIndex: Int,
    /** Rotation position for 3D effect */
    val rotation: Rotation,
    /** First letter of the name, uppercase */
    val initial: String,
    /** Deterministic blink timing for each eye */
    val blinkTimings: BlinkTimings
)

/** Blink timing in seconds: initial [delay] and cycle [duration]. */
data class BlinkTiming(val delay: Float, val duration: Float)

data class BlinkTimings(val left: BlinkTiming, val right: BlinkTiming)

/**
 * Sphere positions for 3D rotation effect.
 * 9 positions covering all combinations of -1, 0, 1 for x and y axes.
 */
internal val SpherePositions = listOf(
    Rotation(-1, 1),  // down-right
    Rotation(1, 1),   // up-right
    Rotation(1, 0),   // up
    Rotation(0, 1),   // right
    Rotation(-1, 0),  // down
    Rotation(0, 0),   // center
    Rotation(0, -1),  // left
    Rotation(-1, -1), // down-left
    Rotation(1, -1)   // up-left
)
