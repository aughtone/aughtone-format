---
name: io-github-aughtone-format-identifiers
description: >-
  The exact-notation member of the aughtone-format family, spelling an identifier
  you already hold the way a place expects. Mask a credit card number to its last
  four digits (•••• 1234) or group it for entry, Amex 4-6-5 included; space an
  IBAN in groups of four; write a MAC address with colons, hyphens, Cisco dots or
  bare hex; wrap a UUID in braces, as a urn:uuid, upper-case or without hyphens;
  compress or expand an IPv6 address (RFC 5952) or bracket it for a URL; show an
  IP address as its reverse DNS name, or an IPv4 as an integer; show a CIDR subnet
  as a netmask, wildcard mask or first-to-last address range; decode a Punycode
  xn-- internationalized domain name (IDN) to Unicode; format an E.164 phone
  number in national, international or RFC 3966 tel URI form, kept on one line;
  prefix a social handle with @. Input must already be the identifier; it does
  not search or clean up free text, and defines no value types. For rounded
  human text such as "1.5 MB" or "3 days ago" use
  io.github.aughtone:format-readable.
license: Apache-2.0
metadata:
  version: "4.5.0"
  repository: https://github.com/aughtone/aughtone-format
---

# io.github.aughtone:format-identifiers

## What it solves

You hold an identifier that is already valid and canonical, and you need it to *look* the way a particular place expects. A MAC written with colons, IEEE hyphens, or Cisco dots. A UUID in braces, as a `urn:uuid:`, or upper-cased the way Apple's Foundation emits it. An IBAN spaced into fours for a statement. A card number grouped for entry, or masked to its last four for a receipt. An IPv4 as its reverse-DNS name or as a bare 32-bit integer. An IPv6 compressed the RFC 5952 way, or expanded, or bracketed for a URL. A CIDR block shown as a netmask, a wildcard mask, or a first-to-last range. An internationalized domain's `xn--` labels decoded back to `café.example`. An E.164 phone number grouped the way its own country writes it.

