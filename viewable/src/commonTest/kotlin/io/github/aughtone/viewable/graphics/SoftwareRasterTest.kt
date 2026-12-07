package io.github.aughtone.viewable.graphics

import io.github.aughtone.viewable.PathCommand
import io.github.aughtone.viewable.ViewableGraphic
import io.github.aughtone.viewable.ViewableLayer
import io.github.aughtone.viewable.ViewablePath
import io.github.aughtone.viewable.ViewableRect
import io.github.aughtone.viewable.ViewableStyle
import io.github.aughtone.viewable.WindingRule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The rasteriser and encoders the native desktop targets draw with, which are plain Kotlin and so run everywhere. */
class SoftwareRasterTest {

    private val red = 0xFFFF0000.toInt()
    private val blue = 0xFF0000FF.toInt()
    private val clear = 0

    private fun polygon(vararg points: Pair<Double, Double>, winding: WindingRule = WindingRule.EvenOdd) = ViewablePath(
        commands = points.mapIndexed { index, (x, y) -> if (index == 0) PathCommand.MoveTo(x, y) else PathCommand.LineTo(x, y) } + PathCommand.Close,
        winding = winding,
    )

    private fun square(left: Double, top: Double, side: Double) =
        polygon(left to top, left + side to top, left + side to top + side, left to top + side)

    private fun RasterImage.at(x: Int, y: Int): Int = pixels[y * width + x]
    private fun alpha(argb: Int): Int = argb ushr 24

    @Test
    fun aPathIsScaledToFillTheImage() {
        val image = square(0.0, 0.0, 100.0).rasterize(200, 200, red)
        for ((x, y) in listOf(0 to 0, 199 to 0, 0 to 199, 199 to 199, 100 to 100)) assertEquals(red, image.at(x, y), "pixel at $x,$y")
    }

    @Test
    fun aSmallPathFarFromTheOriginStillFillsTheImage() {
        val image = square(5000.0, -300.0, 2.0).rasterize(64, 64, red)
        assertEquals(red, image.at(1, 1))
        assertEquals(red, image.at(62, 62))
    }

    @Test
    fun aPathThatIsNotSquareIsCentredWithItsShapeKept() {
        // Twice as wide as tall: it fills the width, and sits in the middle half of the height.
        val wide = polygon(0.0 to 0.0, 20.0 to 0.0, 20.0 to 10.0, 0.0 to 10.0).rasterize(100, 100, red)
        assertEquals(clear, wide.at(50, 10))
        assertEquals(red, wide.at(50, 50))
        assertEquals(red, wide.at(2, 30))
        assertEquals(red, wide.at(97, 70))
        assertEquals(clear, wide.at(50, 90))
    }

    @Test
    fun whatLiesOutsideTheShapeStaysTransparent() {
        val triangle = polygon(0.0 to 0.0, 10.0 to 0.0, 0.0 to 10.0).rasterize(100, 100, red)
        assertEquals(red, triangle.at(10, 10))
        assertEquals(clear, triangle.at(90, 90))
    }

    @Test
    fun aSlantedEdgeIsSmoothed() {
        val triangle = polygon(0.0 to 0.0, 10.0 to 0.0, 0.0 to 10.0).rasterize(100, 100, red)
        // The pixels the diagonal passes through are half covered.
        val onTheEdge = (0 until 100).map { alpha(triangle.at(it, 99 - it)) }
        assertTrue(onTheEdge.all { it in 100..155 }, "alpha along the diagonal: $onTheEdge")
        assertEquals(0xFF0000, triangle.at(50, 49) and 0xFFFFFF, "a half-covered pixel keeps the colour")
    }

