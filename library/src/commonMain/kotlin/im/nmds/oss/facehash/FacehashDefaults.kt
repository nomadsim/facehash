package im.nmds.oss.facehash

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import im.nmds.oss.facehash.core.FacehashPalette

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
 * What a pointer does to an interactive [Facehash].
 */
enum class FacehashInteraction {
    /** The face looks straight ahead while a pointer hovers over it (desktop and web). */
    HOVER,

    /**
     * The face looks toward a pointer pressed on it, follows it while it moves, and springs back to
     * rest on release. Pointer events are only observed, never consumed.
     */
    LOOK_AT_TOUCH
}

/**
 * Default values and constants for Facehash component.
 */
object FacehashDefaults {
    /**
     * Default color palette using Tailwind CSS color values.
     */
    val DEFAULT_COLORS: List<Color> = FacehashPalette.DEFAULT_COLORS_ARGB.map { Color(it) }

    /** Default avatar size */
    val DEFAULT_SIZE: Dp = 40.dp

    /** Default 3D intensity */
    val DEFAULT_INTENSITY: Intensity3D = Intensity3D.DRAMATIC

    /** Default variant */
    val DEFAULT_VARIANT: Variant = Variant.GRADIENT

    /** Fallback color if palette is empty */
    val FALLBACK_COLOR: Color = Color(FacehashPalette.FALLBACK_COLOR_ARGB)
}

/**
 * Gets a color from a list by index, with fallback to default colors.
 */
fun getColor(colors: List<Color>?, index: Int): Color {
    val palette = if (colors.isNullOrEmpty()) FacehashDefaults.DEFAULT_COLORS else colors
    return palette[index % palette.size]
}
