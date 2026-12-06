# Portfolio Performance Custom

Portfolio Performance Custom is an independently maintained edition of
[Portfolio Performance](https://github.com/portfolio-performance/portfolio).
It adds reporting improvements and display options to the official portfolio tracker. This branch documents **kibkib-v0.91.0-r4**, based
on official Portfolio Performance **0.91.0**.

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
| [Security performance period refresh](distribution/patches/security-performance-info-period.md) | Bug fix | In **Performance → Securities**, changing the reporting period refreshes the details for the selected security. Review what contributed to its performance in the new period without selecting it again. | [0.90.0-r2](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r2) | [0.90.0-r2](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r2) |
| [Calculation Items labels](distribution/patches/calculation-items-labels.md) | Enhancement | In **Performance → Securities**, **Calculation Items** replaces the lower **Transactions** tab and labels opening and closing valuations separately. See which values and transactions went into the calculation. | [0.90.0-r3](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r3) | [0.90.0-r3](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r3) |
| [Trades shared period and totals](distribution/patches/trades-shared-period.md) | Enhancement | Use the shared Performance period to review trades by start or end date, or narrow the results by holding period or FIFO losses. Totals reflect the displayed trades. | [0.90.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r4) | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) |
| [Last purchase columns](distribution/patches/last-purchase-columns.md) | New feature | Enable **Last Purchase** columns in **Statement of Assets**, **Performance → Securities** or **All Securities** to see your latest buy date, execution price and how far the quote has moved since then. | [0.90.0-r5](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r5) | [0.90.0-r5](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r5) |
| [Money display precision](distribution/patches/money-display-precision.md) | New feature | Choose how many decimals monetary amounts display. Optionally keep cents below a threshold in reports and the CSV exports that use display precision. | [0.90.0-r6](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r6) | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) |
| [Reset dashboard widget label](distribution/patches/widget-reset-label.md) | New feature | Preview and restore localized widget titles. Period-dependent widget titles include the reporting period only when it differs from the dashboard period. | [0.90.0-r8](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r8) | [0.91.0-r2](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r2) |
| [Taxonomy grouping level](distribution/patches/taxonomy-grouping-level.md) | Enhancement | Choose how much classification detail to show in **Statement of Assets** and **Performance → Trades**. Each report remembers your choice for each taxonomy. | [0.90.0-r13](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r13) | [0.90.0-r13](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r13) |
| [Percentage totals in Statement of Assets](distribution/patches/statement-of-assets-percentage-totals.md) | Enhancement | See **Capital Gains %** and **Absolute Performance %** for each classification group and for the entire Statement of Assets. | [0.90.0-r13](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r13) | [0.90.0-r13](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r13) |
| [Security chart currency](distribution/patches/security-chart-currency.md) | Enhancement | Choose the chart currency, compare one security in several currencies or several securities in a common currency, and see actual quotes in the tooltip. | [0.90.0-r14](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r14) | [0.91.0-r3](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r3) |
| [Latest quote line](distribution/patches/latest-quote-line.md) | Enhancement | Use the same latest quote as the Quote column and show it as an optional reference line in a security chart. | [0.90.0-r15](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r15) | [0.90.0-r15](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r15) |
| [Reporting period notes](distribution/patches/reporting-period-notes.md) | Enhancement | Add a short note to a saved reporting period to distinguish it in menus and reports. | [0.91.0-r1](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r1) | [0.91.0-r1](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r1) |
| [Drawdown overview](distribution/patches/drawdown-overview-widget.md) | New feature | Compare drawdowns, the performance peak with its actual closing value, and net change in one dashboard widget. | [0.91.0-r2](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r2) | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) |
| [Drawdown chart highlights](distribution/patches/drawdown-chart-highlights.md) | Enhancement | Highlight decline, drawdown and recovery periods and optionally focus the chart on the last performance peak. | [0.91.0-r2](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r2) | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) |
| [Drawdown recovery calculation fix](distribution/patches/drawdown-recovery-fix.md) | Bug fix | Measure recovery from the actual trough when the reporting period ends on a new low. | [0.91.0-r2](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r2) | [0.91.0-r2](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r2) |
| [Chart tooltip bounds fix](distribution/patches/chart-tooltip-bounds-fix.md) | Bug fix | Hide tooltips outside the plot and keep dates within the visible data range. | [0.91.0-r2](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r2) | [0.91.0-r2](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r2) |
| [Currency effects in Statement of Assets](distribution/patches/statement-of-assets-currency-effects.md) | Enhancement | Compare returns including annualized IRR with performance calculated without currency movements. | [0.91.0-r3](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r3) | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) |
| [Search in Statement of Assets](distribution/patches/statement-of-assets-search.md) | Enhancement | Quickly find securities and accounts within the existing report without recalculating report values. | [0.91.0-r3](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r3) | [0.91.0-r3](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r3) |
| [Transaction value in report currency](distribution/patches/transaction-value-currency.md) | Enhancement | Compare historical transactions in the report currency and trade amounts, returns, gross execution prices and fees in the security currency. See the currency conversion factors used by Trades. | [0.91.0-r3](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r3) | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) |
| [Security attributes in Transactions and Trades](distribution/patches/transaction-security-attributes.md) | Enhancement | Show and sort existing investment instrument attributes on transactions and trades. | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) |
| [Shared currency performance series](distribution/patches/currency-performance-series.md) | Enhancement | Share selected-series currency-neutral performance and annualized IRR. | [0.91.0-r3](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r3) | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) |
| [Currency performance dashboard widgets](distribution/patches/currency-performance-widgets.md) | Enhancement | Add five optional performance indicators with standard data-series and period selection. | [0.91.0-r3](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r3) | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) |
| [Currency performance chart series](distribution/patches/currency-performance-charts.md) | Enhancement | Add four optional neutral and currency-effect series to the standard charts. | [0.91.0-r3](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r3) | [0.91.0-r3](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r3) |
| [Fill missing historical quotes](distribution/patches/fill-missing-historical-quotes.md) | Enhancement | Retrieve full provider history and insert missing dates without changing existing quotes. | [0.91.0-r3](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r3) | [0.91.0-r3](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r3) |
| [Assign trading calendars by exchange](distribution/patches/assign-trading-calendar.md) | Enhancement | Assign existing exchange calendars in bulk and expose an optional read-only calendar column. | [0.91.0-r3](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r3) | [0.91.0-r3](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r3) |
| [Currency-neutral drawdowns](distribution/patches/currency-neutral-drawdown-overview.md) | Enhancement | Exclude FX per drawdown overview or chart to compare peaks, losses and time to recovery. | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) |
| [Select a data series for all dashboard widgets](distribution/patches/dashboard-all-widget-data-series.md) | Enhancement | Apply one data series to supported widgets across the current Performance dashboard while keeping their settings and individual controls. | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) |
| [Ignore inactive custom exchange rates](distribution/patches/inactive-exchange-rates.md) | Bug fix | Use one active custom source per currency pair. Resolve conflicts before saving or activating another rate. | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) |
| [Remember the selected investment instrument](distribution/patches/remember-security-selection.md) | Enhancement | Follow the same investment instrument across reports and restore its selection after filtering. | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) |
| [Cash account transaction order](distribution/patches/account-transaction-order.md) | Bug fix | Keep same-day cash transactions and their running balances in consistent order. | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) | [0.91.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.91.0-r4) |

## Screenshots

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
