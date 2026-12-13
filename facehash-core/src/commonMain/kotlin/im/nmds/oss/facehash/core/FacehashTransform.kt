package im.nmds.oss.facehash.core

import kotlin.math.PI
import kotlin.math.tan

private const val PercentDivisor = 100f
private const val DegreesPerHalfTurn = 180f
private const val Half = 2f

/**
 * 2D affine transform mapping (x, y) to (a*x + c*y + tx, b*x + d*y + ty).
 * Same convention as CoreGraphics `CGAffineTransform`.
 */
data class FacehashAffineTransform(
    val a: Float,
    val b: Float,
    val c: Float,
    val d: Float,
    val tx: Float,
    val ty: Float
)

/**
 * Converts this projection to an affine transform in pixels for an avatar of [side] pixels whose
 * square view-box starts at ([originX], [originY]). Equals translate * skew * scale applied about
 * the view-box centre; translation is in percent of [side], skews in degrees.
 */
fun FacehashProjection.toAffineTransform(
    side: Float,
    originX: Float = 0f,
    originY: Float = 0f
): FacehashAffineTransform {
    val tanX = tan(skewX * PI.toFloat() / DegreesPerHalfTurn)
    val tanY = tan(skewY * PI.toFloat() / DegreesPerHalfTurn)
    val m00 = scaleX
    val m10 = tanY * scaleX
    val m01 = tanX * scaleY
    val m11 = scaleY
    val centerX = originX + side / Half
    val centerY = originY + side / Half
    val moveX = translateX / PercentDivisor * side
    val moveY = translateY / PercentDivisor * side
    return FacehashAffineTransform(
        a = m00,
        b = m10,
        c = m01,
        d = m11,
        tx = centerX + moveX - (m00 * centerX + m01 * centerY),
        ty = centerY + moveY - (m10 * centerX + m11 * centerY)
    )
}
