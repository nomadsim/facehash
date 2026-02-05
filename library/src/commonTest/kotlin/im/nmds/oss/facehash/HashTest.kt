package im.nmds.oss.facehash

import im.nmds.oss.facehash.core.stringHash
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * Tests for hash algorithm parity with TypeScript implementation.
 *
 * Reference values generated from TypeScript:
 * node -e "const {stringHash} = require('./vendor/cossistant/packages/facehash/dist'); console.log(stringHash('test'));"
 */
class HashTest {

    @Test
    fun testEmptyString() {
        assertEquals(0, stringHash(""))
    }

    @Test
    fun testSingleCharacter() {
        // 'a'.charCodeAt(0) = 97
        // hash = (0 << 5) - 0 + 97 = 97
        assertEquals(97, stringHash("a"))
    }

    @Test
    fun testSimpleStrings() {
        // These values should match the TypeScript implementation
        // The hash algorithm: hash = ((hash << 5) - hash) + charCode

        // For "ab":
        // Step 1: hash = 0, char = 'a' (97) -> hash = (0 << 5) - 0 + 97 = 97
        // Step 2: hash = 97, char = 'b' (98) -> hash = (97 << 5) - 97 + 98 = 3104 - 97 + 98 = 3105
        assertEquals(3105, stringHash("ab"))
    }

    @Test
    fun testCommonNames() {
        // Test with common names to ensure consistency
        // Values should be deterministic
        val johnHash = stringHash("John")
        val aliceHash = stringHash("Alice")
        val bobHash = stringHash("Bob")

        // Same input should always produce same output
        assertEquals(johnHash, stringHash("John"))
        assertEquals(aliceHash, stringHash("Alice"))
        assertEquals(bobHash, stringHash("Bob"))

        // Different inputs should (likely) produce different outputs
        assertNotEquals(johnHash, aliceHash)
        assertNotEquals(johnHash, bobHash)
        assertNotEquals(aliceHash, bobHash)
    }

    /**
     * Tests hash values against TypeScript implementation for parity.
     * These exact values were generated from the TypeScript stringHash function.
     */
    @Test
    fun testHashParityWithTypeScript() {
        // Reference values from TypeScript implementation
        assertEquals(0, stringHash(""), "Empty string hash mismatch")
        assertEquals(97, stringHash("a"), "Single char 'a' hash mismatch")
        assertEquals(3105, stringHash("ab"), "'ab' hash mismatch")
        assertEquals(2314539, stringHash("John"), "John hash mismatch")
        assertEquals(63350368, stringHash("Alice"), "Alice hash mismatch")
        assertEquals(66965, stringHash("Bob"), "Bob hash mismatch")
        assertEquals(1891246254, stringHash("Charlie"), "Charlie hash mismatch")
        assertEquals(66024207, stringHash("Diana"), "Diana hash mismatch")
        assertEquals(70068, stringHash("Eve"), "Eve hash mismatch")
        assertEquals(82025894, stringHash("User1"), "User1 hash mismatch")
        assertEquals(82025896, stringHash("User3"), "User3 hash mismatch")
        assertEquals(82025898, stringHash("User5"), "User5 hash mismatch")
        assertEquals(82025899, stringHash("User6"), "User6 hash mismatch")
    }

    @Test
    fun testHashIsPositive() {
        // Hash should always be positive (abs is applied)
        val testStrings = listOf(
            "test",
            "hello world",
            "12345",
            "!@#\$%",
            "café",
            "日本語",
            "🎉"
        )

        testStrings.forEach { str ->
            val hash = stringHash(str)
            assertTrue(hash >= 0, "Hash for '$str' should be positive, got $hash")
        }
    }

    @Test
    fun testUnicodeHandling() {
        // Unicode characters should be handled correctly
        val emojiHash = stringHash("🎉")
        val japaneseHash = stringHash("日本語")
        val accentHash = stringHash("café")

        // Should be deterministic
        assertEquals(emojiHash, stringHash("🎉"))
        assertEquals(japaneseHash, stringHash("日本語"))
        assertEquals(accentHash, stringHash("café"))
    }

    @Test
    fun testLongStrings() {
        // Long strings should still produce valid hashes
        val longString = "a".repeat(10000)
        val hash = stringHash(longString)
        assertTrue(hash >= 0)

        // Should be deterministic
        assertEquals(hash, stringHash(longString))
    }
}
