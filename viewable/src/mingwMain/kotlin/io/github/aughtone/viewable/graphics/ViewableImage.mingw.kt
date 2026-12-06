package io.github.aughtone.viewable.graphics

import io.github.aughtone.viewable.ViewableGraphic
import io.github.aughtone.viewable.ViewablePath

actual class ViewableImage

actual val isImageSupported: Boolean = false

actual fun ViewablePath.toImage(
    width: Int,
    height: Int,
    fillColor: Int
): ViewableImage = imageUnsupported("Windows")

actual fun ViewableGraphic.toImage(
    width: Int,
    height: Int
): ViewableImage = imageUnsupported("Windows")

actual fun ViewableImage.toByteArray(format: ImageFormat): ByteArray = imageUnsupported("Windows")