    @Test
    fun theWindingRuleDecidesWhetherAnInnerShapeIsAHole() {
        fun rings(winding: WindingRule) = ViewablePath(
            commands = listOf(
                PathCommand.MoveTo(0.0, 0.0), PathCommand.LineTo(30.0, 0.0), PathCommand.LineTo(30.0, 30.0), PathCommand.LineTo(0.0, 30.0), PathCommand.Close,
                // The inner square runs the same way round as the outer one.
                PathCommand.MoveTo(10.0, 10.0), PathCommand.LineTo(20.0, 10.0), PathCommand.LineTo(20.0, 20.0), PathCommand.LineTo(10.0, 20.0), PathCommand.Close,
            ),
            winding = winding,
        )
        val evenOdd = rings(WindingRule.EvenOdd).rasterize(30, 30, red)
        val nonZero = rings(WindingRule.NonZero).rasterize(30, 30, red)
        assertEquals(clear, evenOdd.at(15, 15))
        assertEquals(red, evenOdd.at(5, 5))
        assertEquals(red, nonZero.at(15, 15))
    }

    @Test
    fun aHoleThatRunsTheOtherWayIsAHoleUnderBothRules() {
        val path = ViewablePath(
            commands = listOf(
                PathCommand.MoveTo(0.0, 0.0), PathCommand.LineTo(30.0, 0.0), PathCommand.LineTo(30.0, 30.0), PathCommand.LineTo(0.0, 30.0), PathCommand.Close,
                PathCommand.MoveTo(10.0, 10.0), PathCommand.LineTo(10.0, 20.0), PathCommand.LineTo(20.0, 20.0), PathCommand.LineTo(20.0, 10.0), PathCommand.Close,
            ),
            winding = WindingRule.NonZero,
        )
        assertEquals(clear, path.rasterize(30, 30, red).at(15, 15))
    }

    @Test
    fun anOpenShapeIsFilledAsIfItWereClosed() {
        val open = ViewablePath(listOf(PathCommand.MoveTo(0.0, 0.0), PathCommand.LineTo(10.0, 0.0), PathCommand.LineTo(10.0, 10.0), PathCommand.LineTo(0.0, 10.0)))
        assertEquals(red, open.rasterize(50, 50, red).at(25, 25))
    }

    @Test
    fun aFlatLineIsDrawnAcrossTheImageInsteadOfVanishing() {
        val line = ViewablePath(listOf(PathCommand.MoveTo(0.0, 5.0), PathCommand.LineTo(10.0, 5.0)))
        val image = ViewableGraphic(listOf(ViewableLayer(line, ViewableStyle(strokeColor = blue, strokeWidth = 1.0)))).rasterize(100, 100)
        // The line is ten units long, so a width of one is ten pixels: five each side of the middle.
        assertEquals(blue, image.at(50, 50))
        assertEquals(blue, image.at(50, 46))
        assertEquals(blue, image.at(50, 54))
        assertEquals(clear, image.at(50, 40))
        assertEquals(clear, image.at(50, 60))
        // Square ends: the stroke stops where the line does.
        assertEquals(blue, image.at(0, 50))
        assertEquals(blue, image.at(99, 50))
    }

    @Test
    fun aStrokeIsDrawnOverItsFillAndHalfOutsideTheShape() {
        val path = ViewablePath(
            commands = listOf(PathCommand.MoveTo(20.0, 20.0), PathCommand.LineTo(80.0, 20.0), PathCommand.LineTo(80.0, 80.0), PathCommand.LineTo(20.0, 80.0), PathCommand.Close),
            bounds = ViewableRect(0.0, 0.0, 100.0, 100.0),
        )
        val image = ViewableGraphic(listOf(ViewableLayer(path, ViewableStyle(fillColor = red, strokeColor = blue, strokeWidth = 10.0)))).rasterize(100, 100)
        assertEquals(red, image.at(50, 50))
        assertEquals(blue, image.at(50, 17))
        assertEquals(blue, image.at(50, 23))
        assertEquals(clear, image.at(50, 10))
        // A corner comes to a point: the stroke fills the square outside it.
        assertEquals(blue, image.at(16, 16))
        assertEquals(blue, image.at(83, 83))
        assertEquals(clear, image.at(12, 12))
    }

