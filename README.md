# Portfolio Performance Custom

Portfolio Performance Custom is an independently maintained edition of
[Portfolio Performance](https://github.com/portfolio-performance/portfolio).
It adds reporting improvements, display options and updated Czech translations
to the official portfolio tracker. This branch documents **kibkib-v0.90.0-r15**, based
on official Portfolio Performance **0.90.0**.

## Key features and benefits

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
| [Security performance period refresh](distribution/patches/security-performance-info-period.md) | Bug fix | In **Performance → Securities**, changing the reporting period refreshes the details for the selected security. Review what contributed to its performance in the new period without selecting it again. | [r2](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r2) | [r2](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r2) |
| [Calculation Items labels](distribution/patches/calculation-items-labels.md) | Enhancement | In **Performance → Securities**, **Calculation Items** replaces the lower **Transactions** tab and labels opening and closing valuations separately. See which values and transactions went into the calculation. | [r3](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r3) | [r3](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r3) |
| [Trades shared period and totals](distribution/patches/trades-shared-period.md) | Enhancement | **Performance → Trades** uses the same reporting period as the other Performance reports. It selects trades by their start date, keeps your other filters and shows totals by currency in the ungrouped view. | [r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r4) | [r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r4) |
| [Last purchase columns](distribution/patches/last-purchase-columns.md) | New feature | Enable **Last Purchase** columns in **Statement of Assets**, **Performance → Securities** or **All Securities** to see your latest buy date, execution price and how far the quote has moved since then. | [r5](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r5) | [r5](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r5) |
| [Money display precision](distribution/patches/money-display-precision.md) | New feature | In **Preferences → Formatting**, choose 0, 1 or 2 decimal places for monetary amounts. Make reports easier to scan and export the displayed precision to CSV while retaining cents in saved data and editing. | [r6](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r6) | [r6](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r6) |
| [Czech translation update](distribution/patches/czech-translation-update.md) | Localization | The Czech interface includes 759 updated translations from POEditor. Use Czech for updated wording across reports, menus and other parts of the app, with Custom labels preserved. | [r7](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r7) | [r7](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r7) |
| [Reset dashboard widget label](distribution/patches/widget-reset-label.md) | New feature | Preview and restore localized widget titles. Asset and Performance Chart titles include the reporting period when it differs from the dashboard period. | [r8](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r8) | [r15](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r15) |
| [Taxonomy grouping level](distribution/patches/taxonomy-grouping-level.md) | Enhancement | Choose how much classification detail to show in **Statement of Assets** and **Performance → Trades**. Each report remembers your choice for each taxonomy. | [r13](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r13) | [r13](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r13) |
| [Percentage totals in Statement of Assets](distribution/patches/statement-of-assets-percentage-totals.md) | Enhancement | See **Capital Gains %** and **Absolute Performance %** for each classification group and for the entire Statement of Assets. | [r13](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r13) | [r13](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r13) |
| [Security chart currency](distribution/patches/security-chart-currency.md) | Enhancement | Choose the chart currency, compare securities in a common currency, and see the original quote in the tooltip. | [r14](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r14) | [r14](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r14) |
| [Latest quote line](distribution/patches/latest-quote-line.md) | Enhancement | Use the same latest quote as the Quote column and show it as an optional reference line in a security chart. | [r15](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r15) | [r15](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r15) |

## Screenshots

![Statement of Assets with Last Purchase Date, Last Purchase Price and Change Since Last Purchase highlighted](distribution/screenshots/last-purchase-columns.png)

*[Last purchase columns](distribution/patches/last-purchase-columns.md) show when you last bought a security, what you paid per share and how far the quote has moved since then.*

![Trades report with the reporting period highlighted, trade start dates and grouped totals](distribution/screenshots/trades-report.png)

*[Trades shared period and totals](distribution/patches/trades-shared-period.md) help you review trades that started in the same period as your other Performance reports and see totals for the filtered trades.*

![Formatting settings showing zero decimal places for monetary values](distribution/screenshots/money-display-settings.png)

*[Money display precision](distribution/patches/money-display-precision.md) lets you choose how many decimals monetary reports show, so you can scan amounts in whole currency units while keeping cents in your portfolio.*

![Amazon chart in EUR with a tooltip showing the original USD quote under the converted quote](distribution/screenshots/chart-currency-quote.png)

*[Security chart currency](distribution/patches/security-chart-currency.md) shows the original quote alongside the converted quote.*

![Amazon price chart with the Latest quote line and its Markings menu option highlighted](distribution/screenshots/latest-quote-line.png)

*[Latest quote line](distribution/patches/latest-quote-line.md) marks the latest available quote on the security chart.*

![Dashboard menu highlighting the default Max Drawdown Duration title, Brokerage Account, three-year period, and Reset label](distribution/screenshots/widget-reset-label-updated.png)

*[Reset dashboard widget label](distribution/patches/widget-reset-label.md) previews and restores the default title.*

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

The release notes report the full automated suite and the checks performed on each package.

## Project and license

Custom is maintained by **kibkib**. Its original patches were authored by kibkib
with AI assistance, and its Czech translation update comes from POEditor
contributors. The [original project](https://github.com/portfolio-performance/portfolio)
is developed by Andreas Buchen and the Portfolio Performance contributors.
This distribution retains the [Eclipse Public License v1.0](LICENSE).
Bundled third-party components keep their own notices and licenses.
