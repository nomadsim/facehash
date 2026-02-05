package im.nmds.oss.facehash.core

import im.nmds.oss.facehash.FacehashDefaults
import im.nmds.oss.facehash.faces.FaceType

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
    colorsLength: Int = FacehashDefaults.DEFAULT_COLORS.size
): FacehashData {
    val hash = stringHash(name)
    val faceTypes = FaceType.entries
    val faceIndex = hash % faceTypes.size
    val colorIndex = hash % colorsLength
    val positionIndex = hash % SpherePositions.size
    val position = SpherePositions[positionIndex]

    return FacehashData(
        faceType = faceTypes[faceIndex],
        colorIndex = colorIndex,
        rotation = position,
        initial = if (name.isNotEmpty()) name.first().uppercaseChar().toString() else ""
    )
}
