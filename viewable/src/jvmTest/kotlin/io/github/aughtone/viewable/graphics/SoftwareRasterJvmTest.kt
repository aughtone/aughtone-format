package io.github.aughtone.viewable.graphics

import io.github.aughtone.viewable.PathCommand
import io.github.aughtone.viewable.ViewableGraphic
import io.github.aughtone.viewable.ViewableLayer
import io.github.aughtone.viewable.ViewablePath
import io.github.aughtone.viewable.ViewableRect
import io.github.aughtone.viewable.ViewableStyle
import io.github.aughtone.viewable.WindingRule
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The plain-Kotlin rasteriser and encoders, which the native desktop targets draw with, checked
 * against the JVM: its drawing against Java2D's, and its files by reading them back with ImageIO.
 */
class SoftwareRasterJvmTest {

    private fun path(vararg points: Pair<Double, Double>, closed: Boolean = true, winding: WindingRule = WindingRule.EvenOdd, bounds: ViewableRect? = null): ViewablePath {
        val commands = points.mapIndexed { index, (x, y) -> if (index == 0) PathCommand.MoveTo(x, y) else PathCommand.LineTo(x, y) } +
            (if (closed) listOf(PathCommand.Close) else emptyList())
        return if (bounds == null) ViewablePath(commands, winding) else ViewablePath(commands, winding, bounds)
    }

    private val star = path(50.0 to 5.0, 61.0 to 38.0, 96.0 to 38.0, 68.0 to 59.0, 79.0 to 92.0, 50.0 to 72.0, 21.0 to 92.0, 32.0 to 59.0, 4.0 to 38.0, 39.0 to 38.0, winding = WindingRule.NonZero)
    private val pentagram = path(50.0 to 5.0, 79.0 to 92.0, 4.0 to 38.0, 96.0 to 38.0, 21.0 to 92.0)
    private val frame = ViewableRect(0.0, 0.0, 100.0, 100.0)

    private val graphics: Map<String, ViewableGraphic> = mapOf(
        "a filled star" to ViewableGraphic(listOf(ViewableLayer(star, ViewableStyle(fillColor = 0xFFCC3300.toInt())))),
        "a pentagram by the even-odd rule" to ViewableGraphic(listOf(ViewableLayer(pentagram, ViewableStyle(fillColor = 0xFF0055AA.toInt())))),
        "a pentagram by the non-zero rule" to ViewableGraphic(listOf(ViewableLayer(pentagram.copy(winding = WindingRule.NonZero), ViewableStyle(fillColor = 0xFF0055AA.toInt())))),
        "a filled and stroked star" to ViewableGraphic(
            listOf(ViewableLayer(path(50.0 to 15.0, 59.0 to 40.0, 85.0 to 40.0, 64.0 to 56.0, 72.0 to 82.0, 50.0 to 66.0, 28.0 to 82.0, 36.0 to 56.0, 15.0 to 40.0, 41.0 to 40.0, bounds = frame),
                ViewableStyle(fillColor = 0xFFFFCC00.toInt(), strokeColor = 0xFF222222.toInt(), strokeWidth = 3.0))),
        ),
        "an open stroked line with corners" to ViewableGraphic(
            listOf(ViewableLayer(path(10.0 to 80.0, 30.0 to 20.0, 50.0 to 70.0, 70.0 to 25.0, 90.0 to 60.0, closed = false, bounds = frame), ViewableStyle(strokeColor = 0xFF006633.toInt(), strokeWidth = 6.0))),
        ),
        "translucent layers" to ViewableGraphic(
            listOf(
                ViewableLayer(path(10.0 to 10.0, 70.0 to 10.0, 70.0 to 70.0, 10.0 to 70.0, bounds = frame), ViewableStyle(fillColor = 0xFFFF0000.toInt())),
                ViewableLayer(path(40.0 to 40.0, 95.0 to 45.0, 60.0 to 95.0, bounds = frame), ViewableStyle(fillColor = 0x800000FF.toInt(), strokeColor = 0xC000AA00.toInt(), strokeWidth = 4.0)),
            ),
        ),
    )

    private fun channels(argb: Int) = intArrayOf(argb ushr 24, argb ushr 16 and 0xFF, argb ushr 8 and 0xFF, argb and 0xFF)

    /** A pixel as it looks: its colour weighted by its opacity, so a transparent pixel of any colour is nothing. */
    private fun seen(argb: Int) = channels(argb).let { (a, r, g, b) -> intArrayOf(a, r * a / 255, g * a / 255, b * a / 255) }

