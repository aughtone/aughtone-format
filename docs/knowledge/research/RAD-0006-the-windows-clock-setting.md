# The Windows Clock Setting

RAD-0006 · 2026-12-07 · status: open
Keywords: 12 or 24 hour clock on Windows, is24HourFormat, time shows AM and PM when the PC is set to 24-hour, Region settings time format, GetLocaleInfoEx, LOCALE_ITIME, LOCALE_SSHORTTIME, iTime registry, mingwX64, Kotlin/Native Windows, JVM on Windows ignores the system clock setting, why not read the registry
Measured against: Windows 10 22H2 (build 19045), x64, with the display language and region set to English (Canada) and the time format left at its default; Kotlin 2.5.0, Kotlin/Native `mingwX64`, cross-compiled on macOS; 2026-12-07.

## Question

On Windows a person chooses a 12 or a 24 hour clock in the Region settings, whatever their language. Can the library read that choice on Kotlin/Native for Windows, so a time it formats matches the clock in the taskbar, where it now follows the locale's convention?

It came up when the Windows native target was added. The library already asks the platform on Android, on Apple platforms and in the browser, and falls back to the locale only where the platform has no answer.

## What happens today

`is24HourFormat(locale)` asks `isPlatform24HourSettingEnabled()`, and uses the locale's CLDR preference when that returns `null`.

| Platform | Where the answer comes from |
|---|---|
| Android | `DateFormat.is24HourFormat`, the system setting |
| iOS and macOS | The `j` template of `NSDateFormatter`, which follows the system setting |
| JavaScript and Wasm | `Intl.DateTimeFormat().resolvedOptions().hourCycle` |
| JVM | `null`: the locale's convention |
| Linux native | `null`: no one setting every desktop honours |
| Windows native | `null`: the locale's convention |

So on Windows a person in Canada who set a 24-hour clock sees `2:05 p.m.` from the library, because English in Canada prefers 12 hours.

## Options

**A. Ask the Win32 locale API for `LOCALE_ITIME`.** `GetLocaleInfoEx(LOCALE_NAME_USER_DEFAULT, LOCALE_ITIME, …)` returns `"0"` for an AM and PM clock and `"1"` for a 24-hour one, for the current user with their overrides applied. It is one call and one character to read.

**B. Read the time pattern and look at its hour letter.** `LOCALE_SSHORTTIME` and `LOCALE_STIMEFORMAT` return the pattern itself (`"h:mm tt"`, `"HH:mm"`); a lower-case `h` is 12 hours and an upper-case `H` is 24. This is what the Apple implementation does with its template, and it reads the truth even where a person typed a custom format. It needs the pattern's quoted text skipped, since a literal may hold an `h`.

**C. Read the registry.** `HKCU\Control Panel\International` holds `iTime`, `sShortTime` and `sTimeFormat`. It is the same data the API returns, reached with more code and without the API's handling of a user with no overrides.

**D. Leave it to the locale.** What happens now. Correct for everyone who kept their region's default, wrong for everyone who changed it.

## Findings

Measured:

- **The API is reachable from Kotlin/Native with no extra build configuration.** `GetLocaleInfoEx` is in the `platform.windows` bindings Kotlin/Native ships for `mingwX64`; a test binary that calls it cross-compiles on macOS and runs on Windows. No `cinterop` definition is needed.
- **It returns the setting.** On the machine above: `LOCALE_ITIME` is `"0"`, `LOCALE_SSHORTTIME` is `"h:mm tt"`, `LOCALE_STIMEFORMAT` is `"h:mm:ss tt"`, and `LOCALE_SNAME` is `"en-CA"`. The registry values `iTime`, `sShortTime` and `sTimeFormat` are the same.
- **Passing a null locale name means the current user**, which is what `LOCALE_NAME_USER_DEFAULT` is.

Not measured, and the part that matters:

- **A machine where the setting differs from the region's default.** The machine measured is 12-hour in a 12-hour locale, so the API and the locale agree and the test shows only that the call works. The case this is for is the other one.
- **Whether a change takes effect in a running process.** Windows broadcasts `WM_SETTINGCHANGE` when the setting changes; whether `GetLocaleInfoEx` returns the new value without a restart was not tried.
- **The cost of calling it for every time formatted.** The library asks on each call and keeps nothing.

Assumed, not checked: that options A and B agree on every machine. Microsoft documents `LOCALE_ITIME` as derived from the time format, which suggests they do.

The proof of concept was a test in a `mingwTest` source set that printed the four values. It was deleted once it had run; the finding above is all it showed.

## Leaning

Option A, with `null` when the call fails so the locale still decides. It is the smallest change that honours the setting, and the function it fills in already has the right shape: `isPlatform24HourSettingEnabled()` in `mingwMain` returns `null` today.

Option B is the fallback if A turns out to disagree with what the taskbar shows on a machine with a custom format.

This is not a commitment. It needs the unmeasured case tried first: set a 24-hour clock on a machine whose region prefers 12, and confirm both the API's answer and the library's output.

## Open questions

- **The JVM on Windows has the same gap, and probably more users.** A desktop app on the JVM gets `null` too, and Java formats with its own CLDR data unless it is started with the host locale provider. Reading the setting there means JNA, JNI or a child process, each of which is a dependency or a cost this library does not have. Is that worth doing, and is it this library's job or the app's?
- **Should the answer be cached?** Asking on every call is simple and always current. Caching is faster and goes stale when the person changes the setting.
- **Does macOS native need the same check?** It shares the Apple implementation with iOS, which reads the system setting; that it does so on macOS was not verified here.
- **Linux stays as it is** unless a setting that most desktops honour turns up. `LC_TIME` names a locale, not a clock.
