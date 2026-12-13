package im.nmds.oss.facehash

import im.nmds.oss.facehash.core.FacehashAffineTransform
import im.nmds.oss.facehash.core.FacehashProjection
import im.nmds.oss.facehash.core.toAffineTransform
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.tan
import kotlin.test.Test
import kotlin.test.assertTrue

class FacehashTransformTest {
    private fun near(e: Float, a: Float) = assertTrue(abs(e - a) < 1e-3f, "expected $e but was $a")

    private fun FacehashAffineTransform.apply(x: Float, y: Float) = (a * x + c * y + tx) to (b * x + d * y + ty)

    @Test
    fun identityProjectionGivesIdentityTransform() {
        val t = FacehashProjection(0f, 0f, 1f, 1f, 0f, 0f).toAffineTransform(side = 80f, originX = 5f, originY = 7f)
        near(1f, t.a); near(0f, t.b); near(0f, t.c); near(1f, t.d); near(0f, t.tx); near(0f, t.ty)
    }

    @Test
    fun translateIsPercentOfSide() {
        val t = FacehashProjection(10f, -5f, 1f, 1f, 0f, 0f).toAffineTransform(side = 200f)
        near(20f, t.tx)
        near(-10f, t.ty)
    }

    @Test
    fun centreStaysFixedForSkewAndScale() {
        val t = FacehashProjection(0f, 0f, 0.9f, 0.8f, 3.5f, 1.75f).toAffineTransform(side = 100f, originX = 10f, originY = 20f)
        val (x, y) = t.apply(60f, 70f)
        near(60f, x)
        near(70f, y)
    }

    @Test
    fun nonCentrePointMatchesIndependentComposition() {
        val p = FacehashProjection(translateX = 4f, translateY = -6f, scaleX = 0.8f, scaleY = 1.1f, skewX = 7f, skewY = -3f)
        val side = 50f
        val t = p.toAffineTransform(side = side, originX = 3f, originY = 9f)
        val cx = 3f + side / 2f
        val cy = 9f + side / 2f
        val tanX = tan(7.0 * PI / 180.0).toFloat()
        val tanY = tan(-3.0 * PI / 180.0).toFloat()
        for ((px, py) in listOf(10f to 15f, 40f to 55f, cx + 12f to cy - 7f)) {
            // Pivot about the centre: scale, then skew, then translate.
            val dx = px - cx
            val dy = py - cy
            val sx = dx * 0.8f
            val sy = dy * 1.1f
            val kx = sx + tanX * sy
            val ky = tanY * sx + sy
            val ex = cx + 4f / 100f * side + kx
            val ey = cy - 6f / 100f * side + ky
            val (x, y) = t.apply(px, py)
            near(ex, x)
            near(ey, y)
        }
    }
}
