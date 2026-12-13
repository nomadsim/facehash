package im.nmds.oss.facehash.core

/** Default palette values shared by every renderer. Colours are 0xAARRGGBB. */
object FacehashPalette {
    /** Default background colours (Tailwind pink, amber, blue, orange, emerald 500). */
    val DEFAULT_COLORS_ARGB: List<Long> = listOf(
        0xFFec4899,
        0xFFf59e0b,
        0xFF3b82f6,
        0xFFf97316,
        0xFF10b981
    )

    /** Colour used when a palette is empty (pink-500). */
    const val FALLBACK_COLOR_ARGB: Long = 0xFFec4899
}
