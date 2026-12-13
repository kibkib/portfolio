# Portfolio Performance Custom

Portfolio Performance Custom is an independently maintained edition of
[Portfolio Performance](https://github.com/portfolio-performance/portfolio).
It adds reporting improvements and display options to the official portfolio tracker. This branch documents **{{release}}**, based
on official Portfolio Performance **{{upstream}}**.

## Key features and benefits

- Add a note to a saved reporting period. The note travels with the portfolio.
- Review a security’s performance and the trades that started in the same reporting period.
- See how far a security’s quote has moved since your latest purchase.
- Mark the latest available quote across the selected period in a security chart. The final chart point uses the same quote as the Quote column for that date.
- Compare security prices in a common currency and see the original quote in the chart tooltip.
- Restore a dashboard widget’s default title. Chart widget titles show a separate period when it differs from the dashboard period.
- Choose how many decimal places monetary reports display.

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

![Drawdown charts with colored intervals and the Highlight drawdown periods and Show since last peak menu options](distribution/screenshots/drawdown-chart-highlights.png)

*[Drawdown chart highlights](distribution/patches/drawdown-chart-highlights.md) show decline, drawdown and recovery intervals and can focus the chart on the last performance peak.*

<br>

![Reporting period dialog with the optional Note field highlighted](distribution/screenshots/interval-note-new.png)

*[Reporting period notes](distribution/patches/reporting-period-notes.md). Enter an optional note below the date settings when creating a period.*

<br>

![Statement of Assets with Last Purchase Date, Last Purchase Price and Change Since Last Purchase highlighted](distribution/screenshots/last-purchase-columns.png)

*[Last purchase columns](distribution/patches/last-purchase-columns.md) show when you last bought a security, what you paid per share and how far the quote has moved since then.*

<br>

![Trades report with the reporting period highlighted, trade start dates and grouped totals](distribution/screenshots/trades-report.png)

*[Trades shared period and totals](distribution/patches/trades-shared-period.md) help you review trades that started in the same period as your other Performance reports and see totals for the filtered trades.*

<br>

![Formatting settings showing zero decimal places for monetary values](distribution/screenshots/money-display-settings.png)

*[Money display precision](distribution/patches/money-display-precision.md) lets you choose how many decimals monetary reports show, so you can scan amounts in whole currency units while keeping cents in your portfolio.*

<br>

![Amazon chart in EUR with a tooltip showing the original USD quote under the converted quote](distribution/screenshots/chart-currency-quote.png)

*[Security chart currency](distribution/patches/security-chart-currency.md) shows the original quote alongside the converted quote.*

<br>

![Amazon price chart with the Latest quote line and its Markings menu option highlighted](distribution/screenshots/latest-quote-line.png)

*[Latest quote line](distribution/patches/latest-quote-line.md) marks the latest available quote on the security chart.*

See the [screenshot gallery](distribution/screenshots/README.md) for more examples.

## Installation and compatibility

See the [0.91.0 upgrade and compatibility review](distribution/UPSTREAM-0.91.0.md).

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

The release notes report the full automated suite and the checks performed on each package.

## Project and license

Custom is maintained by **kibkib**. Its original patches were authored by kibkib
with AI assistance. The [original project](https://github.com/portfolio-performance/portfolio)
is developed by Andreas Buchen and the Portfolio Performance contributors.
This distribution retains the [Eclipse Public License v1.0](LICENSE).
Bundled third-party components keep their own notices and licenses.
