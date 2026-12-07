package io.github.aughtone.readable.metrics

import io.github.aughtone.readable.number.numberFormatterFor
import io.github.aughtone.readable.number.prefixRungFor
import io.github.aughtone.types.locale.Locale
import io.github.aughtone.types.units.MetricPrefix
import io.github.aughtone.types.units.UnitOfMeasure
import kotlin.math.pow

/**
 * Which steps a data size is scaled in.
 *
 * @see formatReadableDataSize
 */
enum class DataSizeScale {
    /**
     * Steps of 1,024 with the IEC binary prefixes: `KiB`, `MiB`, `GiB`. How memory and many
     * operating systems count. The default.
     *
     * `1,536` bytes is `"1.5 KiB"`
     */
    Binary,

    /**
     * Steps of 1,000 with the SI prefixes: `kB`, `MB`, `GB`, kilo written with a lower-case `k`.
     * How disks, downloads, network transfer and most published limits ("a 20 MB upload limit")
     * are counted.
     *
     * `1,500,000` bytes is `"1.5 MB"`
     */
    Decimal,
}

/**
 * Formats this [Double] value into a localized human-readable data size string, scaled in binary
 * (IEC) steps of 1,024 or decimal (SI) steps of 1,000.
 *
 * For example, in binary: 1024 -> "1 KiB", 1048576 -> "1 MiB", 1536 -> "1.5 KiB"; in decimal:
 * 1000 -> "1 kB", 1500000 -> "1.5 MB". Trailing zeros are trimmed, so a whole number of units
 * never shows a decimal point. A value that rounds up to a whole step of one unit moves to the
 * next, so 1,048,575 bytes is "1 MiB" rather than "1,024 KiB", and 999,960 bytes in decimal is
 * "1 MB" rather than "1,000 kB".
 *
 * The number is written the way [locale] writes numbers ("1,5 MB" in French). The unit symbol is
 * the IEC or SI one in every language.
 *
 * Examples:
 * ```kotlin
 * 1024.0.formatReadableDataSize() // "1 KiB"
 * 1048576.0.formatReadableDataSize(UnitOfMeasure.Byte) // "1 MiB"
 * 1500000.0.formatReadableDataSize(scale = DataSizeScale.Decimal) // "1.5 MB"
 * ```
 *
 * @param unit The unit of measure (defaults to [UnitOfMeasure.Byte]).
 * @param locale The locale for numeric formatting (defaults to [Locale.current]).
 * @param precision The number of decimal places to include (default is 1).
 * @param scale The steps to scale in: [DataSizeScale.Binary] (the default) or
 *   [DataSizeScale.Decimal].
 * @return A localized human-readable data size string.
 */
fun Double.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
    scale: DataSizeScale = DataSizeScale.Binary,
): String {
    val formatter = numberFormatterFor(locale, precision)
    val ladder = when (scale) {
        DataSizeScale.Binary -> binaryLadder
        DataSizeScale.Decimal -> decimalLadder
    }
    val (symbol, divisor) = prefixRungFor(this, precision, ladder)
        ?: return "${formatter(this)} ${unit.symbol}"
    return "${formatter(this / divisor)} $symbol${unit.symbol}"
}

@Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
fun Double.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
): String = formatReadableDataSize(unit, locale, precision, DataSizeScale.Binary)

/** The prefixes a data size is scaled through, kilo to quetta, smallest first. */
private val dataSizePrefixes = listOf(
    MetricPrefix.Kilo, MetricPrefix.Mega, MetricPrefix.Giga, MetricPrefix.Tera, MetricPrefix.Peta,
    MetricPrefix.Exa, MetricPrefix.Zetta, MetricPrefix.Yotta, MetricPrefix.Ronna, MetricPrefix.Quetta,
)

/** No prefix, then the IEC binary prefixes in steps of 1024 (Ki, Mi, Gi, … Qi), smallest first. */
private val binaryLadder: List<Pair<String, Double>> =
    listOf("" to 1.0) + dataSizePrefixes.mapIndexed { index, prefix ->
        // IEC writes kibi with a capital K, unlike the SI kilo.
        val symbol = if (prefix == MetricPrefix.Kilo) "Ki" else "${prefix.symbol}i"
        symbol to 1024.0.pow(index + 1)
    }

/** No prefix, then the SI prefixes in steps of 1000 (k, M, G, … Q), smallest first. */
private val decimalLadder: List<Pair<String, Double>> =
    listOf("" to 1.0) + dataSizePrefixes.mapIndexed { index, prefix -> prefix.symbol to 1000.0.pow(index + 1) }

@Deprecated(
    message = "Use formatReadableDataSize instead",
    replaceWith = ReplaceWith("formatReadableDataSize(unit, locale, precision)")
)
fun Double.toReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1
): String = formatReadableDataSize(unit, locale, precision)

