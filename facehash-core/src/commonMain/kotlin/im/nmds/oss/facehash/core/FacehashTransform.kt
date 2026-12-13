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
) {
    /** Maps the point ([x], [y]). */
    fun map(x: Float, y: Float): FacehashPoint = FacehashPoint(a * x + c * y + tx, b * x + d * y + ty)

    /** Applies this transform, then [next] (CoreGraphics `concatenating`). */
    fun then(next: FacehashAffineTransform): FacehashAffineTransform = FacehashAffineTransform(
        a = a * next.a + b * next.c,
        b = a * next.b + b * next.d,
        c = c * next.a + d * next.c,
        d = c * next.b + d * next.d,
        tx = tx * next.a + ty * next.c + next.tx,
        ty = tx * next.b + ty * next.d + next.ty
    )

    companion object {
        val IDENTITY: FacehashAffineTransform = FacehashAffineTransform(1f, 0f, 0f, 1f, 0f, 0f)

        fun translation(x: Float, y: Float): FacehashAffineTransform = FacehashAffineTransform(1f, 0f, 0f, 1f, x, y)

        fun scale(x: Float, y: Float): FacehashAffineTransform = FacehashAffineTransform(x, 0f, 0f, y, 0f, 0f)
    }
}

/** One of the two eyes. */
enum class FacehashEye { LEFT, RIGHT }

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

/**
 * Final transform for the eyes: maps eye-path coordinates (the face's own view-box, see
 * [im.nmds.oss.facehash.faces.FaceGeometry]) to pixels of an avatar of [side] pixels whose square
 * view-box starts at ([originX], [originY]). It folds in the face box's scale and offset and the
 * projection, so a renderer draws every eye path with this single transform.
 */
fun FacehashScene.eyeTransform(side: Float, originX: Float = 0f, originY: Float = 0f): FacehashAffineTransform {
    val unit = side / FacehashStyle.VIEW_BOX
    val box = FacehashAffineTransform
        .scale(faceBox.width * unit / faceGeometry.viewBoxWidth, faceBox.height * unit / faceGeometry.viewBoxHeight)
        .then(FacehashAffineTransform.translation(originX + faceBox.x * unit, originY + faceBox.y * unit))
    return box.then(projection.toAffineTransform(side, originX, originY))
}

/**
 * [eyeTransform] preceded by a vertical [blinkScale] of [eye] about the centre of its bounds
 * (1 = open, [FacehashStyle.BLINK_CLOSED_SCALE] = closed).
 */
fun FacehashScene.eyeTransform(
    side: Float,
    originX: Float,
    originY: Float,
    eye: FacehashEye,
    blinkScale: Float
): FacehashAffineTransform {
    val bounds = if (eye == FacehashEye.LEFT) faceGeometry.leftEyeBounds else faceGeometry.rightEyeBounds
    val blink = FacehashAffineTransform.translation(-bounds.centerX, -bounds.centerY)
        .then(FacehashAffineTransform.scale(1f, blinkScale))
        .then(FacehashAffineTransform.translation(bounds.centerX, bounds.centerY))
    return blink.then(eyeTransform(side, originX, originY))
}
