# Portfolio Performance Custom changelog

Custom revisions are based on the corresponding official Portfolio Performance release. Tags
identify immutable source versions; asset availability and qualification
scope are recorded separately. Patch authorship and upstream references are
recorded in the patch registry.

## Unreleased documentation maintenance

### Distribution and documentation

- Expand the generated patch overview with user-facing descriptions, patch
  types and revision links. Add usage examples and a screenshot guide.
- Illustrate reporting and dashboard changes using screenshots of the bundled
  Kommer example portfolio.
- Introduce the Custom README, registry-generated active-patch table and
  release history. Publish complete English patch documentation without
  duplicate Czech copies. Establish English public documentation, code
  comments, commit messages and PR descriptions; internal STAGE reports
  and operational documentation remain Czech.
- Documentation-only maintenance after r4 does not rebuild or requalify
  the application and does not change existing release tags or artifacts.

## kibkib-v0.91.0-r4

### New feature

- **[Remember the selected instrument](distribution/patches/remember-security-selection.md)**.
  Restore the instrument selection when switching reports or clearing a filter.
  The Transactions and Trades detail tabs show matching rows without selecting them.
- **[Instrument attributes in transaction tables](distribution/patches/transaction-security-attributes.md)**.
  Add optional attribute columns in Transactions and through the instrument submenu in Trades.

### Enhancement

- **[Dashboard data series](distribution/patches/dashboard-all-widget-data-series.md)**.
  Apply one series to supported widgets across the current dashboard.
- **[Trades filters and details](distribution/patches/trades-shared-period.md)**.
  Filter trades by start or end date, holding period or consecutive FIFO losses.
  See the active date rule in the period tooltip and open Transactions or Trades
  for the selected instrument in the information pane.
- **[Trade amounts, execution costs and returns](distribution/patches/transaction-value-currency.md)**.
  Show entry and exit values in the instrument currency, returns and IRR
  excluding FX, and optional buy and sell FX rates, prices per share and fees.
- **[Currency-neutral drawdowns](distribution/patches/currency-neutral-drawdown-overview.md)**.
  Enable **Exclude FX** independently in the Drawdown overview and Drawdown chart.
- **[Drawdown overview](distribution/patches/drawdown-overview-widget.md)**.
  See the closing asset value at the performance peak next to the elapsed days and in the tooltip.
- **Currency-neutral IRR**. Add the annualized indicator to
  [Statement of Assets](distribution/patches/statement-of-assets-currency-effects.md)
  and the [dashboard](distribution/patches/currency-performance-widgets.md).
- **[Currency performance charts](distribution/patches/currency-performance-charts.md)**
  and **[dashboard widgets](distribution/patches/currency-performance-widgets.md)**.
  Use the label **Net Performance excl. FX** for the neutral net performance series and indicator.
- **[Money display precision](distribution/patches/money-display-precision.md)**.
  Keep cents on nonzero amounts below a configurable threshold.

### Bug fix

- **[Cash account transaction order](distribution/patches/account-transaction-order.md)**.
  Use the same order in the date-sorted table and the running balance. Credits
  precede debits at equal timestamps.
- **[Inactive and duplicate exchange rates](distribution/patches/inactive-exchange-rates.md)**.
  Ignore inactive custom rates, refresh conversions when activity changes, and
  prevent saving a second active instrument for the same currency pair.

## kibkib-v0.91.0-r3

### New feature

- **[Fill missing historical quotes](distribution/patches/fill-missing-historical-quotes.md)**. Retrieve provider history for all or selected securities and add only missing dates.
- **[Assign trading calendars by exchange](distribution/patches/assign-trading-calendar.md)**. Assign existing exchange calendars in bulk with a result summary and an optional read-only Calendar column.

### Enhancement

