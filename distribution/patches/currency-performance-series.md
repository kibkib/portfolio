# Shared currency performance series

The existing standard performance index supplies the actual return and the existing reconciled closing-rate index supplies the corresponding currency-neutral return. Both use the same selected data series and its filtered client, including standard tax treatment and realized gains on securities sold during the period. The chart and widget use the standard `PerformanceIndex.calculateDelta()` for both indexes. For each date it subtracts invested capital for the reporting period from the current valuation. The neutral result is labelled **Net Performance excl. FX** (**Čisté zhodnocení bez vlivu měny** in Czech). All points use closing rates for the effective reporting period end. The existing reconciliation of internal currency transfers retains explicit costs. The Statement of Assets currency columns use the established security-record methodology for individual securities.


Currency-neutral IRR uses the same fixed closing rates and transfer reconciliation. For portfolios and classifications it feeds PP's existing IRR solver with dated, normalized flows and endpoint valuations. The dashboard data-series cache stores that period's result. The annualized IRR is independent of the selected report currency.

## Verification

The shared calculation was manually approved together with the four indicators and chart series in `0.91.0-r3-dev20`. All 46 selected regressions passed across the candidate and its test-fixture predecessor with identical production code.

## Regression plan

- Compare standard and neutral absolute and percentage returns for a selected portfolio, an individual security and a portfolio with its reference account. Verify standard tax treatment and gains on sold securities.
- Verify neutral absolute and percentage returns for an internal currency transfer, with explicit fees retained.
- Verify standard minus neutral equals the currency effect, historical closing-rate valuation, and matching daily values and endpoints.