/**
 * Formats this [Float] value into a human-readable data size string, in binary steps of 1,024
 * or decimal steps of 1,000 (e.g., 1024.0f -> "1 KiB").
 *
 * @param unit The unit of measure (defaults to [UnitOfMeasure.Byte]).
 * @param locale The locale for numeric formatting (defaults to [Locale.current]).
 * @param precision The number of decimal places to include (default is 1).
 * @param scale The steps to scale in: [DataSizeScale.Binary] (the default) or
 *   [DataSizeScale.Decimal].
 */
fun Float.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
    scale: DataSizeScale = DataSizeScale.Binary,
): String = toDouble().formatReadableDataSize(unit, locale, precision, scale)

@Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
fun Float.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
): String = formatReadableDataSize(unit, locale, precision, DataSizeScale.Binary)

@Deprecated(
    message = "Use formatReadableDataSize instead",
    replaceWith = ReplaceWith("formatReadableDataSize(unit, locale, precision)")
)
fun Float.toReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1
): String = formatReadableDataSize(unit, locale, precision)

/**
 * Formats this [Long] value into a human-readable data size string, in binary steps of 1,024
 * or decimal steps of 1,000 (e.g., 1048576L -> "1 MiB").
 *
 * @param unit The unit of measure (defaults to [UnitOfMeasure.Byte]).
 * @param locale The locale for numeric formatting (defaults to [Locale.current]).
 * @param precision The number of decimal places to include (default is 1).
 * @param scale The steps to scale in: [DataSizeScale.Binary] (the default) or
 *   [DataSizeScale.Decimal].
 */
fun Long.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
    scale: DataSizeScale = DataSizeScale.Binary,
): String = toDouble().formatReadableDataSize(unit, locale, precision, scale)

@Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
fun Long.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
): String = formatReadableDataSize(unit, locale, precision, DataSizeScale.Binary)

@Deprecated(
    message = "Use formatReadableDataSize instead",
    replaceWith = ReplaceWith("formatReadableDataSize(unit, locale, precision)")
)
fun Long.toReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1
): String = formatReadableDataSize(unit, locale, precision)

/**
 * Formats this [Int] value into a human-readable data size string, in binary steps of 1,024
 * or decimal steps of 1,000.
 *
 * @param unit The unit of measure (defaults to [UnitOfMeasure.Byte]).
 * @param locale The locale for numeric formatting (defaults to [Locale.current]).
 * @param precision The number of decimal places to include (default is 1).
 * @param scale The steps to scale in: [DataSizeScale.Binary] (the default) or
 *   [DataSizeScale.Decimal].
 */
fun Int.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
    scale: DataSizeScale = DataSizeScale.Binary,
): String = toDouble().formatReadableDataSize(unit, locale, precision, scale)

@Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
fun Int.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
): String = formatReadableDataSize(unit, locale, precision, DataSizeScale.Binary)

@Deprecated(
    message = "Use formatReadableDataSize instead",
    replaceWith = ReplaceWith("formatReadableDataSize(unit, locale, precision)")
)
fun Int.toReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1
): String = formatReadableDataSize(unit, locale, precision)

/**
 * Formats this [Short] value into a human-readable data size string, in binary steps of 1,024
 * or decimal steps of 1,000.
 *
 * @param unit The unit of measure (defaults to [UnitOfMeasure.Byte]).
 * @param locale The locale for numeric formatting (defaults to [Locale.current]).
 * @param precision The number of decimal places to include (default is 1).
 * @param scale The steps to scale in: [DataSizeScale.Binary] (the default) or
 *   [DataSizeScale.Decimal].
 */
fun Short.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
    scale: DataSizeScale = DataSizeScale.Binary,
): String = toDouble().formatReadableDataSize(unit, locale, precision, scale)

@Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
fun Short.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
): String = formatReadableDataSize(unit, locale, precision, DataSizeScale.Binary)

@Deprecated(
    message = "Use formatReadableDataSize instead",
    replaceWith = ReplaceWith("formatReadableDataSize(unit, locale, precision)")
)
fun Short.toReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1
): String = formatReadableDataSize(unit, locale, precision)

/**
 * Formats this [Byte] value into a human-readable data size string, in binary steps of 1,024
 * or decimal steps of 1,000.
 *
 * @param unit The unit of measure (defaults to [UnitOfMeasure.Byte]).
 * @param locale The locale for numeric formatting (defaults to [Locale.current]).
 * @param precision The number of decimal places to include (default is 1).
 * @param scale The steps to scale in: [DataSizeScale.Binary] (the default) or
 *   [DataSizeScale.Decimal].
 */
