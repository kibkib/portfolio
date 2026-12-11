# Portfolio Performance Custom changelog

Custom revisions are based on the corresponding official Portfolio Performance release. Tags
identify immutable source versions; asset availability and qualification
scope are recorded separately. No upstream PR has been submitted for the
five functional patches. Their author is **kibkib, with AI assistance**,
confirmed by the user. No original PR URLs exist in the supplied records.
Add verified author names and original PR links when importing external patches.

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
- The updated Czech translations now come from upstream. Four older Yahoo
  exchange labels are obsolete because the corresponding exchanges were removed.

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
- Keep all six other patches, including the Czech translation update.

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
- Keep all six other patches, including the Czech translation update.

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
- Preserve the five earlier functional patches and the Czech translation update.

### Distribution and verification

- STANDARD: seven targeted widget regressions, complete Maven suite and Windows
  x64 portable ZIP. No Sandbox, interactive GUI, installer or Linux qualification.
- Preserve the bundled runtime and data formats. The r7 publication plan is
  revoked; a new publication plan and remaining packages require r8 manual review.

## kibkib-v0.90.0-r7

### Translations

- **Czech translation update** (`czech-translation-update`): import the latest
  supplied POEditor export for the 19 contexts of stable PP 0.90.0. Update 759
  translations; 1,925 are already identical; no skipped or incompatible entries.
  Preserve all five functional patches and all their Custom Czech keys.
- Source: `Portfolio_Performance_Czech_po_update.json`, SHA-256
  `6867df83d10dae24aba16ab9d8f47ddea421fd13469f77b23634ab676a9659a9`.
  Translations: POEditor Czech contributors; individual authors are not included
  in the export, supplied by kibkib. No upstream PR submitted.
- Use PP's official context mapping, technical MessageFormat apostrophe escaping
  and canonical ResourceBundle Editor formatting. Do not edit the language.
  [Implementation and repeatable update procedure](distribution/patches/czech-translation-update.md).

### Integration and verification

- Record an explicit resolution for two adjacent-edit conflicts in the Czech UI
  resource. Preserve Custom keys and import the new POEditor text; unexpected
  conflict inputs still stop integration. The independent feature remains based
  on 0.90.0 and contains Czech properties only.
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
