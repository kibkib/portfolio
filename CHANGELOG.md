# Portfolio Performance Custom changelog

Custom revisions are based on official Portfolio Performance 0.90.0. Tags
identify immutable source versions; asset availability and qualification
scope are recorded separately. No upstream PR has been submitted for the
three functional patches. Their author is **kibkib, with AI assistance**,
confirmed by the user. No original PR URLs exist in the supplied records.
Add verified author names and original PR links when importing external patches.

## Unreleased documentation maintenance

### Distribution and documentation

- Introduce the Custom README, registry-generated active-patch table and
  release history. Publish complete English patch documentation without
  duplicate Czech copies. Establish English public documentation, code
  comments, commit messages and PR descriptions; internal STAGE reports
  and operational documentation remain Czech.
- Documentation-only maintenance after r4 does not rebuild or requalify
  the application and does not change existing release tags or artifacts.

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
