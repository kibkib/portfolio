# Percentage totals in Statement of Assets

**Enhancement** for the main Statement of Assets report.

Enable **Capital Gains % (FIFO)**, **Capital Gains % (Moving Average)** or **Absolute Performance %** from the column menu. The existing columns now also show totals for the report and its visible classification groups, including unassigned holdings. Both total rows show the same values. Each column uses its own selected reporting period.

Each total divides the sum of monetary gains or performance by the sum of the corresponding bases. Capital gains use the same purchase values as the individual percentages, including embedded fees and taxes. Absolute performance uses opening valuation plus buys and inbound deliveries as its base. The report uses the current holdings in its snapshot, so securities already fully sold by the snapshot date are outside these totals.

For example, combining a gain of 20 on a basis of 100 with a loss of 30 on a basis of 300 gives −10 / 400 = −2.50%. Taxonomy groups use the same allocation weights and currency rounding as their monetary totals. The report total counts each holding once, so changing grouping level or collapsing a group leaves the report percentage the same. Cash does not contribute to these percentages. A zero denominator leaves the cell blank.

The existing display format, coloring and CSV export apply to the new totals. Other views that share the Statement of Assets table retain their existing display.

The patch builds on [Taxonomy grouping level](taxonomy-grouping-level.md), which supplies the weighted holdings used by the totals.

## Screenshots

![Statement of Assets with Capital Gains Moving Average and Absolute Performance percentages on total and classification rows](../screenshots/statement-of-assets-percentage-totals.png)

*The two percentage columns show values for the top and bottom total rows and for classification groups such as Equity.*

## Verification

The regression tests cover unequal FIFO and moving-average bases, weighted groups, unassigned holdings, transaction charges, dividends, currency conversion, sold securities, rounding, cash-only portfolios, zero denominators and refreshed inputs.

## Provenance

Implemented for Portfolio Performance Custom by Codex from kibkib’s approved design. The upstream issue describes the requested totals and the existing denominator used for Absolute Performance. This implementation uses the records already attached to the report's holdings, which keeps the percentages consistent with the monetary columns. [Upstream issue #6035](https://github.com/portfolio-performance/portfolio/issues/6035)
