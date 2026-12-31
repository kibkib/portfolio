# Trades: shared reporting period and filtered totals

## Overview

**Type:** Enhancement

The Trades report shares the Performance reporting period and shows totals for the trades currently listed.

## Problem in original Portfolio Performance

Trades did not follow the same period selector as the other Performance reports, making it harder to review a specific period across views.

## What this patch changes

The period selects trades by start date by default. End-date mode selects closed trades by their closing date. Portfolio, open/closed, profit/loss and text filters still apply. Ungrouped totals are shown separately by currency.

## How to use

Select a trade to view the instrument in the **Transactions** or **Trades** tab of the information pane.

Open **Performance → Trades** and choose a period. In the funnel menu under **Filter period by**, choose **Trade start date** or **Trade end date**. The report remembers your choice. Hover over the reporting period to see the filter mode, the interval and any saved period note. Show the top or bottom total rows to review the selected trades.

## Holding period filter

In the funnel menu, enable **Only holding period < 1,097 days** to keep trades whose displayed holding period is strictly shorter than the threshold. Use **Change holding period threshold** in the same menu to set a different whole number of days. The report remembers both the threshold and whether the filter is enabled. The filter starts off.

The value is the one shown in the holding period column. For open trades it uses the holding duration through today. The filter combines with the other filters, and totals use the remaining rows.

Hover over the holding period filter to see the settlement-date note and the suggested seven-day review window on either side of the threshold.

## FIFO loss filter

In the column menu, choose **Show each acquisition as a separate trade**.
Then enable **Only loss-making trades under FIFO** in the funnel menu.
For each security and portfolio, the filter shows the consecutive remaining
long lots at a loss, starting with the oldest. The first profitable or
break-even lot blocks all later lots.

The filter reconstructs transferred lots from the full transaction history.
Portfolio selection restricts which portfolios are shown. The reporting
period, holding period and search are applied after identifying each first
lot, so they cannot make a newer lot eligible by hiding an earlier one.
The filter is unavailable for combined or preselected trades.

For manual verification, use a profitable first lot followed by a loss and
check that neither appears. After recording a partial sale, the remaining
first lot should still block the loss. After selling the rest of the first
lot, the newer loss should appear. Add two consecutive loss-making lots at
the front and check that both appear. Put a profitable or break-even lot
before a later loss and verify that the later loss stays hidden. Also verify
an internal transfer and a reporting period that hides the blocking lot.

## Practical example

For a 2024 report, a trade opened in 2024 and closed in 2025 is included. In end-date mode, a trade opened in 2023 and closed in 2024 is included, while a trade that closes in 2025 is outside the period. Selecting **Only open trades** in end-date mode gives an empty list.

## Limitations and important notes

Combined trades are selected by their first start date. Open trades are not revalued at the historical period end. A dashboard drill-down keeps its existing selection.

## Version history

First included in [Custom 0.90.0-r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r4). End-date filtering and the tooltip update are part of Custom 0.91.0-r4.

## Screenshots

![Trades report with the reporting period highlighted, start dates, open and closed trades, and Cash and Equity group totals](../screenshots/trades-report.png)

*The Trades report shows trades that started in the selected Performance period. This example includes open and closed trades, with totals grouped by category.*

![Trades filter menu with FIFO losses, maximum holding period and trade date mode highlighted](../screenshots/trades-filters.png)

*The funnel menu contains the FIFO loss filter, the holding period limit and the start or end date rule.*

## Technical details

Introduced in **kibkib-v0.90.0-r4**. This independent patch starts at PP 0.90.0.
The supplied implementation was adapted only for blank context lines; the
filter stream was extracted unchanged into a package-private method for
targeted automated regressions.

## Implementation and benefit

`ReportingPeriodDropDown` uses the existing `PortfolioPart.getSelectedPeriod`,
sharing the period used by the Performance section. Complete trades for the
filtered portfolio are collected first, then selected by `Trade.getStart()`
or `Trade.getEnd()`, according to the saved report preference. The trade-mode
hint is combined with the standard reporting-period tooltip when the toolbar
is created or the period, period note or filter mode changes.
FIFO/MA matching and transaction history are not truncated. Existing
open/closed, profit/loss and text filters remain available in the regular
report. While the dashboard's fixed selection is active, report filters
are suspended and their saved values are retained. The search field can
still refine the widget's trade list.

Totals use the filtered trades. Without taxonomy grouping, separate totals
are created for each entry-value currency. `TradeTotals` exposes the existing
calculation through a new constructor. Percentage totals are blank when the
entry-value denominator is zero. The data model, XML/settings serialization
and `Trade`/`TradeCategory` formulas are unchanged.

## Verification

`TradesReportingPeriodTest` covers the `(start,end]` interval
boundaries, start versus end dates, open/closed and profitable/loss-making
trades, drill-down bypass, totals for the selected period, preserved row
identity, currency separation, empty results and hidden total rows. It also
checks the end-date boundaries, date and search filter combinations, saved mode
retrieval and tooltip creation and refresh. The full
Maven suite also preserves existing trade-matching tests and both previous
functional patches' regressions.

For manual verification, use a test copy: choose a Performance period, switch
to Trades and confirm the same period. Compare trades that start or close
on either side of the boundaries in both date modes. Change periods and
portfolio, status and text filters, then compare the totals with the visible rows.
Hover over the period on first opening Trades, after changing the period,
mode or note, and after returning from another report. Restart PP and verify
that the chosen date mode is restored. Check holding periods at 1,096, 1,097 and
1,098 days with the default threshold. Change the threshold and check that
the filter combines with status selection and that totals recalculate.

## Provenance and limitations

Supplied by kibkib as `PP-trade-shared-period-and-totals-024294dd4.patch`.
Author: kibkib, with AI assistance (confirmed by the user). No original PR
URL was provided and no upstream PR is claimed. Exact pins and STANDARD results are in the infrastructure branch's
`distribution/STAGE5.cs.md`.

In start-date mode, a combined trade is selected by its first start date. To evaluate purchases in the period, select individual
FIFO lots and the portfolio base currency. Combined trades may include
purchases outside the period or omit purchases inside it. Open trades are
not automatically valued at the historical period end. The tooltip is
English/Czech; other languages use English fallback. R4 received STANDARD
automated qualification, not interactive GUI or installer qualification.