fun Byte.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
    scale: DataSizeScale = DataSizeScale.Binary,
): String = toDouble().formatReadableDataSize(unit, locale, precision, scale)

@Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
fun Byte.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
): String = formatReadableDataSize(unit, locale, precision, DataSizeScale.Binary)

@Deprecated(
    message = "Use formatReadableDataSize instead",
    replaceWith = ReplaceWith("formatReadableDataSize(unit, locale, precision)")
)
fun Byte.toReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1
): String = formatReadableDataSize(unit, locale, precision)

/**
 * Formats this [ULong] value into a human-readable data size string, in binary steps of 1,024
 * or decimal steps of 1,000.
 *
 * @param unit The unit of measure (defaults to [UnitOfMeasure.Byte]).
 * @param locale The locale for numeric formatting (defaults to [Locale.current]).
 * @param precision The number of decimal places to include (default is 1).
 * @param scale The steps to scale in: [DataSizeScale.Binary] (the default) or
 *   [DataSizeScale.Decimal].
 */
fun ULong.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
    scale: DataSizeScale = DataSizeScale.Binary,
): String = toDouble().formatReadableDataSize(unit, locale, precision, scale)

@Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
fun ULong.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
): String = formatReadableDataSize(unit, locale, precision, DataSizeScale.Binary)

@Deprecated(
    message = "Use formatReadableDataSize instead",
    replaceWith = ReplaceWith("formatReadableDataSize(unit, locale, precision)")
)
fun ULong.toReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1
): String = formatReadableDataSize(unit, locale, precision)

/**
 * Formats this [UInt] value into a human-readable data size string, in binary steps of 1,024
 * or decimal steps of 1,000.
 *
 * @param unit The unit of measure (defaults to [UnitOfMeasure.Byte]).
 * @param locale The locale for numeric formatting (defaults to [Locale.current]).
 * @param precision The number of decimal places to include (default is 1).
 * @param scale The steps to scale in: [DataSizeScale.Binary] (the default) or
 *   [DataSizeScale.Decimal].
 */
fun UInt.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
    scale: DataSizeScale = DataSizeScale.Binary,
): String = toDouble().formatReadableDataSize(unit, locale, precision, scale)

@Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
fun UInt.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
): String = formatReadableDataSize(unit, locale, precision, DataSizeScale.Binary)

@Deprecated(
    message = "Use formatReadableDataSize instead",
    replaceWith = ReplaceWith("formatReadableDataSize(unit, locale, precision)")
)
fun UInt.toReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1
): String = formatReadableDataSize(unit, locale, precision)

/**
 * Formats this [UShort] value into a human-readable data size string, in binary steps of 1,024
 * or decimal steps of 1,000.
 *
 * @param unit The unit of measure (defaults to [UnitOfMeasure.Byte]).
 * @param locale The locale for numeric formatting (defaults to [Locale.current]).
 * @param precision The number of decimal places to include (default is 1).
 * @param scale The steps to scale in: [DataSizeScale.Binary] (the default) or
 *   [DataSizeScale.Decimal].
 */
fun UShort.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
    scale: DataSizeScale = DataSizeScale.Binary,
): String = toDouble().formatReadableDataSize(unit, locale, precision, scale)

@Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
fun UShort.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
): String = formatReadableDataSize(unit, locale, precision, DataSizeScale.Binary)

@Deprecated(
    message = "Use formatReadableDataSize instead",
    replaceWith = ReplaceWith("formatReadableDataSize(unit, locale, precision)")
)
fun UShort.toReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1
): String = formatReadableDataSize(unit, locale, precision)

/**
 * Formats this [UByte] value into a human-readable data size string, in binary steps of 1,024
 * or decimal steps of 1,000.
 *
 * @param unit The unit of measure (defaults to [UnitOfMeasure.Byte]).
 * @param locale The locale for numeric formatting (defaults to [Locale.current]).
 * @param precision The number of decimal places to include (default is 1).
 * @param scale The steps to scale in: [DataSizeScale.Binary] (the default) or
 *   [DataSizeScale.Decimal].
 */
fun UByte.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
    scale: DataSizeScale = DataSizeScale.Binary,
): String = toDouble().formatReadableDataSize(unit, locale, precision, scale)

@Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
fun UByte.formatReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1,
): String = formatReadableDataSize(unit, locale, precision, DataSizeScale.Binary)

@Deprecated(
    message = "Use formatReadableDataSize instead",
    replaceWith = ReplaceWith("formatReadableDataSize(unit, locale, precision)")
)
fun UByte.toReadableDataSize(
    unit: UnitOfMeasure = UnitOfMeasure.Byte,
    locale: Locale = Locale.current,
    precision: Int = 1
): String = formatReadableDataSize(unit, locale, precision)
