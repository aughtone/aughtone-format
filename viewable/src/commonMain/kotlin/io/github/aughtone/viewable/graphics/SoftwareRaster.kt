package io.github.aughtone.viewable.graphics

import io.github.aughtone.viewable.PathCommand
import io.github.aughtone.viewable.ViewableGraphic
import io.github.aughtone.viewable.ViewableLayer
import io.github.aughtone.viewable.ViewablePath
import io.github.aughtone.viewable.ViewableStyle
import io.github.aughtone.viewable.WindingRule
import io.github.aughtone.viewable.fitInto
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sqrt

/*
 * A rasteriser in plain Kotlin, for the targets with no drawing API this library can reach:
 * Kotlin/Native on Windows, Linux and macOS. The JVM, Android and iOS draw with their platform's
 * own renderer and do not use it.
 *
 * A path here is straight lines only, so drawing is filling polygons. A stroke is drawn as the
 * union of one rectangle for each line and one wedge for each corner. Edges are anti-aliased by
 * the share of each pixel a shape covers: exact along a row, and sampled at SUBSAMPLES heights
 * down it.
 */

/** A bitmap of [width] by [height] pixels, row by row from the top, each `0xAARRGGBB` and not premultiplied. */
internal class RasterImage(val width: Int, val height: Int, val pixels: IntArray)

/** How many heights each pixel row is sampled at. */
private const val SUBSAMPLES = 16

/** Longer than this many stroke widths, a corner's point is cut off flat, as Java2D's default stroke does. */
private const val MITER_LIMIT = 10.0

/**
 * Draws this graphic into a new [width] by [height] bitmap, scaled uniformly to fit and centred,
 * as the other platforms draw it: each layer's fill and then its stroke, in order, over a
 * transparent background.
 */
internal fun ViewableGraphic.rasterize(width: Int, height: Int): RasterImage {
    require(width > 0 && height > 0) { "An image needs a positive size, but was asked for ${width}x$height." }
    val image = RasterImage(width, height, IntArray(width * height))
    val bounds = bounds
    val fit = bounds?.fitInto(width.toDouble(), height.toDouble())
    val scale = fit?.scale ?: 1.0
    val left = bounds?.left ?: 0.0
    val top = bounds?.top ?: 0.0
    val dx = fit?.dx ?: 0.0
    val dy = fit?.dy ?: 0.0
    for (layer in layers) {
        val subpaths = layer.path.subpaths { x, y -> Point((x - left) * scale + dx, (y - top) * scale + dy) }
        val style = layer.style
        if (style.fillColor != 0) {
            image.fill(subpaths.map { it.points }, layer.path.winding, style.fillColor)
        }
        if (style.strokeColor != 0 && style.strokeWidth > 0) {
            image.fill(strokeOutline(subpaths, style.strokeWidth * scale), WindingRule.NonZero, style.strokeColor)
        }
    }
    return image
}

/** This path alone, filled with [fillColor], as [ViewableGraphic.rasterize] draws a graphic. */
internal fun ViewablePath.rasterize(width: Int, height: Int, fillColor: Int): RasterImage =
    ViewableGraphic(listOf(ViewableLayer(this, ViewableStyle(fillColor = fillColor)))).rasterize(width, height)

private class Point(val x: Double, val y: Double)

/** One run of lines: its corners in order, and whether it ends where it began. */
private class Subpath(val points: List<Point>, val closed: Boolean)

/** This path's runs of lines, each point placed by [place]. A run with fewer than two points draws nothing. */
private fun ViewablePath.subpaths(place: (Double, Double) -> Point): List<Subpath> {
    val result = mutableListOf<Subpath>()
    var current = mutableListOf<Point>()
    var start: Point? = null
    fun finish(closed: Boolean) {
        if (current.size >= 2) result += Subpath(current, closed)
        current = mutableListOf()
    }
    for (command in commands) {
        when (command) {
            is PathCommand.MoveTo -> {
                finish(closed = false)
                start = place(command.x, command.y).also { current += it }
            }
            is PathCommand.LineTo -> {
                // A line after a close starts again from where that run began.
                if (current.isEmpty()) start?.let { current += it }
                val point = place(command.x, command.y)
                if (current.isEmpty()) start = point
                current += point
            }
            PathCommand.Close -> finish(closed = true)
        }
    }
    finish(closed = false)
    return result
}

