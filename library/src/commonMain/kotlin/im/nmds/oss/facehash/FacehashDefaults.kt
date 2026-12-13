package im.nmds.oss.facehash

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Intensity levels for the projected 3D effect.
 */
typealias Intensity3D = im.nmds.oss.facehash.core.Intensity3D

/**
 * Variant styles for the avatar background.
 */
enum class Variant {
    GRADIENT,  // Adds gradient overlay
    SOLID      // Plain background color
}

/**
 * Default values and constants for Facehash component.
 */
object FacehashDefaults {
    /**
     * Default color palette using Tailwind CSS color values.
     */
    val DEFAULT_COLORS: List<Color> = listOf(
        Color(0xFFec4899), // pink-500
        Color(0xFFf59e0b), // amber-500
        Color(0xFF3b82f6), // blue-500
        Color(0xFFf97316), // orange-500
        Color(0xFF10b981)  // emerald-500
    )

    /** Default avatar size */
    val DEFAULT_SIZE: Dp = 40.dp

    /** Default 3D intensity */
    val DEFAULT_INTENSITY: Intensity3D = Intensity3D.DRAMATIC

    /** Default variant */
    val DEFAULT_VARIANT: Variant = Variant.GRADIENT

    /** Fallback color if palette is empty */
    val FALLBACK_COLOR: Color = Color(0xFFec4899) // pink-500
}

/**
 * Gets a color from a list by index, with fallback to default colors.
 */
fun getColor(colors: List<Color>?, index: Int): Color {
    val palette = if (colors.isNullOrEmpty()) FacehashDefaults.DEFAULT_COLORS else colors
    return palette[index % palette.size]
}
