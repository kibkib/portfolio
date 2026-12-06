# Currency performance dashboard widgets

Performance includes five optional indicators: **Net Performance excl. FX**, TTWROR excl. FX, **Currency-neutral IRR**, Currency effect (abs.) and Currency effect (pp). Choose the usual data series and reporting period. Select a securities account, its reference cash account, or an existing grouped-account filter using PP's data-series selector. Absolute values follow the same selected-series net delta methodology as the standard reporting-period net performance indicator (`DELTA`), including realized gains during the entire period. The indicators use the normal reporting period configuration and notes.


**Currency-neutral IRR** has the standard IRR widget's series, reporting period, label and color settings. It uses the security's native cash flows for a selected holding and the native quote history for a benchmark. Portfolios and other grouped selections use dated, normalized flows and period-end rates. Compare it with the Statement of Assets column over the same period and filter.

## Screenshots

![Four currency performance indicators for the entire portfolio and their entries in the New Widget Performance menu](../screenshots/currency-performance-widgets.png)

*The r3 screenshot shows the previous label for Net Performance excl. FX. Add each indicator from New Widget → Performance. Select the data series and reporting period independently for each widget.*

## Verification

Manually verified in `0.91.0-r3-dev20`. Targeted tests compare the standard reporting-period net performance indicator (`DELTA`) and its neutral counterpart for a securities account and a securities account with its reference cash account.

## Regression plan

- Compare the neutral and effect endpoint with the corresponding chart series at matching settings.
- Compare the standard absolute result with the standard reporting-period net performance indicator for a portfolio and a portfolio including its cash account; verify the internal currency transfer reconciliation and explicit fees.
- Verify each widget can use different periods, standard period notes, and independent standard data-series selection.
