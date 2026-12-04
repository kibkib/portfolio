# Trades: shared reporting period and filtered totals

## Overview

**Type:** Enhancement

The Trades report shares the Performance reporting period and shows totals for the trades currently listed.

## Problem in original Portfolio Performance

Trades did not follow the same period selector as the other Performance reports, making it harder to review a specific period across views.

## What this patch changes

The period selects trades by start date. Portfolio, open/closed, profit/loss and text filters still apply. Ungrouped totals are shown separately by currency.

## How to use

Open **Performance → Trades**, choose a period and apply the filters you need. Show the top or bottom total rows to review the selected trades.

## Practical example

For a 2024 report, a trade opened in 2024 and closed in 2025 is included. A trade opened in 2023 and closed in 2024 falls outside the period.

## Limitations and important notes

Combined trades are selected by their first start date. Open trades are not revalued at the historical period end. A dashboard drill-down keeps its existing selection.

## Version history

First included and last updated in [r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r4).

## Screenshots

![Trades report with the reporting period highlighted, start dates, open and closed trades, and Cash and Equity group totals](../screenshots/trades-report.png)

*The Trades report shows trades that started in the selected Performance period. This example includes open and closed trades, with totals grouped by category.*

## Technical details

Introduced in **kibkib-v0.90.0-r4**. This independent patch starts at PP 0.90.0.
The supplied implementation was adapted only for blank context lines; the
filter stream was extracted unchanged into a package-private method for
targeted automated regressions.

## Implementation and benefit

`ReportingPeriodDropDown` uses the existing `PortfolioPart.getSelectedPeriod`,
sharing the period used by the Performance section. Complete trades for the
filtered portfolio are collected first, then selected by `Trade.getStart()`.
FIFO/MA matching and transaction history are not truncated. Existing
open/closed, profit/loss and text filters remain active. Dashboard drill-down
keeps its explicitly selected trades without applying another period filter.

Totals use the filtered trades. Without taxonomy grouping, separate totals
are created for each entry-value currency. `TradeTotals` exposes the existing
calculation through a new constructor. Percentage totals are blank when the
entry-value denominator is zero. The data model, XML/settings serialization
and `Trade`/`TradeCategory` formulas are unchanged.

## Verification

Six `TradesReportingPeriodTest` cases cover the `(start,end]` interval
boundaries, start versus end dates, open/closed and profitable/loss-making
trades, drill-down bypass, totals for the selected period, preserved row
identity, currency separation, empty results and hidden total rows. The full
Maven suite also preserves existing trade-matching tests and both previous
functional patches' regressions.

For manual verification, use a test copy: choose a Performance period, switch
to Trades and confirm the same period; compare a trade started inside and
closed outside with one started outside and closed inside. Only the first
belongs to the selection. Change periods and portfolio/open/closed filters,
compare totals with selected rows, toggle top/bottom totals, and check mixed
currencies and an empty period.

## Provenance and limitations

Supplied by kibkib as `PP-trade-shared-period-and-totals-024294dd4.patch`.
Author: kibkib, with AI assistance (confirmed by the user). No original PR
URL was provided and no upstream PR is claimed. Exact pins and STANDARD results are in the infrastructure branch's
`distribution/STAGE5.cs.md`.

A combined trade is selected by its first start date, not by each purchase
lot or closing date. To evaluate purchases in the period, select individual
FIFO lots and the portfolio base currency. Combined trades may include
purchases outside the period or omit purchases inside it. Open trades are
not automatically valued at the historical period end. The tooltip is
English/Czech; other languages use English fallback. R4 received STANDARD
automated qualification, not interactive GUI or installer qualification.
