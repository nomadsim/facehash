package im.nmds.oss.facehash.core

import im.nmds.oss.facehash.faces.FaceType

/** Size of the default palette. */
val DefaultColorCount: Int get() = FacehashPalette.DEFAULT_COLORS_ARGB.size
private const val BlinkSeedMultiplier = 31L
private const val BlinkModulo = 40L
private const val BlinkDivisor = 10f
private const val BlinkBaseDuration = 2f

/**
 * Computes deterministic face properties from a name string.
 * Pure function with no side effects.
 *
 * @param name The string to generate face from
 * @param colorsLength Number of colors available (for modulo)
 * @return FacehashData containing face type, color index, rotation, and initial
 */
fun computeFacehash(
    name: String,
    colorsLength: Int = FacehashPalette.DEFAULT_COLORS_ARGB.size
): FacehashData = computeFacehash(name, stringHash(name), colorsLength)

/** [computeFacehash] for an already computed [hash] of [name]. */
internal fun computeFacehash(name: String, hash: Int, colorsLength: Int): FacehashData {
    require(colorsLength > 0) { "colorsLength must be positive, was $colorsLength" }
    val faceTypes = FaceType.entries
    val faceIndex = hash % faceTypes.size
    val colorIndex = hash % colorsLength
    val positionIndex = hash % SpherePositions.size
    val position = SpherePositions[positionIndex]

    // Long arithmetic: JS `hash * 31` is a double and does not overflow.
    val blinkMod = (hash.toLong() * BlinkSeedMultiplier % BlinkModulo).toFloat() / BlinkDivisor
    val blinkTiming = BlinkTiming(delay = blinkMod, duration = BlinkBaseDuration + blinkMod)

    return FacehashData(
        faceType = faceTypes[faceIndex],
        colorIndex = colorIndex,
        rotation = position,
        initial = if (name.isNotEmpty()) name.first().uppercaseChar().toString() else "",
        blinkTimings = BlinkTimings(left = blinkTiming, right = blinkTiming)
    )
}
