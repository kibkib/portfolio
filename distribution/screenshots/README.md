# Screenshot gallery

The images use Portfolio Performance’s Kommer example portfolio. Follow the
patch links for larger context and usage instructions.

| View | Screenshot | What it shows |
|---|---|---|
| Performance → Securities | [Calculation Items](../patches/calculation-items-labels.md#screenshots) | The period selector, the selected security and the Final Valuation row. |
| Performance → Trades | [Shared reporting period](../patches/trades-shared-period.md#screenshots) | The selected period, trade start dates, open and closed trades, and grouped totals. |
| Statement of Assets | [Last Purchase columns](../patches/last-purchase-columns.md#screenshots) | The latest buy date, execution price and quote change. |
| Settings → Formatting and Statement of Assets | [Money display precision](../patches/money-display-precision.md#screenshots) | The monetary-only setting and the effect of showing decimals in the report. |
| Dashboard | [Reset widget label](../patches/widget-reset-label.md#screenshots) | The default title with its selected account and reporting period, and the Reset label action. |
| Statement of Assets | [Grouping level](../patches/taxonomy-grouping-level.md#screenshots) | The submenu for selecting the depth of a taxonomy. |
| Performance → Trades | [Grouping level in Trades](../patches/taxonomy-grouping-level.md#screenshots) | Level 2 of the Asset Allocation taxonomy. |
| Statement of Assets | [Percentage totals](../patches/statement-of-assets-percentage-totals.md#screenshots) | Capital Gains and Absolute Performance percentages in classification groups and report totals. |
| Security charts | [Security chart currency](../patches/security-chart-currency.md#screenshots) | The chart currency menu and the same Amazon quote in EUR and USD. |
| Security charts | [Additional currencies](../patches/security-chart-currency.md#screenshots) | Amazon in its original USD currency, with a normalized EUR curve and the additional-currency menu open. |
| Security charts | [Latest quote line](../patches/latest-quote-line.md#screenshots) | The dashed last-quote reference and its Markings menu option. |
| Reporting period dialogs | [Reporting period notes](../patches/reporting-period-notes.md#screenshots) | The optional Note field and the Edit note action for an existing period. |
| Statement of Assets | [Currency effects](../patches/statement-of-assets-currency-effects.md#screenshots) | The four optional performance columns, their period menu and the highlighted USD holding. |
| Dashboard | [Currency performance widgets](../patches/currency-performance-widgets.md#screenshots) | The four optional performance indicators and their menu entries. |
| Statement of Assets – History | [Currency performance chart series](../patches/currency-performance-charts.md#screenshots) | Neutral absolute performance and absolute currency effect in the data-series picker. |
| Performance Chart | [Currency performance chart series](../patches/currency-performance-charts.md#screenshots) | Neutral TTWROR and currency effect in percentage points in the data-series picker. |
| Statement of Assets | [Search](../patches/statement-of-assets-search.md#screenshots) | A live search for iShares positions within their existing categories. |
| Security transactions | [Transaction value in report currency](../patches/transaction-value-currency.md#screenshots) | The optional Amount (EUR) column beside the original USD transaction amount. |
| Online | [Fill missing historical quotes](../patches/fill-missing-historical-quotes.md#screenshots) | Two menu actions retrieve missing history for all or selected securities. |
| Online and Securities | [Trading calendar assignment](../patches/assign-trading-calendar.md#screenshots) | Bulk command, assignment summary and optional calendar column. |
| Performance → Trades | [Trade filters](../patches/trades-shared-period.md#screenshots) | The funnel menu contains the FIFO loss filter, the holding period limit and the start or end date rule. |
| Performance → Trades | [Trade execution columns](../patches/transaction-value-currency.md#screenshots) | Enable the buy and sell execution columns from the Trades column menu. IRR excluding FX is available under IRR. |
| Dashboard | [Data series for all widgets](../patches/dashboard-all-widget-data-series.md#screenshots) | Open the dashboard tab menu to apply one data series to the supported widgets on the current dashboard. |
| Settings → Formatting and All Transactions | [Small monetary amounts](../patches/money-display-precision.md#screenshots) | With zero standard monetary decimal places, eligible small amounts such as fees still show two decimals. |
| Dashboard | [Drawdown excluding FX](../patches/currency-neutral-drawdown-overview.md#screenshots) | The lower chart excludes currency effects. Both instances use the entire portfolio and the same reporting period. |

For a future update, capture the same security before and after a period change
to illustrate [the panel refresh](../patches/security-performance-info-period.md).

## Adding screenshots

1. Capture the running app with a sample portfolio. Put supplied captures in
   the local workspace's `screenshots/` directory for review.
2. Before adding an image to Git, inspect the entire image at full size for
   account names, holdings, balances, paths and other personal information.
   Use a new capture with synthetic data if any private information appears.
3. Use a short English filename with lowercase letters and hyphens. Prefer PNG
   or lossless WebP. Crop unused space and verify that labels remain readable.
4. Put the reviewed image in this directory on the distribution branch. Add it
   to the README template or the corresponding patch document with a relative
   Markdown image link, descriptive English alt text and a short caption.
   Add links only after the referenced file is in place.
5. Regenerate and verify the README with the documentation-only integration
   workflow. Keep screenshots outside the patch table.
6. Check the local `screenshots/` directory when preparing the publication plan
   and again immediately before publication. Compare new and revised captures
   with the patch documentation and release notes. If the approved content
   changes, update the plan and obtain approval again.