- **[Currency effects in Statement of Assets](distribution/patches/statement-of-assets-currency-effects.md)**. Compare actual returns with performance excluding currency effects using four optional reporting-period columns.
- **[Shared currency performance series](distribution/patches/currency-performance-series.md)**. Use the same selected-series calculation for currency-neutral performance and currency effects, including cash and internal currency transfers as applicable.
- **[Currency performance dashboard widgets](distribution/patches/currency-performance-widgets.md)** and **[chart series](distribution/patches/currency-performance-charts.md)**. Display the four performance and currency-effect metrics for standard selected data series.
- **[Search in Statement of Assets](distribution/patches/statement-of-assets-search.md)**. Filter visible securities and accounts while retaining the existing report values.
- **[Transaction value in report currency](distribution/patches/transaction-value-currency.md)**. Display historical transaction values in the currency selected in Statement of Assets.
- **[Security chart currency](distribution/patches/security-chart-currency.md)**. Compare a security in multiple currencies with normalized additional curves and actual quote values in tooltips.
- **[Latest quote line](distribution/patches/latest-quote-line.md)**. Preserve the reference line for the main chart currency alongside additional curves.

### Bug fix

- **[Drawdown chart highlights](distribution/patches/drawdown-chart-highlights.md)**. Focus the chart from the beginning of the last continuous zero-drawdown segment through the selected period end and render a single terminal zero as a line.
- **Custom application model**. Refresh the stored menu model when the Custom release changes while preserving the previous layout through the standard PP migration. The main window title shows the exact Custom release.

### Localization

- **[Reporting period notes](distribution/patches/reporting-period-notes.md)** and **[Reset dashboard widget label](distribution/patches/widget-reset-label.md)**. Retain the approved changes and the corrected English source language conventions in the cumulative revision.
- Localize the installer through the standard NSIS language mechanism.

## kibkib-v0.91.0-r2

### New feature

- **Drawdown overview**. Compare maximum and current drawdowns in one
  dashboard widget. See the date of the performance peak, the time since
  that peak, and the net change in value over each drawdown interval.

### Enhancement

- **[Drawdown chart highlights](distribution/patches/drawdown-chart-highlights.md)**.
  Highlight the longest decline, drawdown and recovery, or show the chart
  from the last performance peak.
- **[Reset dashboard widget label](distribution/patches/widget-reset-label.md)**.
  Include a widget-specific reporting period in its default title when it
  differs from the dashboard period.

### Bug fix

- **[Drawdown recovery calculation](distribution/patches/drawdown-recovery-fix.md)**.
  Measure recovery from the actual trough when the reporting period ends on a
  new low.
- **[Chart tooltip bounds](distribution/patches/chart-tooltip-bounds-fix.md)**.
  Hide tooltips outside the plot and keep dates within the visible chart range.

## kibkib-v0.91.0-r1

### Enhancement

- **Reporting period notes**. Add an optional note when creating a period,
  then edit or clear it in the period manager. A note appears beside the standard
  period name and is saved with the portfolio. Period identities and performance
  calculations are unchanged. The feature was first manually verified in the
  unpublished 0.90.0-r16 candidate and is first released in 0.91.0-r1.

### Distribution and documentation

- Upgrade the Custom base from official Portfolio Performance 0.90.0 to
  0.91.0 with 11 active patches. Keep upstream fixes to reporting valuations,
  IRR, chart tooltips and axes, dashboard updates and binary version detection.

## kibkib-v0.90.0-r15

### Enhancement

- **Latest quote line**. The final chart point uses the same quote as the
  Quote column on that date. Enable a dashed reference line at the latest
  available quote, including when viewing an earlier period.
- **Reset dashboard widget label**. Asset Chart and Performance Chart show
  their localized names and include a widget-specific reporting period when
  it differs from the dashboard period. The default omits data series and
  filters, and user-edited labels are preserved.

## kibkib-v0.90.0-r14

### Enhancement

- **Security chart currency**. Choose the currency of the historical quote
  chart independently of the reporting currency and compare securities in a
  common currency. The tooltip shows the converted quote and its original
  currency amount together.

## kibkib-v0.90.0-r13

### Enhancement

- **Taxonomy grouping level**. Choose the grouping depth in Statement of Assets
  and Performance → Trades. Each report remembers the setting separately for
  each taxonomy. See the [patch guide](distribution/patches/taxonomy-grouping-level.md).
- **Percentage totals in Statement of Assets**. The report displays aggregate
  Capital Gains % for FIFO and Moving Average, and Absolute Performance %,
  in the total rows and classification groups. See the
  [patch guide](distribution/patches/statement-of-assets-percentage-totals.md).

