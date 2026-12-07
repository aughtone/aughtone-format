// Generates the date and time interval patterns that :datetime bundles, from the Unicode CLDR
// JSON data (the cldr-dates-full package).
//
//   node tools/cldr/interval-formats.mjs <path to cldr-dates-full/main>
//
// Run it from the repository root. It rewrites one file and prints what it wrote. The CLDR
// version it used is recorded in it. Do not edit the generated file by hand.
//
// The locales are the ones :datetime bundles date patterns for, read from its pattern table, so
// the two stay in step. For each, it keeps the interval patterns of every skeleton CLDR publishes —
// the date and time styles use some of them, and ranges of chosen fields the rest — plus the
// locale's interval fallback, which joins two complete values when no pattern applies.
import { readFileSync, writeFileSync, existsSync } from "node:fs";
import { join } from "node:path";

const main = process.argv[2];
if (!main || !existsSync(main)) {
  console.error("usage: node tools/cldr/interval-formats.mjs <path to cldr-dates-full/main>");
  process.exit(1);
}
const version = JSON.parse(readFileSync(join(main, "..", "package.json"), "utf8")).version;

// Every skeleton CLDR publishes an interval for: the date and time styles find their own or the
// nearest among the year-month-day ones and the hours and minutes, and a range of chosen fields
// (formatReadableFieldsRange in :readable) finds the nearest to its fields among all of them.
const isWanted = (skeleton) => skeleton !== "intervalFormatFallback";
const STYLES = ["short", "medium", "long", "full"];
// Library pattern keys that are not CLDR locale identifiers.
const CLDR_ID = { CA: "en-CA", US: "en", no: "nb" };
// Bundled locales CLDR no longer publishes: from CLDR 49 its production data leaves out the
// locales below its Basic coverage level, Inuktitut among them. Their entry is kept as it was
// last generated, from CLDR 48, read back from the file this script rewrites.
const RETAINED = ["iu"];
const OUTPUT = "datetime/src/commonMain/kotlin/io/github/aughtone/datetime/format/resources/formats/LocaleIntervalFormats.kt";
const retainedEntry = (key) => {
  const entry = new RegExp(`^    "${key}" to IntervalFormats\\(\\n[\\s\\S]*?\\n    \\),$`, "m").exec(readFileSync(OUTPUT, "utf8"));
  if (!entry) throw new Error(`no earlier entry to keep for ${key}`);
  return entry[0];
};

const patternTable = readFileSync(
  "datetime/src/commonMain/kotlin/io/github/aughtone/datetime/format/resources/formats/LocaleDatePatterns.kt",
  "utf8",
);
const keys = [...patternTable.matchAll(/^    "([A-Za-z-]+)" to DatePatterns/gm)].map((m) => m[1]);

const kotlinString = (text) => JSON.stringify(text).replace(/\$/g, "\\$");
const entries = [];
for (const key of keys) {
  const id = CLDR_ID[key] ?? key;
  const file = join(main, id, "ca-gregorian.json");
  if (RETAINED.includes(key) && !existsSync(file)) { entries.push(retainedEntry(key)); continue; }
  if (!existsSync(file)) throw new Error(`no CLDR data for ${key} (${id})`);
  const gregorian = JSON.parse(readFileSync(file, "utf8")).main[id].dates.calendars.gregorian;
  const intervals = gregorian.dateTimeFormats.intervalFormats;
  const styles = STYLES.map((style) =>
    `            "${style}" to (${kotlinString(gregorian.dateSkeletons[style])} to ${kotlinString(gregorian.dateFormats[style])}),`);
  // Packed into one string: skeletons separated by U+001E, a skeleton and its patterns by U+001F,
  // and its patterns by U+001D, each led by the letter of the field that differs. None of them
  // appears in CLDR's patterns, which is checked.
  const packed = Object.keys(intervals).filter(isWanted).map((s) => {
    // Keys such as "d-alt-variant" are alternatives CLDR offers beside the default; only the
    // default, one field letter, is kept.
    const byField = Object.entries(intervals[s])
      .filter(([field]) => field.length === 1)
      .map(([field, pattern]) => {
        if (/[\u001c-\u001f]/.test(pattern)) throw new Error(`${key} ${s}: a separator in ${JSON.stringify(pattern)}`);
        return field + pattern;
      });
    return `${s}\u001f${byField.join("\u001d")}`;
  }).join("\u001e");
  entries.push(`    "${key}" to IntervalFormats(
        fallback = ${kotlinString(intervals.intervalFormatFallback)},
        dateTimeJoin = ${kotlinString(gregorian.dateTimeFormats.medium)},
        dateStyles = mapOf(
${styles.join("\n")}
        ),
        packedPatterns = ${kotlinString(packed)},
    ),`);
}

const out = `package io.github.aughtone.datetime.format.resources.formats

// ─────────────────────────────────────────────────────────────────────────────
// Generated from Unicode CLDR ${version} by tools/cldr/interval-formats.mjs — do not edit by
// hand; change the generator and run it again.
// ─────────────────────────────────────────────────────────────────────────────

/**
 * A locale's interval formats, as Unicode CLDR publishes them.
 *
 * @property fallback Joins two complete values when no pattern applies: \`{0}\` is the start and
 *   \`{1}\` the end ("{0} – {1}" in English).
 * @property dateTimeJoin Joins a date (\`{1}\`) and a range of times (\`{0}\`) on one day: CLDR's
 *   medium date-time pattern, as ICU's interval formatter uses it ("{1}, {0}" in English).
 * @property dateStyles For each date style ("short", "medium", "long", "full"), CLDR's skeleton
 *   for it and CLDR's own date pattern, so the library can tell whether its pattern for the style
 *   is CLDR's and, if it is, use CLDR's skeleton rather than guess one from the letters.
 * @property patterns Interval patterns by skeleton ("yMMMd", "hm", …) and then by the greatest
 *   field that differs between the two ends ('y', 'M', 'd', 'a', 'h', 'H', 'm'). A pattern
 *   repeats a field to mark where the end begins: "MMM d – d, y". They are packed into one string
 *   — skeletons separated by U+001E, a skeleton and its patterns by U+001F, its patterns by U+001D,
 *   each led by its field letter — and read on first use, because a map literal of this size is
 *   more than the JVM allows in one class initialiser.
 */
internal class IntervalFormats(
    val fallback: String,
    val dateTimeJoin: String,
    val dateStyles: Map<String, Pair<String, String>>,
    private val packedPatterns: String,
) {
    val patterns: Map<String, Map<Char, String>> by lazy {
        if (packedPatterns.isEmpty()) emptyMap()
        else packedPatterns.split('\u001E').associate { entry ->
            entry.substringBefore('\u001F') to entry.substringAfter('\u001F').split('\u001D')
                .filter { it.isNotEmpty() }.associate { it[0] to it.substring(1) }
        }
    }
}

/** Interval formats keyed like the date patterns in [localeDatePatterns]. */
internal val localeIntervalFormats: Map<String, IntervalFormats> = mapOf(
${entries.join("\n")}
)
`;
const path = OUTPUT;
writeFileSync(path, out);
console.log(`CLDR ${version}: ${keys.length} locales, wrote ${path} (${out.length} characters)`);
