# Money display precision

## Overview

**Type:** New feature

Choose how many decimal places monetary report values display.

## Problem in original Portfolio Performance

Standard money labels showed two decimals even when a broad overview was sufficient.

## What this patch changes

Report money labels and applicable CSV exports use your chosen precision. The setting is saved. The default is two decimal places. Small nonzero amounts can optionally keep their cents when the standard precision is lower.

## How to use

Open **Settings** (or **Preferences**) and select **Presentation → Formatting**.
Set **Display precision (digits) for monetary values** to 0, 1 or 2.
Enable **Keep 2 decimal places for small amounts** and enter a positive value in **Amounts less than**. The option starts off, and the threshold defaults to 100. Enter the threshold in currency units with up to two decimal places.

## Practical example

Set zero decimals and enable the small-amount option with a threshold of 100. A fee of USD 0.35 still appears as USD 0.35 and USD 99.99 keeps its cents. USD 100.00 and a true zero use the standard display precision. The comparison uses the absolute amount before rounding, in its displayed currency. Applicable CSV exports follow the same display rules.

## Limitations and important notes

A rounded total can differ from the sum of rounded rows. Editing, stored values, quantities, percentages and quotes retain their usual precision. Special-purpose formats keep their own rules.

## Version history

First included in [Custom 0.90.0-r6](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r6). The small-amount option was added for Custom 0.91.0-r4.

## Screenshots

![Formatting settings showing zero monetary decimal places alongside separate share and calculated quote settings](../screenshots/money-display-settings.png)

*The monetary precision setting is separate from the settings for shares and calculated quotes.*

![Statement of Assets with two decimal places highlighted in Purchase Value and Market Value](../screenshots/money-display-comparison.png)

*Purchase Value and Market Value show two decimals here. Compare the same values rounded to whole units in the [Last Purchase screenshot](last-purchase-columns.md#screenshots).*

![Formatting settings with zero monetary decimal places and two decimals retained for amounts below 100](../screenshots/money-display-small-amounts.png)

*With zero standard monetary decimal places, eligible small amounts such as fees still show two decimals.*

## Technical details

Introduced in **kibkib-v0.90.0-r6**, based on official PP 0.90.0.
Author: **kibkib, with AI assistance**. Supplied as
`pp-money-display-precision.patch`; no upstream PR has been submitted.

## Purpose and scope

The global Formatting preference offers 0, 1 or 2 decimal places for monetary
labels. The default is 2, preserving existing PP output. The optional threshold uses the
exact minor-unit amount before the existing formatter rounds it. Both settings
are stored in the workspace preferences. Monetary report cells,
totals and chart tooltips using `Values.Amount` or `Values.Money` follow the
preference. Report table/tree CSV follows these labels. At the user's explicit
request, transaction CSV and VINIS monetary exports also follow the selected
display precision. Such rounded exports are display exports and cannot preserve
cents omitted from their text. The original portfolio retains its full values.

Shares, percentages, exchange rates, security quotes and calculated quotes keep
their existing precision. This includes the last-purchase price and percentage
columns from r5. Explicit upstream abbreviated formats (`AmountShort`,
`MoneyShort`) and extended `AmountFraction` formats retain their own precision.
This is not a blanket override of every numeric string in PP.

## Implementation and adaptations to the supplied patch

- Adapt the supplied FormatHelper/Values hunks to the whitespace/context of
  0.90.0. Preserve the supplied volatile precision, invalid-value fallback to 2
  and dynamic format supplier (no stale cached money format).
- Add `FORMAT_MONEY_DIGITS` to the standard PP instance preference store, default
  2, and an IntegerFieldEditor restricted to 0..2. English and Czech labels are
  provided; other languages fall back to the English base resource.
- Load and update the formatter in `Preference2EnvAddon`, alongside the existing
  share/quote settings. `PortfolioPart` only requests the normal view refresh.
  This also initializes the setting when no portfolio is open. PP's existing
  ScopedPreferenceStore/PortfolioPlugin stop lifecycle persists the preference.
- Keep `Values.Amount.pattern()`, precision, scaling and the existing input
  converters unchanged. Add fixed `AmountFullPrecision`/`MoneyFullPrecision`
  formatters for editing and diagnostics. In particular, the balance discrepancy
  dialog's inline editor and all FIRE money inputs must retain cents even when
  their labels are rounded.
  Keep transaction validation, import diagnostics and Money/MutableMoney textual
  diagnostics at their previous full precision. These are rendering changes,
  not changes to arithmetic, validation rules or import parsing.
- Preserve CSV exporters' existing use of `Values.Amount`, as clarified by the
  user. Round only formatted output, never the source transactions.
- Canonicalize the two modified translation resources with PP's formatter.
  Add focused regressions; no distribution branding or dependency on earlier
  functional patches is part of this feature commit.

## Rounding, totals and compatibility

Use the supplied Java Formatter behavior, including symmetric half-up display
rounding and locale-specific separators. A negative amount rounded to zero may
display a minus sign. Totals are calculated from original cents and rounded
after addition, so a displayed total can differ from the sum of rounded rows.
Currency codes and Discreet Mode behavior remain unchanged. The preference is
global to the existing Custom Eclipse workspace, not a portfolio XML property.
No change to the portfolio model, XML format, settings serialization or financial
calculation algorithms is introduced.

The feature is independently based on stable 0.90.0 with no dependencies on the
four previous patches. All five are integrated using the existing pinned registry
and deterministic integrator. Earlier feature commits and release tags stay
unchanged. This stage does not qualify or build upstream master.

## Automated regression scenarios

`MoneyDisplayPrecisionTest` covers defaults/invalid values, precision switches,
positive/negative ties and zero, multiple currency codes, Czech locale, totals
after exact addition, full-precision input patterns, quotes/shares/percentages,
Discreet Mode and explicit short formats. It also covers signed and zero amounts,
values at the threshold, fractional thresholds, switching the option off, and
locale-specific output.

`MoneyDisplayPrecisionIntegrationTest` covers transaction converter round trips,
inline editing and repeated FIRE input commits without losing hidden cents,
startup preference application and view refresh, standard preference save/reopen
with an Eclipse preference export/import disk round trip (the Tycho test runtime
has no instance location), conditional threshold editing and rejection of invalid input,
actual transaction CSV matching display while leaving amounts unchanged, and
actual report table CSV for negative/total values.

STANDARD additionally runs the complete Maven suite, including all earlier
patch regressions, and packages a portable Windows x64 ZIP with the unchanged
bundled JRE. No interactive GUI, Sandbox, installer or upstream-master build.
Preference tests exercise persistence and startup application automatically;
an actual application restart remains part of the manual acceptance steps.

## Manual acceptance

Use a copy of a portfolio. In Settings → Formatting, select 0, 1 and 2 in turn.
Check positive/negative money, totals and foreign currencies in the asset and
performance reports. Verify share, quote, percentage and last-purchase columns
remain unchanged. Export the visible report and transactions to CSV and compare
the monetary text. Open an existing transaction and the expected-balance editor:
their input fields must still show full cents; cancel without changes. Restart
the application with the same workspace and confirm that the precision, small-amount
option and threshold survive. Repeat with a threshold such as 12.50, check both
signs and amounts just below and exactly at the boundary, and verify that
disabling the option restores the standard precision.