The percentage totals patch builds on the taxonomy grouping level patch. The
registry records the exact source commits and their integration order.

## kibkib-v0.90.0-r11

### Fixes

- **Reset dashboard widget label** (`widget-reset-label`): newly added
  widgets start with their computed localized default, including selected
  series, so Reset label is disabled immediately. Changing a series updates
  a default label and preserves customized titles. Copied and loaded widgets
  retain their stored labels.
  [Behavior and regression coverage](distribution/patches/widget-reset-label.md).

### Distribution

- Includes all seven approved patches. Windows x64 portable ZIP and installer,
  and Linux GTK x64 archive with their bundled runtimes.
- The user confirmed the widget fix in the previous development build.
  See the release qualification notes for the scope of r11 package testing.

## kibkib-v0.90.0-r10

### Functional patches

- **Reset dashboard widget label** (`widget-reset-label`): show the localized
  default, including selected series, on the existing Label line in the widget
  tooltip and in the first gray context-menu entry. Reset remains visible and
  is disabled on exact equality. The widget title and Edit label continue to
  use the stored value. The reset action has no separate tooltip.
  [Behavior and regression coverage](distribution/patches/widget-reset-label.md).
- Keep all six other patches.

### Distribution and verification

- STANDARD: 13 widget regressions in the full Maven suite and a portable
  Windows x64 ZIP. User-reported Ubuntu launch verification applies to r9.

## kibkib-v0.90.0-r9

### Functional patches

- **Reset dashboard widget label** (`widget-reset-label`): preview the localized
  default, including selected data series, in the standard menu tooltip. Keep
  the reset action visible and disable it when the label matches exactly.
  The preview does not edit the widget. Author: kibkib, with AI assistance.
  [Implementation and platform limitations](distribution/patches/widget-reset-label.md).
- Keep all six other patches.

### Distribution and verification

- STANDARD: 11 widget regressions in the full Maven suite and a portable
  Windows x64 ZIP. The bundled SWT supports menu tooltips on Windows and GTK3;
  GTK4 ignores them. Native Linux hover was not tested for this release.

## kibkib-v0.90.0-r8

### Functional patches

- **Reset dashboard widget label** (`widget-reset-label`): an explicit Reset label
  action restores the current localized type and configured data-series label,
  refreshes it immediately and saves it using the existing label mechanism.
  Available for existing widgets without migration or new configuration keys.
  Author: kibkib, with AI assistance. No upstream PR submitted.
  [Implementation, seven regressions and limitations](distribution/patches/widget-reset-label.md).
- Preserve the earlier patches.

### Distribution and verification

- STANDARD: seven targeted widget regressions, complete Maven suite and Windows
  x64 portable ZIP. No Sandbox, interactive GUI, installer or Linux qualification.
- Preserve the bundled runtime and data formats. The r7 publication plan is
  revoked; a new publication plan and remaining packages require r8 manual review.

## kibkib-v0.90.0-r7

### Integration and verification

- STANDARD: targeted importer/conflict regressions, complete Maven suite and
  portable Windows x64 ZIP. No Sandbox, interactive GUI or installer testing.
- Keep production Java, other languages, data formats and bundled JRE unchanged.

## kibkib-v0.90.0-r6

### Functional patches

- **Money display precision** (`money-display-precision`): global Formatting
  preference for 0, 1 or 2 monetary decimal places, default 2. Report and
  transaction CSV exports follow the displayed precision as requested by the
  user. Shares, percentages and quotes retain their own precision.
  [Details](distribution/patches/money-display-precision.md).
  Author: kibkib, with AI assistance. No upstream PR submitted.
- Keep all four previous functional patches. The user manually verified r5
  and confirmed all existing functionality.

### Bug fixes and safeguards

- Adapt the supplied patch so the expected-balance inline editor preserves
  cents, including FIRE widget inputs. Retain full-precision transaction input, validation/import diagnostics
  and Money textual diagnostics. Initialize the global preference at application
  startup through PP's standard environment add-on, even without an open file.
- Round only rendered values; keep financial calculations and stored data intact.
  A rounded CSV does not retain cents omitted from its text.

