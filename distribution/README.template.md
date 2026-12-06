# Portfolio Performance Custom

Portfolio Performance Custom is an independently maintained edition of
[Portfolio Performance](https://github.com/portfolio-performance/portfolio).
It adds reporting improvements, display options and updated Czech translations
to the official portfolio tracker. This branch documents **{{release}}**, based
on official Portfolio Performance **{{upstream}}**.

## Key features and benefits

- Review a security’s performance and the trades that started in the same reporting period.
- See how far a security’s quote has moved since your latest purchase.
- Compare security prices in a common currency and see the original quote in the chart tooltip.
- Choose how many decimal places monetary reports display and restore a dashboard widget’s default title.

## Download

[Download the latest release](https://github.com/kibkib/portfolio/releases/latest).
Choose the **Windows x64 portable ZIP**, **Windows x64 EXE installer** or
**Linux GTK x64 tar.gz**. Each package includes Java. The release page lists
checksums, platform verification and any known limitations.

## Active functional patches

This table is generated from the [patch registry](patches.yml). **Last updated**
records the most recent functional change to each patch.

| Patch | Type | Purpose and practical benefit | First included | Last updated |
|---|---|---|---|---|
{{patch_table}}

## Screenshots

![Statement of Assets with Last Purchase Date, Last Purchase Price and Change Since Last Purchase highlighted](distribution/screenshots/last-purchase-columns.png)

*[Last purchase columns](distribution/patches/last-purchase-columns.md) show when you last bought a security, what you paid per share and how far the quote has moved since then.*

![Trades report with the reporting period highlighted, trade start dates and grouped totals](distribution/screenshots/trades-report.png)

*[Trades shared period and totals](distribution/patches/trades-shared-period.md) help you review trades that started in the same period as your other Performance reports and see totals for the filtered trades.*

![Formatting settings showing zero decimal places for monetary values](distribution/screenshots/money-display-settings.png)

*[Money display precision](distribution/patches/money-display-precision.md) lets you choose how many decimals monetary reports show, so you can scan amounts in whole currency units while keeping cents in your portfolio.*

![Amazon chart in EUR with a tooltip showing the original USD quote under the converted quote](distribution/screenshots/chart-currency-quote.png)

*[Security chart currency](distribution/patches/security-chart-currency.md) shows the original quote alongside the converted quote.*

See the [screenshot gallery](distribution/screenshots/README.md) for more examples.

## Installation and compatibility

- **Windows:** Extract the ZIP and open the Custom launcher, or run the EXE
  installer. The installer uses a separate directory, shortcuts and uninstall
  registration. Custom does not automatically take over file associations.
- **Linux:** Extract the tar.gz and run the included launcher from the extracted
  directory. See the [Linux first-run guide](distribution/LINUX-VALIDATION.md).
- **Using both editions:** Official and Custom installations can coexist.
  Custom uses a separate workspace for application preferences and recent files.
  Its release appears in the window title, Welcome and About.
- **Portfolio files:** Custom uses the existing Portfolio Performance XML and
  settings formats. A user opened and saved one XML file from official PP in
  r9 without edits and confirmed it was byte for byte identical. That check
  covers one file and the official-to-Custom direction. Try Custom with a copy
  of your portfolio first.
- **Updates:** The official in-app updater is disabled in Custom. Download new
  Custom versions manually from the release page.

## Release history and documentation

See the [CHANGELOG](CHANGELOG.md) for what changed in each release and the
[official manual](https://help.portfolio-performance.info/en/) for help using
Portfolio Performance. Individual patch pages document examples, limitations,
tests and credits. The release notes record the checks for each published build.
See [manual GitHub Actions builds](distribution/CI-BUILDS.md) for build artifacts
and qualification scope.

{{qualification}}

The r14 release uses the verified STANDARD Maven build and adds local Windows
installer and Linux archive packaging. The maintainer verified the Windows ZIP
interactively. The Windows Sandbox was skipped, and Linux was inspected
statically. See the [r14 release notes](https://github.com/kibkib/portfolio/releases/tag/kibkib-v0.90.0-r14).

## Project and license

Custom is maintained by **kibkib**. Its original patches were authored by kibkib
with AI assistance, and its Czech translation update comes from POEditor
contributors. The [original project](https://github.com/portfolio-performance/portfolio)
is developed by Andreas Buchen and the Portfolio Performance contributors.
This distribution retains the [Eclipse Public License v1.0](LICENSE).
Bundled third-party components keep their own notices and licenses.