This is the "I already have the value, I just need the right spelling" layer — the fiddly string work you would otherwise hand-roll and get subtly wrong (IPv6 longest-zero-run compression, Amex `4-6-5` grouping, Punycode's bias adaptation).

**Called from Kotlin only.** The library publishes Kotlin Multiplatform artifacts (common, JVM, Android, iOS, macOS, Linux, Windows, JavaScript and Wasm); there is no separate Swift or JavaScript API.

## How it is meant to be used

Every identifier has **one extension function on `String`, named for what it produces**, taking a **defaulted notation enum** (except `formatHandle`, which has one form). The default is the canonical or most common form, so the ordinary case needs no argument; pass the enum to pick another spelling.

```kotlin
import io.github.aughtone.identifiers.*

"00:00:5e:00:53:01".formatMac()                    // "00:00:5e:00:53:01"   (default: Colon)
"00:00:5e:00:53:01".formatMac(MacNotation.CiscoDotted)  // "0000.5e00.5301"

"123e4567-e89b-12d3-a456-426614174000".formatUuid(UuidNotation.Braces)
// "{123e4567-e89b-12d3-a456-426614174000}"

"GB82WEST12345698765432".formatIban()              // "GB82 WEST 1234 5698 7654 32"
"4111111111111111".formatCardNumber(CardNotation.Masked)  // "•••• 1111"
"192.0.2.0/24".formatIpNetwork(IpNetworkNotation.Range)   // "192.0.2.0 - 192.0.2.255"
"xn--caf-dma.example".formatDomain()               // "café.example"        (default: Unicode)
"+16502530000".formatPhone()                       // "+1 650-253-0000"     (default: International, U+00A0 and U+2011)
```

The full set: `formatMac`, `formatUuid` (+ `Uuid.format`), `formatHandle`, `formatIban`, `formatCardNumber`, `formatIpv4`, `formatIpv6`, `formatIpNetwork`, `formatDomain`, `formatPhone`. Each notation enum documents its own forms.

Where a Kotlin-native type exists, an overload hangs off it: `kotlin.uuid.Uuid.format(notation)` sits beside `String.formatUuid`. It is `@ExperimentalUuidApi`, like `Uuid` itself.

## Invariants and traps

**Valid input only — most of these throw on anything else, but the output is always the requested notation.** The UUID, card, IPv4, IPv6 and network formatters expect the identifier already normalized (the 8-4-4-4-12 UUID, bare card digits, dotted-decimal IPv4) and throw on anything else. `formatMac` and `formatIban` read any of their own notations in either case — a MAC as colon, IEEE hyphen, Cisco dotted or bare hex; an IBAN compact or spaced — and always write the notation asked for, in its own case (`"00-00-5E-00-53-01".formatMac()` is `"00:00:5e:00:53:01"`; `"gb82 west 1234 5698 7654 32".formatIban(IbanNotation.Compact)` is `"GB82WEST12345698765432"`). `formatPhone` reads an E.164 number written plain or with spaces, hyphens, dots or parentheses (`"+1 (650) 253-0000"`), and needs the leading `+` and calling code. `formatDomain`, `formatHandle` check far less: `formatDomain(DomainNotation.Ascii)` returns its input as it is, `formatDomain` decodes only `xn--` labels and passes the rest through, and `formatHandle` rejects only an empty username. Symptom: an `IllegalArgumentException` at the format call — input that is not the identifier is treated as a *programming error*, it is not searched or "cleaned up". Do not point these at raw free text; normalize upstream first, then format. Hexadecimal letter case is accepted either way for a MAC address, a UUID and an IPv6 address. Only the ASCII digits and letters count as hexadecimal: fullwidth or other-script digits are rejected. `formatHandle` collapses any leading `@` signs into one and rejects a value that is nothing but `@`.

**`CardNotation.Masked` is lossy by design.** It keeps only the last four digits behind a fixed `••••` group and does not preserve length. Symptom: you cannot recover the PAN from the output — use it for display only, never as a value you store or parse back.

**`formatDomain` decodes, it does not validate.** It is a table-free RFC 3492 Punycode decode of `xn--` labels and nothing more — no IDNA/UTS-46 validation or mapping, no confusable/mixed-script check (those need the Unicode tables and stay upstream). Symptom: it throws only when an `xn--` label is not valid Punycode; a structurally-odd-but-decodable label passes through unchecked.

**`formatIpv6` rejects IPv4-embedded forms.** Symptom: an `IllegalArgumentException` on a trailing dotted-quad such as `::ffff:192.0.2.1`; more than one `::`, the wrong group count, or a group over four hex digits also throw.

**`formatPhone` is the one impure formatter.** National and international grouping are not derivable from E.164 alone, so it uses per-country metadata from `io.github.aughtone:phonenumber` (the module's only dependency; the metadata is dead-code-eliminated for callers that never format a phone). It reads a number with or without punctuation, and the output is always the notation's own grouping. Symptom: an `IllegalArgumentException` for a number without its leading `+` and calling code, or a calling code the metadata does not know.

**`formatPhone` groups with no-break characters by default.** `National` and `International` write U+00A0 where the grouping has a space and U+2011 (non-breaking hyphen) where it has a hyphen, so the number never wraps across a line; they look the same. Symptom: `assertEquals("+1 650-253-0000", e164.formatPhone())` fails with two strings that print identically. Pass `separators = PhoneSeparators.Ascii` for the plain characters where text is compared or processed as bytes (a CSV column, a log, a test fixture). `Rfc3966` is a URI and always keeps ASCII hyphens. `formatPhone` reads its own no-break output back.

## What moved, and what it used to be called

**Output changed in 4.4.0: `formatPhone` writes no-break spaces and hyphens.** Same call, different bytes: `"+16502530000".formatPhone()` is `"+1 650-253-0000"` written with U+00A0 and U+2011, not U+0020 and U+002D, in `National` and `International`. Code comparing the result with a typed literal, or splitting it on `' '` or `'-'`, now misses; pass `separators = PhoneSeparators.Ascii` for the 4.3 characters. `Rfc3966` output is unchanged.

**More lenient in 4.2.0.** `formatMac` accepts every `MacNotation` spelling (it accepted only the colon form) and `formatIban` accepts lower case and the spaced print form (it accepted only compact upper case); both threw `IllegalArgumentException` for those before. Output is unchanged for input that was accepted before. `formatPhone`'s acceptance of punctuated numbers, which 4.1 documented as an accident of its parser, is now part of its contract.

**Stricter in 4.1.1.** Fullwidth and other-script digits are no longer accepted as hexadecimal by `formatMac`, `formatUuid` and `formatIpv6` — in 4.1.0 `"００:00:5e:00:53:01".formatMac()` passed them through, and `formatIpv6` silently converted Arabic-Indic digits. `formatHandle` rejects a value that is nothing but `@` (it returned `"@"`) and collapses repeated leading `@` signs (`"@@alice"` gives `"@alice"`, it gave `"@@alice"`). `formatDomain` rejects an empty `xn--` label and a Punycode label that starts with its delimiter. Each now throws `IllegalArgumentException`.

**This module is new in 4.0.0 — there is no earlier version of it.** The trap is not a rename but a wrong instinct: an agent that already "knows" `aughtone-format` will not expect identifier formatting to exist here and will reach for `io.github.aughtone:format-readable`, or invent an identifier value type, or write the string surgery by hand.

- Identifier *notation* formatting lives in this module, published as the **separate** coordinate `io.github.aughtone:format-identifiers` (not folded into another module), as of 4.0.0.
- The functions are named `formatX`, **never** `formatReadableX`. There is no "readable" variant of an identifier formatter — see *What it is not for*.
- This module defines **no value types**. If you are looking for a `MacAddress`, `Iban`, or similar type, it is not here (see below).

## What it is not for

- **Not a parser, validator, or normalizer.** Canonical value in, chosen notation out. Cleaning up messy, spaced, mis-cased, or partial input is a normalization concern and belongs upstream, not here.
- **Not a home for value types.** This module only formats strings (and `Uuid`); it does not define identifier types.
- **Not human-magic readability.** Ordinals, `"1.5 MB"`, `"3 days ago"`, spelled-out numbers — that is `io.github.aughtone:format-readable`. This module is exact, reversible notation, not prose.
- **Domain:** not IDNA/UTS-46 validation, script/bidi checks, or confusable detection.
- **Card:** no Luhn check and no network detection beyond the Amex length/IIN grouping; `Masked` is display-only.
