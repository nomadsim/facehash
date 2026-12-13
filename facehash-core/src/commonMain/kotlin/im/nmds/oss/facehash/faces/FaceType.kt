package im.nmds.oss.facehash.faces

/**
 * Available face types for the avatar.
 * Order must match the TypeScript FACES array for hash parity.
 */
enum class FaceType {
    ROUND,   // Simple circular eyes
    CROSS,   // X-shaped eyes
    LINE,    // Horizontal line eyes
    CURVED   // Sleepy/happy curved eyes
}
