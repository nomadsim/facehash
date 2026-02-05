package im.nmds.oss.facehash.core

import kotlin.math.abs

private const val HashShiftBits = 5

/**
 * Generates a consistent numeric hash from a string.
 * Used to deterministically select faces and colors for avatars.
 *
 * @param str The input string to hash
 * @return A positive 32-bit integer hash
 */
fun stringHash(str: String): Int {
    var hash = 0
    for (char in str) {
        hash = (hash shl HashShiftBits) - hash + char.code
        hash = hash and hash // Keep as 32-bit integer (redundant in Kotlin but matches JS)
    }
    return abs(hash)
}