### Distribution and verification

- STANDARD: targeted regressions, full Maven suite and portable Windows x64 ZIP.
  No interactive GUI, Sandbox, installer or separate upstream-master build.
- Preserve the bundled Java runtime, previous release artifacts and tags.

## kibkib-v0.90.0-r5

### Functional patches

- **Last purchase columns** (`last-purchase-columns`): optional last buy date,
  execution price and percentage quote change, under Last Purchase in Statement
  of Assets, Performance → Securities and All Securities. No additions to
  Securities Accounts. Preserve lazy history lookup and per-security price
  caching, including when columns are hidden.
  [Details](distribution/patches/last-purchase-columns.md).
  Author: kibkib, with AI assistance. No upstream PR submitted.
- Keep all three existing functional patches. The user manually verified r4
  and confirmed the Trades patch after its STANDARD qualification.

### Distribution and verification

- STANDARD qualification: targeted regressions, complete Maven suite and a
  portable Windows x64 ZIP. No interactive GUI, Sandbox or installer testing.
- Preserve the bundled Java runtime and XML/settings compatibility. Keep the
  registry-generated English documentation and immutable earlier releases.

## kibkib-v0.90.0-r4

### Functional patches

- **Trades shared period and totals** (`trades-shared-period`): reuse the
  Performance reporting period, include trades by start date rather than
  end date, retain portfolio/open/closed filters, and show totals for the
  selected trades with separate currencies. Existing FIFO/MA calculations
  and serialization remain intact. [Details](distribution/patches/trades-shared-period.md).
  Author: kibkib, with AI assistance. No original PR URL; no upstream PR submitted.

### Distribution and verification

- Introduce STANDARD qualification (full Maven tests and portable Windows
  x64 ZIP) alongside the existing FULL installer/Sandbox qualification.
- 5,616 test cases, no failures or errors, one existing upstream skip.
  No interactive GUI or installer qualification for r4; bundled JRE unchanged.
- Retain both previous functional patches.

## kibkib-v0.90.0-r3

### Functional patches

- **Calculation Items labels** (`calculation-items-labels`): clearer tab name
  and separate initial/final valuation labels in English and Czech. Existing
  Transactions and Quotation keys remain unchanged in other views.
  [Details](distribution/patches/calculation-items-labels.md).
  Author: kibkib, with AI assistance. No original PR URL; no upstream PR submitted.

### Bug fixes

- Refresh a window title restored from an older Eclipse workspace using
  `name.kibkib.portfolio.release`, matching Welcome and About. Upgrades no
  longer retain an r1 title while running a newer revision; no workspace
  deletion is required. This is a distribution fix, not a functional PP patch.

### Distribution and verification

- FULL qualification: 5,610 cases, no failures/errors, one upstream skip;
  39 isolated checks, English/Czech GUI, and retained-workspace upgrade checks.
- Windows x64 ZIP and installer include the unchanged Java runtime.

## kibkib-v0.90.0-r2

### Bug fixes / functional patches

- **Security performance period refresh** (`security-performance-info-period`):
  refresh lower-pane calculation details when the reporting period changes
  while the selected security stays the same.
  [Details](distribution/patches/security-performance-info-period.md).
  Author: kibkib, with AI assistance. No original PR URL; no upstream PR submitted.

### Distribution and verification

- FULL qualification: 5,602 cases, no failures/errors, one upstream skip;
  nine new regressions and 39 isolated checks, including an r1/r2 GUI comparison.
- Windows x64 ZIP and installer. Known issue: an existing workspace can
  retain the r1 window title; corrected in r3.

## kibkib-v0.90.0-r1

### Distribution changes

- Establish Portfolio Performance Custom as a separate application based on
  unmodified stable PP 0.90.0, with independent installation/workspace identity,
  shortcuts and uninstall registration. Preserve official file associations.
- Disable official in-app updates while leaving room for a future Custom
  updater. Keep portfolio XML/settings compatible and retain the bundled JRE.
- Establish pinned patch integration, build/test gates and protected last-good
  outputs. Produce and isolate-test Windows x64 ZIP and installer artifacts.
- No functional patches are enabled in r1.