    @Test
    fun aSharpCornerIsCutOffRatherThanDrawnToAFarPoint() {
        // A very thin wedge: its point would reach far beyond the corner.
        val wedge = ViewablePath(
            commands = listOf(PathCommand.MoveTo(10.0, 50.0), PathCommand.LineTo(90.0, 49.0), PathCommand.LineTo(10.0, 48.0)),
            bounds = ViewableRect(0.0, 0.0, 200.0, 100.0),
        )
        val image = ViewableGraphic(listOf(ViewableLayer(wedge, ViewableStyle(strokeColor = blue, strokeWidth = 2.0)))).rasterize(200, 100)
        assertEquals(blue, image.at(88, 49))
        assertEquals(clear, image.at(110, 49))
    }

    @Test
    fun aTranslucentColourIsLaidOverWhatIsBeneath() {
        val base = square(0.0, 0.0, 10.0)
        val image = ViewableGraphic(
            listOf(
                ViewableLayer(base, ViewableStyle(fillColor = red)),
                ViewableLayer(base, ViewableStyle(fillColor = 0x800000FF.toInt())),
            ),
        ).rasterize(10, 10)
        val pixel = image.at(5, 5)
        assertEquals(255, alpha(pixel))
        assertTrue((pixel ushr 16 and 0xFF) in 125..129, "red left showing: ${pixel ushr 16 and 0xFF}")
        assertTrue((pixel and 0xFF) in 126..130, "blue laid over: ${pixel and 0xFF}")
        // Over nothing, it keeps its own colour and opacity.
        val alone = ViewableGraphic(listOf(ViewableLayer(base, ViewableStyle(fillColor = 0x800000FF.toInt())))).rasterize(10, 10)
        assertEquals(0x800000FF.toInt(), alone.at(5, 5))
    }

    @Test
    fun aGraphicWithNothingToDrawIsATransparentImage() {
        val image = ViewableGraphic(emptyList()).rasterize(4, 4)
        assertTrue(image.pixels.all { it == clear })
        val noColour = ViewableGraphic(listOf(ViewableLayer(square(0.0, 0.0, 10.0), ViewableStyle()))).rasterize(4, 4)
        assertTrue(noColour.pixels.all { it == clear })
    }

    @Test
    fun anImageNeedsAPositiveSize() {
        assertFailsWith<IllegalArgumentException> { square(0.0, 0.0, 10.0).rasterize(0, 10, red) }
        assertFailsWith<IllegalArgumentException> { square(0.0, 0.0, 10.0).rasterize(10, -1, red) }
    }

    @Test
    fun thePngHasItsSignatureSizeAndEnd() {
        val png = square(0.0, 0.0, 10.0).rasterize(300, 200, red).encode(ImageFormat.PNG)
        val signature = listOf(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        assertEquals(signature, png.take(8).map { it.toInt() and 0xFF })
        assertEquals("IHDR", png.decodeToString(12, 16))
        fun int(at: Int) = (0..3).fold(0) { value, offset -> (value shl 8) or (png[at + offset].toInt() and 0xFF) }
        assertEquals(300, int(16))
        assertEquals(200, int(20))
        assertEquals("IEND", png.decodeToString(png.size - 8, png.size - 4))
    }

    @Test
    fun theJpegStartsAndEndsWithItsMarkers() {
        val jpeg = square(0.0, 0.0, 10.0).rasterize(33, 17, red).encode(ImageFormat.JPEG)
        assertEquals(listOf(0xFF, 0xD8), jpeg.take(2).map { it.toInt() and 0xFF })
        assertEquals(listOf(0xFF, 0xD9), jpeg.takeLast(2).map { it.toInt() and 0xFF })
    }

    @Test
    fun wherePlatformImagesAreSupportedBothFormatsEncode() {
        if (!isImageSupported) return
        val image = square(0.0, 0.0, 10.0).toImage(40, 40)
        for (format in ImageFormat.entries) assertTrue(image.toByteArray(format).isNotEmpty(), "$format")
        assertTrue(image.toDataUri().startsWith("data:image/png;base64,"))
    }
}
