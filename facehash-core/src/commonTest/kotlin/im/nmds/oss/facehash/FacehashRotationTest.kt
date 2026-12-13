package im.nmds.oss.facehash

import im.nmds.oss.facehash.core.FacehashAffineTransform
import im.nmds.oss.facehash.core.FacehashPose
import im.nmds.oss.facehash.core.FacehashProjection
import im.nmds.oss.facehash.core.FacehashRestPose
import im.nmds.oss.facehash.core.FacehashRotation
import im.nmds.oss.facehash.core.Intensity3D
import im.nmds.oss.facehash.core.createFacehashScene
import im.nmds.oss.facehash.core.facehashProjection
import im.nmds.oss.facehash.core.facehashRestRotation
import im.nmds.oss.facehash.core.lerpToFront
import im.nmds.oss.facehash.core.posedAt
import im.nmds.oss.facehash.core.toAffineTransform
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class FacehashRotationTest {

    private val names = List(300) { "user-$it" } + listOf("John", "Alice", "Bob", "", "ß", "李")
    private val intensities = Intensity3D.entries

    private fun near(expected: Float, actual: Float, message: String = "") {
        assertTrue(abs(expected - actual) < 1e-4f, "$message expected $expected but was $actual")
    }

    private fun assertProjection(expected: FacehashProjection, actual: FacehashProjection) {
        near(expected.translateX, actual.translateX, "translateX")
        near(expected.translateY, actual.translateY, "translateY")
        near(expected.scaleX, actual.scaleX, "scaleX")
        near(expected.scaleY, actual.scaleY, "scaleY")
        near(expected.skewX, actual.skewX, "skewX")
        near(expected.skewY, actual.skewY, "skewY")
    }

    private fun assertRotation(x: Float, y: Float, actual: FacehashRotation) {
        near(x, actual.x, "x")
        near(y, actual.y, "y")
    }

    /** The pre-rotation formula for integer rotations, kept here as the reference. */
    private fun oldProjection(rx: Int, ry: Int, i: Intensity3D): FacehashProjection {
        val (translate, compress, skewX, skewY) = when (i) {
            Intensity3D.NONE -> listOf(0f, 0f, 0f, 0f)
            Intensity3D.SUBTLE -> listOf(2.25f, 0.035f, 1.5f, 0.75f)
            Intensity3D.MEDIUM -> listOf(3.5f, 0.055f, 2.5f, 1.25f)
            Intensity3D.DRAMATIC -> listOf(5f, 0.08f, 3.5f, 1.75f)
        }
        return FacehashProjection(
            translateX = ry * translate,
            translateY = -rx * translate,
            scaleX = 1f - abs(ry) * compress,
            scaleY = 1f - abs(rx) * compress,
            skewX = -rx * skewX,
            skewY = ry * skewY
        )
    }

    private fun oldGradient(rx: Int, ry: Int, i: Intensity3D): Pair<Float, Float> {
        val shift = when (i) {
            Intensity3D.NONE -> 0f
            Intensity3D.SUBTLE -> 2.5f
            Intensity3D.MEDIUM -> 4f
            Intensity3D.DRAMATIC -> 6f
        }
        return (50f - ry * shift) to (50f + rx * shift)
    }

    @Test
    fun rotationSceneMatchesSeedSceneAndOldFormula() {
        for (name in names) for (i in intensities) {
            val seed = createFacehashScene(name, 5, i, FacehashPose.SEED)
            val rot = seed.data.rotation
            val viaRotation = createFacehashScene(name, 5, i, rotation = FacehashRotation(rot.x.toFloat(), rot.y.toFloat()))
            assertEquals(seed.projection, viaRotation.projection, "$name $i")
            assertEquals(seed.gradientCenter, viaRotation.gradientCenter, "$name $i")
            assertEquals(seed.rotation, viaRotation.rotation)
            assertProjection(oldProjection(rot.x, rot.y, i), seed.projection)
            val (gx, gy) = oldGradient(rot.x, rot.y, i)
            near(gx, seed.gradientCenter.x)
            near(gy, seed.gradientCenter.y)
        }
    }

    @Test
    fun johnDramaticHardCoded() {
        val scene = createFacehashScene("John", 5, Intensity3D.DRAMATIC, FacehashPose.SEED)
        assertProjection(FacehashProjection(5f, 5f, 0.92f, 0.92f, 3.5f, 1.75f), scene.projection)
        near(44f, scene.gradientCenter.x)
        near(44f, scene.gradientCenter.y)
        assertEquals(FacehashRotation(-1f, 1f), scene.rotation)
    }

    @Test
    fun frontIsRotationZeroIsIdentity() {
        val identity = FacehashProjection(0f, 0f, 1f, 1f, 0f, 0f)
        for (name in names) for (i in intensities) {
            val front = createFacehashScene(name, 5, i, FacehashPose.FRONT)
            val zero = createFacehashScene(name, 5, i, rotation = FacehashRotation(0f, 0f))
            assertEquals(front.projection, zero.projection)
            assertEquals(front.gradientCenter, zero.gradientCenter)
            assertEquals(FacehashPose.FRONT, zero.pose)
            assertProjection(identity, zero.projection)
            near(50f, zero.gradientCenter.x)
            near(50f, zero.gradientCenter.y)
        }
        assertEquals(FacehashRotation(0f, 0f), FacehashRotation.FRONT)
    }

    @Test
    fun posedAtMatchesFreshCreation() {
        val rotations = listOf(
            FacehashRotation(0.3f, -0.7f), FacehashRotation(-1f, 1f), FacehashRotation(0f, 0f),
            FacehashRotation(0.5f, 0.5f)
        )
        for (name in names.take(40)) for (i in intensities) for (r in rotations) {
            val base = createFacehashScene(name, 5, i, FacehashPose.FRONT)
            val posed = base.posedAt(r)
            val fresh = createFacehashScene(name, 5, i, rotation = r)
            assertEquals(fresh.projection, posed.projection)
            assertEquals(fresh.gradientCenter, posed.gradientCenter)
            assertEquals(r, posed.rotation)
            assertEquals(base.restRotation, posed.restRotation)
            assertEquals(i, posed.intensity3d)
        }
    }

    @Test
    fun lerpToFrontEqualsPosedAtScaledRotation() {
        for (name in names.take(40)) for (i in intensities) for (p in listOf(0f, 0.25f, 0.5f, 1f)) {
            val scene = createFacehashScene(name, 5, i, FacehashPose.SEED)
            val lerped = scene.lerpToFront(p)
            val r = scene.rotation
            val expected = scene.posedAt(FacehashRotation(r.x * (1 - p), r.y * (1 - p)))
            assertProjection(expected.projection, lerped.projection)
            near(expected.gradientCenter.x, lerped.gradientCenter.x)
            near(expected.gradientCenter.y, lerped.gradientCenter.y)
            assertRotation(expected.rotation.x, expected.rotation.y, lerped.rotation)
        }
    }

    @Test
    fun rotationOutsideRangeIsClamped() {
        for (i in intensities) {
            assertEquals(
                facehashProjection(FacehashRotation(1f, -1f), i),
                facehashProjection(FacehashRotation(7f, -3.5f), i)
            )
            assertEquals(
                facehashProjection(FacehashRotation(-1f, 0.4f), i),
                facehashProjection(FacehashRotation(-2f, 0.4f), i)
            )
        }
        val a = createFacehashScene("John", 5, Intensity3D.DRAMATIC, rotation = FacehashRotation(9f, 9f))
        val b = createFacehashScene("John", 5, Intensity3D.DRAMATIC, rotation = FacehashRotation(1f, 1f))
        assertEquals(b.projection, a.projection)
        assertEquals(b.gradientCenter, a.gradientCenter)
    }

    @Test
    fun lookAtCentreIsFront() {
        assertRotation(0f, 0f, FacehashRotation.lookAt(0.5f, 0.5f))
    }

    @Test
    fun lookAtAxes() {
        assertRotation(0f, 1f, FacehashRotation.lookAt(1f, 0.5f))
        assertRotation(0f, -1f, FacehashRotation.lookAt(0f, 0.5f))
        assertRotation(1f, 0f, FacehashRotation.lookAt(0.5f, 0f))
        assertRotation(-1f, 0f, FacehashRotation.lookAt(0.5f, 1f))
        assertRotation(0f, 0.5f, FacehashRotation.lookAt(0.75f, 0.5f))
        assertRotation(0.5f, 0f, FacehashRotation.lookAt(0.5f, 0.25f))
    }

    @Test
    fun lookAtFarPointsAreClampedKeepingDirection() {
        val r = FacehashRotation.lookAt(3f, -2f)
        // turnRight = 5, tipUp = 5 -> unit vector (1/sqrt 2, 1/sqrt 2)
        val k = 1f / sqrt(2f)
        assertRotation(k, k, r)
        near(1f, sqrt(r.x * r.x + r.y * r.y))
        val far = FacehashRotation.lookAt(-10f, 0.5f)
        assertRotation(0f, -1f, far)
    }

    @Test
    fun lookAtInsideDiscIsNotClamped() {
        // Corner of the avatar is outside the disc; (0.6, 0.4) is well inside.
        val r = FacehashRotation.lookAt(0.6f, 0.4f)
        assertRotation(0.2f, 0.2f, r)
        val corner = FacehashRotation.lookAt(1f, 0f)
        near(1f, sqrt(corner.x * corner.x + corner.y * corner.y))
    }

    @Test
    fun restPoseSeedMatchesSeedRotation() {
        for (name in names) {
            val seed = createFacehashScene(name, 5).data.rotation
            assertEquals(
                FacehashRotation(seed.x.toFloat(), seed.y.toFloat()),
                facehashRestRotation(name, FacehashRestPose.SEED)
            )
        }
    }

    @Test
    fun avoidFrontNeverFrontAndKeepsNonZeroSeeds() {
        var zeroSeeds = 0
        val seen = HashSet<FacehashRotation>()
        for (i in 0 until 5000) {
            val name = "name-$i-${i * 7919}"
            val seed = facehashRestRotation(name, FacehashRestPose.SEED)
            val avoid = facehashRestRotation(name, FacehashRestPose.SEED_AVOID_FRONT)
            assertNotEquals(FacehashRotation.FRONT, avoid, name)
            if (seed == FacehashRotation.FRONT) {
                zeroSeeds++
                seen += avoid
            } else {
                assertEquals(seed, avoid, name)
            }
        }
        assertTrue(zeroSeeds > 200, "expected many zero seeds, got $zeroSeeds")
        assertTrue(seen.size >= 6, "expected a spread of replacement positions, got ${seen.size}")
    }

    @Test
    fun avoidFrontHardCodedValues() {
        // These names hash to position index 5 (centre); expected values derived from
        // NonFrontPositions[(stringHash / 9) % 8] and must be stable on every platform.
        val expected = mapOf(
            "h" to FacehashRotation(0f, 1f),
            "q" to FacehashRotation(-1f, 0f),
            "z" to FacehashRotation(0f, -1f),
            "D" to FacehashRotation(1f, -1f),
            "M" to FacehashRotation(-1f, 1f),
            "V" to FacehashRotation(1f, 1f),
            "Bob" to FacehashRotation(-1f, 1f),
            "Carol" to FacehashRotation(-1f, 0f)
        )
        for ((name, rotation) in expected) {
            assertEquals(FacehashRotation.FRONT, facehashRestRotation(name, FacehashRestPose.SEED), name)
            assertEquals(rotation, facehashRestRotation(name, FacehashRestPose.SEED_AVOID_FRONT), name)
        }
    }

    @Test
    fun sceneWithAvoidFrontProjectsRestRotation() {
        for (i in intensities) {
            val scene = createFacehashScene("h", 5, i, restPose = FacehashRestPose.SEED_AVOID_FRONT)
            assertEquals(FacehashRotation(0f, 1f), scene.restRotation)
            assertEquals(FacehashRotation(0f, 1f), scene.rotation)
            assertEquals(facehashProjection(FacehashRotation(0f, 1f), i), scene.projection)
            val front = createFacehashScene("h", 5, i, restPose = FacehashRestPose.SEED_AVOID_FRONT, pose = FacehashPose.FRONT)
            assertEquals(FacehashRotation.FRONT, front.rotation)
            assertEquals(FacehashRotation(0f, 1f), front.restRotation)
        }
        val posed = createFacehashScene("h", 5, Intensity3D.MEDIUM, rotation = FacehashRotation(0.2f, 0.2f), restPose = FacehashRestPose.SEED_AVOID_FRONT)
        assertEquals(FacehashRotation(0f, 1f), posed.restRotation)
    }

    @Test
    fun affineThenMatchesSequentialMap() {
        val a = createFacehashScene("John", 5, Intensity3D.DRAMATIC).projection.toAffineTransform(120f, 3f, 4f)
        val b = FacehashAffineTransform.scale(1.5f, 0.5f).then(FacehashAffineTransform.translation(7f, -2f))
        val points = listOf(0f to 0f, 10f to 20f, -5f to 3.5f, 100f to 100f)
        val combined = a.then(b)
        for ((x, y) in points) {
            val step = a.map(x, y)
            val expected = b.map(step.x, step.y)
            val actual = combined.map(x, y)
            near(expected.x, actual.x)
            near(expected.y, actual.y)
        }
        val id = FacehashAffineTransform.IDENTITY
        assertEquals(a, a.then(id))
        assertEquals(a, id.then(a))
        val t = FacehashAffineTransform.translation(3f, 4f).map(1f, 1f)
        near(4f, t.x)
        near(5f, t.y)
    }
}