/**
 * The polygons whose union is the stroke of [subpaths] at [width]: a rectangle along each line,
 * with square ends, and at each corner a wedge out to the point where the two outer edges meet,
 * or cut off flat where that point is further than [MITER_LIMIT] allows. Every polygon winds the
 * same way, so filling them together by the non-zero rule gives their union.
 */
private fun strokeOutline(subpaths: List<Subpath>, width: Double): List<List<Point>> {
    val half = width / 2.0
    val polygons = mutableListOf<List<Point>>()
    for (subpath in subpaths) {
        // Corners with the repeats taken out: a line of no length has no direction.
        val corners = mutableListOf<Point>()
        for (point in subpath.points) {
            val last = corners.lastOrNull()
            if (last == null || last.x != point.x || last.y != point.y) corners += point
        }
        if (subpath.closed && corners.size > 1 && corners.first().x == corners.last().x && corners.first().y == corners.last().y) {
            corners.removeAt(corners.lastIndex)
        }
        if (corners.size < 2) continue
        val lineCount = if (subpath.closed) corners.size else corners.size - 1
        // Each line's offset to its left edge, half the width long.
        val normals = List(lineCount) { index ->
            val a = corners[index]
            val b = corners[(index + 1) % corners.size]
            val length = sqrt((b.x - a.x) * (b.x - a.x) + (b.y - a.y) * (b.y - a.y))
            Point(-(b.y - a.y) / length * half, (b.x - a.x) / length * half)
        }
        for (index in 0 until lineCount) {
            val a = corners[index]
            val b = corners[(index + 1) % corners.size]
            val n = normals[index]
            polygons += listOf(Point(a.x + n.x, a.y + n.y), Point(b.x + n.x, b.y + n.y), Point(b.x - n.x, b.y - n.y), Point(a.x - n.x, a.y - n.y))
        }
        val joinCount = if (subpath.closed) lineCount else lineCount - 1
        for (index in 0 until joinCount) {
            val corner = corners[(index + 1) % corners.size]
            val n1 = normals[index]
            val n2 = normals[(index + 1) % lineCount]
            val turn = n1.x * n2.y - n1.y * n2.x
            if (abs(turn) < 1e-12) continue
            // The outside of the corner is the side the path turns away from.
            val side = if (turn > 0) -1.0 else 1.0
            val from = Point(corner.x + side * n1.x, corner.y + side * n1.y)
            val to = Point(corner.x + side * n2.x, corner.y + side * n2.y)
            val facing = half * half + (n1.x * n2.x + n1.y * n2.y)
            val reach = if (facing > 1e-12) half * half / facing else Double.MAX_VALUE
            val tipX = side * (n1.x + n2.x) * reach
            val tipY = side * (n1.y + n2.y) * reach
            val pointed = reach != Double.MAX_VALUE && sqrt(tipX * tipX + tipY * tipY) <= MITER_LIMIT * half
            polygons += if (pointed) listOf(corner, from, Point(corner.x + tipX, corner.y + tipY), to) else listOf(corner, from, to)
        }
    }
    return polygons.map { it.windingForward() }
}

/** These corners in the order that makes the polygon's signed area positive. */
private fun List<Point>.windingForward(): List<Point> {
    var doubled = 0.0
    for (index in indices) {
        val a = this[index]
        val b = this[(index + 1) % size]
        doubled += a.x * b.y - b.x * a.y
    }
    return if (doubled < 0) reversed() else this
}

/**
 * Paints [polygons] in [argb] over what is already here. Each polygon is closed whether or not
 * its path said so, as every renderer fills an open shape. A pixel partly covered takes the
 * colour in proportion.
 */
