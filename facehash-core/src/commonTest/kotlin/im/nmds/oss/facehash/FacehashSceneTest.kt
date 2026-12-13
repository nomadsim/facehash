package im.nmds.oss.facehash

import im.nmds.oss.facehash.core.FacehashPose
import im.nmds.oss.facehash.core.FacehashProjection
import im.nmds.oss.facehash.core.Intensity3D
import im.nmds.oss.facehash.core.computeFacehash
import im.nmds.oss.facehash.core.createFacehashScene
import im.nmds.oss.facehash.faces.FaceType
import kotlin.math.abs
import kotlin.test.Test
import im.nmds.oss.facehash.core.lerpToFront
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class FacehashSceneTest {

    private fun assertNear(expected: Float, actual: Float, message: String = "") {
        assertTrue(abs(expected - actual) < 1e-3f, "$message expected $expected but was $actual")
    }

    private val identity = FacehashProjection(0f, 0f, 1f, 1f, 0f, 0f)

    private fun assertProjection(expected: FacehashProjection, actual: FacehashProjection) {
        assertNear(expected.translateX, actual.translateX, "translateX")
        assertNear(expected.translateY, actual.translateY, "translateY")
        assertNear(expected.scaleX, actual.scaleX, "scaleX")
        assertNear(expected.scaleY, actual.scaleY, "scaleY")
        assertNear(expected.skewX, actual.skewX, "skewX")
        assertNear(expected.skewY, actual.skewY, "skewY")
    }

    @Test
    fun seedProjectionForRotationMinusOneOne() {
        // "John" hashes to position index 0 => rotation (-1, 1), curved face.
        val scene = createFacehashScene("John", 5, Intensity3D.DRAMATIC)
        assertEquals(-1, scene.data.rotation.x)
        assertEquals(1, scene.data.rotation.y)
        assertProjection(FacehashProjection(5f, 5f, 0.92f, 0.92f, 3.5f, 1.75f), scene.projection)
        assertNear(44f, scene.gradientCenter.x)
        assertNear(44f, scene.gradientCenter.y)
    }

    @Test
    fun mediumProjection() {
        val scene = createFacehashScene("John", 5, Intensity3D.MEDIUM)
        assertProjection(FacehashProjection(3.5f, 3.5f, 0.945f, 0.945f, 2.5f, 1.25f), scene.projection)
        assertNear(46f, scene.gradientCenter.x)
    }

    @Test
    fun frontPoseIsIdentity() {
        val scene = createFacehashScene("John", 5, Intensity3D.DRAMATIC, FacehashPose.FRONT)
        assertProjection(identity, scene.projection)
        assertNear(50f, scene.gradientCenter.x)
        assertNear(50f, scene.gradientCenter.y)
    }

    @Test
    fun noneIntensityIsIdentity() {
        listOf("John", "Alice", "Bob", "Charlie").forEach {
            val scene = createFacehashScene(it, 5, Intensity3D.NONE)
            assertProjection(identity, scene.projection)
            assertNear(50f, scene.gradientCenter.x)
            assertNear(50f, scene.gradientCenter.y)
        }
    }

    @Test
    fun faceBoxPerFaceType() {
        // viewBox sizes: round 63x15, cross 71x23, line 82x8, curved 63x9
        val expectedHeights = mapOf(
            FaceType.ROUND to 60f / (63f / 15f),
            FaceType.CROSS to 60f / (71f / 23f),
            FaceType.LINE to 60f / (82f / 8f),
            FaceType.CURVED to 60f / (63f / 9f)
        )
        // Names chosen so each face type appears (hash % 4: John=3, Alice=0, Bob=1, Charlie=2).
        mapOf("Alice" to FaceType.ROUND, "Bob" to FaceType.CROSS, "Charlie" to FaceType.LINE, "John" to FaceType.CURVED)
            .forEach { (name, type) ->
                val scene = createFacehashScene(name)
                assertEquals(type, scene.data.faceType)
                val h = expectedHeights.getValue(type)
                assertNear(20f, scene.faceBox.x)
                assertNear(60f, scene.faceBox.width)
                assertNear(h, scene.faceBox.height)
                assertNear(37f - h / 2f, scene.faceBox.y)
                assertNear(50f, scene.initialLayout.x)
                assertNear(70f, scene.initialLayout.y)
                assertNear(26f, scene.initialLayout.fontSize)
            }
        assertNear(14.2857f, expectedHeights.getValue(FaceType.ROUND))
        assertNear(8.5714f, expectedHeights.getValue(FaceType.CURVED))
    }

    @Test
    fun blinkTimingsMatchUpstreamFormula() {
        // Expected values cross-checked with the upstream JS formula (hash * 31 as a double).
        // Charlie: hash 1891246254, hash*31 = 58628633874 > Int.MAX_VALUE.
        val expected = mapOf(
            "John" to (2.9f to 4.9f),
            "Alice" to (0.8f to 2.8f),
            "Bob" to (3.5f to 5.5f),
            "Charlie" to (3.4f to 5.4f),
            "Diana" to (1.7f to 3.7f),
            "Zolboobayar" to (0f to 2f)
        )
        expected.forEach { (name, timing) ->
            val blink = computeFacehash(name).blinkTimings
            assertNear(timing.first, blink.left.delay, name)
            assertNear(timing.second, blink.left.duration, name)
            assertEquals(blink.left, blink.right)
        }
    }

    @Test
    fun lerpToFrontInterpolates() {
        val seed = createFacehashScene("John", 5, Intensity3D.DRAMATIC)
        assertProjection(seed.projection, seed.lerpToFront(0f).projection)
        assertNear(seed.gradientCenter.x, seed.lerpToFront(0f).gradientCenter.x)
        val front = seed.lerpToFront(1f)
        assertProjection(identity, front.projection)
        assertNear(50f, front.gradientCenter.x)
        assertNear(50f, front.gradientCenter.y)
        assertProjection(FacehashProjection(2.5f, 2.5f, 0.96f, 0.96f, 1.75f, 0.875f), seed.lerpToFront(0.5f).projection)
    }

    @Test
    fun emptyPaletteIsRejected() {
        assertFailsWith<IllegalArgumentException> { computeFacehash("John", 0) }
    }
}