    @Test
    fun itDrawsWhatJava2DDraws() {
        for ((name, graphic) in graphics) {
            for ((width, height) in listOf(64 to 64, 200 to 120, 37 to 90)) {
                val ours = graphic.rasterize(width, height)
                // Java2D by default moves a stroke's corners to the nearest quarter pixel, to make
                // thin lines crisp. That is its own choice and not part of the shape, so it is
                // turned off for the comparison.
                val java = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
                java.createGraphics().apply {
                    setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)
                    graphic.drawTo(this, width, height)
                    dispose()
                }
                var total = 0L
                var far = 0
                for (y in 0 until height) for (x in 0 until width) {
                    val a = seen(ours.pixels[y * width + x])
                    val b = seen(java.getRGB(x, y))
                    val worst = (0..3).maxOf { abs(a[it] - b[it]) }
                    total += worst
                    if (worst > 96) far++
                }
                val mean = total.toDouble() / (width * height)
                // The two smooth an edge a little differently; away from edges they must agree.
                assertTrue(mean < 1.5, "$name at ${width}x$height: mean difference $mean")
                assertTrue(far <= width * height / 500, "$name at ${width}x$height: $far pixels differ by more than 96")
            }
        }
    }

    @Test
    fun itsPngReadsBackAsTheSamePixels() {
        for ((name, graphic) in graphics) {
            val ours = graphic.rasterize(120, 75)
            val read = ImageIO.read(ByteArrayInputStream(ours.encode(ImageFormat.PNG)))
            assertEquals(120, read.width, name)
            assertEquals(75, read.height, name)
            for (y in 0 until 75) for (x in 0 until 120) {
                val expected = ours.pixels[y * 120 + x]
                val actual = read.getRGB(x, y)
                // A pixel with no opacity has no colour to compare.
                if (expected ushr 24 == 0) assertEquals(0, actual ushr 24, "$name at $x,$y") else assertEquals(expected, actual, "$name at $x,$y")
            }
        }
    }

    @Test
    fun aLargeFlatDrawingMakesASmallPngThatReadsBack() {
        val ours = graphics.getValue("a filled star").rasterize(800, 600)
        val png = ours.encode(ImageFormat.PNG)
        // Four bytes a pixel would be 1.9 million; a flat star is mostly runs.
        assertTrue(png.size < 60_000, "the PNG is ${png.size} bytes")
        val read = ImageIO.read(ByteArrayInputStream(png))
        for (y in 0 until 600 step 7) for (x in 0 until 800 step 5) {
            val expected = ours.pixels[y * 800 + x]
            if (expected ushr 24 == 0) assertEquals(0, read.getRGB(x, y) ushr 24, "at $x,$y") else assertEquals(expected, read.getRGB(x, y), "at $x,$y")
        }
    }

    @Test
    fun pngsOfEverySmallSizeReadBack() {
        // Sizes whose rows end mid-run, and a single pixel.
        for ((width, height) in listOf(1 to 1, 1 to 7, 7 to 1, 3 to 3, 86 to 2, 259 to 3)) {
            val ours = graphics.getValue("translucent layers").rasterize(width, height)
            val read = ImageIO.read(ByteArrayInputStream(ours.encode(ImageFormat.PNG)))
            for (y in 0 until height) for (x in 0 until width) {
                val expected = ours.pixels[y * width + x]
                if (expected ushr 24 == 0) assertEquals(0, read.getRGB(x, y) ushr 24, "${width}x$height at $x,$y") else assertEquals(expected, read.getRGB(x, y), "${width}x$height at $x,$y")
            }
        }
    }

    @Test
    fun itsJpegReadsBackCloseToThePixelsOverWhite() {
        for ((name, graphic) in graphics) {
            for ((width, height) in listOf(120 to 75, 64 to 64, 33 to 17)) {
                val ours = graphic.rasterize(width, height)
                val read = ImageIO.read(ByteArrayInputStream(ours.encode(ImageFormat.JPEG)))
                assertEquals(width, read.width, name)
                assertEquals(height, read.height, name)
                var total = 0L
                for (y in 0 until height) for (x in 0 until width) {
                    val (a, r, g, b) = channels(ours.pixels[y * width + x])
                    val expected = intArrayOf(r, g, b).map { (it * a + 255 * (255 - a)) / 255 }
                    val actual = channels(read.getRGB(x, y)).drop(1)
                    total += (0..2).sumOf { abs(expected[it] - actual[it]) }
                }
                val mean = total.toDouble() / (width * height * 3)
                assertTrue(mean < 6.0, "$name at ${width}x$height: mean difference $mean")
            }
        }
    }
}
