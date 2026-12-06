package io.github.aughtone.datetime.format.resources

// Windows keeps its 12 or 24 hour choice in the user's regional format, which is read through the
// Win32 locale API. It is not read here, so there is no platform answer and the locale's own
// convention is used, as on Linux.
internal actual fun isPlatform24HourSettingEnabled(): Boolean? = null