private fun RasterImage.fill(polygons: List<List<Point>>, winding: WindingRule, argb: Int) {
    // Edges that are not level, as x0, y0, x1, y1 with y0 above y1, and the way each ran.
    val edgeCount = polygons.sumOf { it.size }
    val x0 = DoubleArray(edgeCount)
    val y0 = DoubleArray(edgeCount)
    val x1 = DoubleArray(edgeCount)
    val y1 = DoubleArray(edgeCount)
    val direction = IntArray(edgeCount)
    var edges = 0
    var minY = Double.MAX_VALUE
    var maxY = -Double.MAX_VALUE
    for (polygon in polygons) {
        if (polygon.size < 2) continue
        for (index in polygon.indices) {
            val a = polygon[index]
            val b = polygon[(index + 1) % polygon.size]
            if (a.y == b.y) continue
            val down = a.y < b.y
            x0[edges] = if (down) a.x else b.x
            y0[edges] = if (down) a.y else b.y
            x1[edges] = if (down) b.x else a.x
            y1[edges] = if (down) b.y else a.y
            direction[edges] = if (down) 1 else -1
            if (y0[edges] < minY) minY = y0[edges]
            if (y1[edges] > maxY) maxY = y1[edges]
            edges++
        }
    }
    if (edges == 0) return
    val firstRow = floor(minY).toInt().coerceAtLeast(0)
    val lastRow = floor(maxY).toInt().coerceAtMost(height - 1)
    val covered = FloatArray(width)
    val crossingX = DoubleArray(edges)
    val crossingDirection = IntArray(edges)

    fun cover(from: Double, to: Double) {
        val a = from.coerceIn(0.0, width.toDouble())
        val b = to.coerceIn(0.0, width.toDouble())
        if (b <= a) return
        val first = floor(a).toInt()
        val last = floor(b).toInt()
        if (first == last) {
            covered[first] += (b - a).toFloat()
            return
        }
        covered[first] += (first + 1 - a).toFloat()
        for (pixel in first + 1 until last) covered[pixel] += 1f
        if (last < width) covered[last] += (b - last).toFloat()
    }

    for (row in firstRow..lastRow) {
        covered.fill(0f)
        for (sample in 0 until SUBSAMPLES) {
            val y = row + (sample + 0.5) / SUBSAMPLES
            var count = 0
            for (edge in 0 until edges) {
                if (y < y0[edge] || y >= y1[edge]) continue
                val x = x0[edge] + (y - y0[edge]) * (x1[edge] - x0[edge]) / (y1[edge] - y0[edge])
                // Kept in order of x as they are found; there are few on any one line.
                var slot = count
                while (slot > 0 && crossingX[slot - 1] > x) {
                    crossingX[slot] = crossingX[slot - 1]
                    crossingDirection[slot] = crossingDirection[slot - 1]
                    slot--
                }
                crossingX[slot] = x
                crossingDirection[slot] = direction[edge]
                count++
            }
            when (winding) {
                WindingRule.EvenOdd -> {
                    var index = 0
                    while (index + 1 < count) {
                        cover(crossingX[index], crossingX[index + 1])
                        index += 2
                    }
                }
                WindingRule.NonZero -> {
                    var turns = 0
                    for (index in 0 until count - 1) {
                        turns += crossingDirection[index]
                        if (turns != 0) cover(crossingX[index], crossingX[index + 1])
                    }
                }
            }
        }
        val offset = row * width
        for (pixel in 0 until width) {
            val share = covered[pixel] / SUBSAMPLES
            if (share > 0f) pixels[offset + pixel] = blend(pixels[offset + pixel], argb, share.coerceAtMost(1f))
        }
    }
}

/** [source] laid over [destination] at [share] of its own opacity; neither is premultiplied. */
private fun blend(destination: Int, source: Int, share: Float): Int {
    val sourceAlpha = (source ushr 24) / 255.0 * share
    if (sourceAlpha <= 0.0) return destination
    val destinationAlpha = (destination ushr 24) / 255.0
    val kept = destinationAlpha * (1.0 - sourceAlpha)
    val alpha = sourceAlpha + kept
    fun channel(shift: Int): Int {
        val over = (source ushr shift and 0xFF) * sourceAlpha
        val under = (destination ushr shift and 0xFF) * kept
        return ((over + under) / alpha).roundToInt().coerceIn(0, 255)
    }
    return ((alpha * 255.0).roundToInt().coerceIn(0, 255) shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
}
