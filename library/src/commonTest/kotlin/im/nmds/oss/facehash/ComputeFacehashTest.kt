package im.nmds.oss.facehash

import im.nmds.oss.facehash.core.computeFacehash
import im.nmds.oss.facehash.core.stringHash
import im.nmds.oss.facehash.faces.FaceType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Tests for computeFacehash function to verify face selection logic.
 */
class ComputeFacehashTest {

    @Test
    fun testFaceIndexCalculation() {
        // Face index should be hash % 4 (4 face types)
        val names = listOf("John", "Alice", "Bob", "Charlie", "Diana")

        names.forEach { name ->
            val hash = stringHash(name)
            val expectedFaceIndex = hash % FaceType.entries.size
            val result = computeFacehash(name)

            assertEquals(
                FaceType.entries[expectedFaceIndex],
                result.faceType,
                "Face type for '$name' should match hash % 4"
            )
        }
    }

    @Test
    fun testColorIndexCalculation() {
        // Color index should be hash % colorsLength
        val colorsLength = 5
        val names = listOf("John", "Alice", "Bob")

        names.forEach { name ->
            val hash = stringHash(name)
            val expectedColorIndex = hash % colorsLength
            val result = computeFacehash(name, colorsLength)

            assertEquals(
                expectedColorIndex,
                result.colorIndex,
                "Color index for '$name' should be hash % $colorsLength"
            )
        }
    }

    @Test
    fun testColorIndexWithDifferentPaletteSizes() {
        // Test with different palette sizes
        val name = "TestUser"

        listOf(1, 3, 5, 7, 10).forEach { colorsLength ->
            val result = computeFacehash(name, colorsLength)
            assertTrue(
                result.colorIndex in 0 until colorsLength,
                "Color index should be within bounds for palette size $colorsLength"
            )
        }
    }

    @Test
    fun testPositionIndexCalculation() {
        // Position index should be hash % 9 (9 sphere positions)
        val names = listOf("John", "Alice", "Bob", "Charlie", "Diana")

        names.forEach { name ->
            val result = computeFacehash(name)

            // Rotation x and y should be -1, 0, or 1
            assertTrue(
                result.rotation.x in -1..1,
                "Rotation x for '$name' should be -1, 0, or 1"
            )
            assertTrue(
                result.rotation.y in -1..1,
                "Rotation y for '$name' should be -1, 0, or 1"
            )
        }
    }

    @Test
    fun testInitialExtraction() {
        // Initial should be first character, uppercase
        assertEquals("J", computeFacehash("John").initial)
        assertEquals("A", computeFacehash("alice").initial)  // lowercase input
        assertEquals("B", computeFacehash("Bob").initial)
        assertEquals("1", computeFacehash("123").initial)    // numeric
        assertEquals("", computeFacehash("").initial)        // empty string
    }

    @Test
    fun testDeterminism() {
        // Same input should always produce same output
        val name = "ConsistentUser"
        val result1 = computeFacehash(name)
        val result2 = computeFacehash(name)

        assertEquals(result1.faceType, result2.faceType)
        assertEquals(result1.colorIndex, result2.colorIndex)
        assertEquals(result1.rotation, result2.rotation)
        assertEquals(result1.initial, result2.initial)
    }

    @Test
    fun testAllFaceTypesReachable() {
        // Verify that all face types can be generated with appropriate inputs
        val generatedFaceTypes = mutableSetOf<FaceType>()

        // Try many names to cover all face types
        (0..100).forEach { i ->
            val result = computeFacehash("User$i")
            generatedFaceTypes.add(result.faceType)
        }

        // Should have all 4 face types
        assertEquals(
            FaceType.entries.toSet(),
            generatedFaceTypes,
            "All face types should be reachable"
        )
    }

    @Test
    fun testUnicodeNames() {
        // Unicode names should work correctly
        val japaneseResult = computeFacehash("田中太郎")
        val accentResult = computeFacehash("José")

        assertEquals("田", japaneseResult.initial)
        assertEquals("J", accentResult.initial)

        // Should be deterministic
        assertEquals(japaneseResult, computeFacehash("田中太郎"))
        assertEquals(accentResult, computeFacehash("José"))

        // Emoji names still produce deterministic results (initial may be surrogate char)
        val emojiResult = computeFacehash("🎉Party")
        assertEquals(emojiResult, computeFacehash("🎉Party"))
    }

    /**
     * Tests face type selection against TypeScript implementation for parity.
     * These mappings are derived from the TypeScript stringHash function.
     *
     * TypeScript FACE_TYPES order: ["round", "cross", "line", "curved"]
     * Kotlin FaceType enum order: [ROUND, CROSS, LINE, CURVED]
     *
     * Face selection: hash % 4
     *   0 -> ROUND
     *   1 -> CROSS
     *   2 -> LINE
     *   3 -> CURVED
     */
    @Test
    fun testFaceTypeSelectionParityWithTypeScript() {
        // John: hash=2314539, 2314539 % 4 = 3 -> CURVED
        assertEquals(
            FaceType.CURVED,
            computeFacehash("John").faceType,
            "John should have CURVED face"
        )

        // Alice: hash=63350368, 63350368 % 4 = 0 -> ROUND
        assertEquals(
            FaceType.ROUND,
            computeFacehash("Alice").faceType,
            "Alice should have ROUND face"
        )

        // Bob: hash=66965, 66965 % 4 = 1 -> CROSS
        assertEquals(
            FaceType.CROSS,
            computeFacehash("Bob").faceType,
            "Bob should have CROSS face"
        )

        // Charlie: hash=1891246254, 1891246254 % 4 = 2 -> LINE
        assertEquals(
            FaceType.LINE,
            computeFacehash("Charlie").faceType,
            "Charlie should have LINE face"
        )

        // Diana: hash=66024207, 66024207 % 4 = 3 -> CURVED
        assertEquals(
            FaceType.CURVED,
            computeFacehash("Diana").faceType,
            "Diana should have CURVED face"
        )

        // Eve: hash=70068, 70068 % 4 = 0 -> ROUND
        assertEquals(
            FaceType.ROUND,
            computeFacehash("Eve").faceType,
            "Eve should have ROUND face"
        )
    }

    /**
     * Additional tests for User names used in demo app
     */
    @Test
    fun testUserNamesFaceTypes() {
        // User1: hash=82025894, 82025894 % 4 = 2 -> LINE
        assertEquals(
            FaceType.LINE,
            computeFacehash("User1").faceType,
            "User1 should have LINE face"
        )

        // User3: hash=82025896, 82025896 % 4 = 0 -> ROUND
        assertEquals(
            FaceType.ROUND,
            computeFacehash("User3").faceType,
            "User3 should have ROUND face"
        )

        // User5: hash=82025898, 82025898 % 4 = 2 -> LINE
        assertEquals(
            FaceType.LINE,
            computeFacehash("User5").faceType,
            "User5 should have LINE face"
        )

        // User6: hash=82025899, 82025899 % 4 = 3 -> CURVED
        assertEquals(
            FaceType.CURVED,
            computeFacehash("User6").faceType,
            "User6 should have CURVED face"
        )
    }
}
