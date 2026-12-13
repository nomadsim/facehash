package im.nmds.oss.facehash.faces

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** An absolute path command. */
sealed class PathCommand {
    /** Starts a new sub-path at ([x], [y]). */
    data class MoveTo(val x: Float, val y: Float) : PathCommand()

    /** Straight line to ([x], [y]). */
    data class LineTo(val x: Float, val y: Float) : PathCommand()

    /** Cubic Bezier to ([x], [y]) with control points ([x1], [y1]) and ([x2], [y2]). */
    data class CubicTo(
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float,
        val x: Float,
        val y: Float
    ) : PathCommand()

    /** Closes the current sub-path. */
    data object Close : PathCommand()
}

/** Axis-aligned rectangle. */
data class FacehashRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
}

private class Cursor(val d: String) {
    var i = 0

    fun skipSeparators() {
        while (i < d.length && (d[i].isWhitespace() || d[i] == ',')) i++
    }

    fun hasNumber(): Boolean {
        skipSeparators()
        if (i >= d.length) return false
        val c = d[i]
        return c.isDigit() || c == '-' || c == '+' || c == '.'
    }

    fun number(): Float {
        skipSeparators()
        val start = i
        if (i < d.length && (d[i] == '-' || d[i] == '+')) i++
        var seenDot = false
        while (i < d.length && (d[i].isDigit() || (d[i] == '.' && !seenDot))) {
            if (d[i] == '.') seenDot = true
            i++
        }
        if (i < d.length && (d[i] == 'e' || d[i] == 'E')) {
            var j = i + 1
            if (j < d.length && (d[j] == '-' || d[j] == '+')) j++
            if (j < d.length && d[j].isDigit()) {
                while (j < d.length && d[j].isDigit()) j++
                i = j
            }
        }
        return d.substring(start, i).toFloatOrNull()
            ?: throw IllegalArgumentException("Invalid number at index $start in path data")
    }
}

/**
 * Parses SVG path data into absolute commands. Supports M, L, H, V, C, Z and their relative
 * lowercase forms, with implicit repeated coordinates. H and V become [PathCommand.LineTo].
 *
 * @throws IllegalArgumentException on unsupported commands or malformed numbers.
 */
fun parseSvgPath(d: String): List<PathCommand> {
    val out = mutableListOf<PathCommand>()
    val cur = Cursor(d)
    var x = 0f
    var y = 0f
    var startX = 0f
    var startY = 0f
    var cmd = ' '
    while (true) {
        cur.skipSeparators()
        if (cur.i >= d.length) break
        val ch = d[cur.i]
        if (ch.isLetter()) {
            cmd = ch
            cur.i++
            if (cmd == 'Z' || cmd == 'z') {
                out += PathCommand.Close
                x = startX
                y = startY
                continue
            }
        } else if (cmd == ' ' || cmd == 'Z' || cmd == 'z' || !cur.hasNumber()) {
            throw IllegalArgumentException("Unexpected '$ch' at index ${cur.i} in path data")
        }
        val rel = cmd.isLowerCase()
        val ox = if (rel) x else 0f
        val oy = if (rel) y else 0f
        when (cmd.uppercaseChar()) {
            'M' -> {
                x = ox + cur.number()
                y = oy + cur.number()
                startX = x
                startY = y
                out += PathCommand.MoveTo(x, y)
                cmd = if (rel) 'l' else 'L'
            }
            'L' -> {
                x = ox + cur.number()
                y = oy + cur.number()
                out += PathCommand.LineTo(x, y)
            }
            'H' -> {
                x = ox + cur.number()
                out += PathCommand.LineTo(x, y)
            }
            'V' -> {
                y = oy + cur.number()
                out += PathCommand.LineTo(x, y)
            }
            'C' -> {
                val x1 = ox + cur.number()
                val y1 = oy + cur.number()
                val x2 = ox + cur.number()
                val y2 = oy + cur.number()
                x = ox + cur.number()
                y = oy + cur.number()
                out += PathCommand.CubicTo(x1, y1, x2, y2, x, y)
            }
            else -> throw IllegalArgumentException("Unsupported path command '$cmd'")
        }
    }
    return out
}

private const val Epsilon = 1e-9
private const val Three = 3.0

/** Roots in (0,1) of the derivative of the 1D cubic with control values p0..p3. */
private fun cubicExtrema(p0: Float, p1: Float, p2: Float, p3: Float): List<Double> {
    // B'(t)/3 = a t^2 + b t + c
    val a = -p0 + Three * p1 - Three * p2 + p3
    val b = 2.0 * (p0 - 2.0 * p1 + p2)
    val c = (p1 - p0).toDouble()
    val roots = mutableListOf<Double>()
    if (kotlin.math.abs(a) < Epsilon) {
        if (kotlin.math.abs(b) > Epsilon) roots += -c / b
    } else {
        val disc = b * b - 4.0 * a * c
        if (disc >= 0.0) {
            val s = sqrt(disc)
            roots += (-b + s) / (2.0 * a)
            roots += (-b - s) / (2.0 * a)
        }
    }
    return roots.filter { it > 0.0 && it < 1.0 }
}

private fun cubicAt(p0: Float, p1: Float, p2: Float, p3: Float, t: Double): Float {
    val u = 1.0 - t
    return (u * u * u * p0 + Three * u * u * t * p1 + Three * u * t * t * p2 + t * t * t * p3).toFloat()
}

/** Tight bounds of [commands], including cubic extrema (not just control points). */
fun pathBounds(commands: List<PathCommand>): FacehashRect {
    var minX = Float.POSITIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    fun add(px: Float, py: Float) {
        minX = min(minX, px)
        maxX = max(maxX, px)
        minY = min(minY, py)
        maxY = max(maxY, py)
    }
    var cx = 0f
    var cy = 0f
    var startX = 0f
    var startY = 0f
    for (c in commands) {
        when (c) {
            is PathCommand.MoveTo -> { cx = c.x; cy = c.y; startX = cx; startY = cy; add(cx, cy) }
            is PathCommand.LineTo -> { cx = c.x; cy = c.y; add(cx, cy) }
            is PathCommand.CubicTo -> {
                add(c.x, c.y)
                for (t in cubicExtrema(cx, c.x1, c.x2, c.x)) add(cubicAt(cx, c.x1, c.x2, c.x, t), cubicAt(cy, c.y1, c.y2, c.y, t))
                for (t in cubicExtrema(cy, c.y1, c.y2, c.y)) add(cubicAt(cx, c.x1, c.x2, c.x, t), cubicAt(cy, c.y1, c.y2, c.y, t))
                cx = c.x
                cy = c.y
            }
            PathCommand.Close -> { cx = startX; cy = startY }
        }
    }
    require(minX <= maxX) { "Path has no points" }
    return FacehashRect(minX, minY, maxX, maxY)
}
