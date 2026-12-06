# Shared currency performance series

The existing standard performance index supplies the actual return and the existing reconciled closing-rate index supplies the corresponding currency-neutral return. Both use the same selected data series and its filtered client, including standard tax treatment and realized gains on securities sold during the period. Absolute values use the standard net delta calculation for both indexes. All points use closing rates for the effective reporting period end. The existing reconciliation of internal currency transfers retains explicit costs. The four Statement of Assets currency columns keep their established security-record methodology.

## Verification

The shared calculation was manually approved together with the four indicators and chart series in `0.91.0-r3-dev20`. All 46 selected regressions passed across the candidate and its test-fixture predecessor with identical production code.

## Regression plan

- Compare standard and neutral absolute and percentage returns for a selected portfolio, an individual security and a portfolio with its reference account. Verify standard tax treatment and gains on sold securities.
- Verify neutral absolute and percentage returns for an internal currency transfer, with explicit fees retained.
- Verify standard minus neutral equals the currency effect, historical closing-rate valuation, and matching daily values and endpoints.
