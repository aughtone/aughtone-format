package io.github.aughtone.viewable.graphics

import io.github.aughtone.viewable.ViewableGraphic
import io.github.aughtone.viewable.ViewablePath

/**
 * A bitmap drawn by the library's own rasteriser: Kotlin/Native on Windows has no drawing API this library reaches, so
 * the pixels are computed in Kotlin. It is [width] by [height] pixels.
 */
actual class ViewableImage internal constructor(internal val raster: RasterImage) {
    /** The width in pixels. */
    val width: Int get() = raster.width

    /** The height in pixels. */
    val height: Int get() = raster.height

    /**
     * A copy of the pixels, row by row from the top, each as `0xAARRGGBB` with the colour not
     * multiplied by its alpha. Use it to hand the bitmap to a native drawing API.
     */
    fun argbPixels(): IntArray = raster.pixels.copyOf()
}

actual val isImageSupported: Boolean = true

actual fun ViewablePath.toImage(
    width: Int,
    height: Int,
    fillColor: Int
): ViewableImage = ViewableImage(rasterize(width, height, fillColor))

actual fun ViewableGraphic.toImage(
    width: Int,
    height: Int
): ViewableImage = ViewableImage(rasterize(width, height))

actual fun ViewableImage.toByteArray(format: ImageFormat): ByteArray = raster.encode(format)
