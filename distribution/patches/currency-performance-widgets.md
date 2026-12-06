# Currency performance dashboard widgets

Four optional indicators are available in Performance: Abs. Perf. excl. FX, TTWROR excl. FX, Currency effect (abs.) and Currency effect (pp). Choose the usual data series and reporting period. Select a securities account, its reference cash account, or an existing grouped-account filter using PP's data-series selector. Absolute values follow the same selected-series net delta methodology as the standard Net Value Increase indicator, including realized gains during the entire period. The indicators use the normal reporting period configuration and notes.

## Screenshots

![Four currency performance indicators for the entire portfolio and their entries in the New Widget Performance menu](../screenshots/currency-performance-widgets.png)

*Add each indicator from New Widget → Performance. Select the data series and reporting period independently for each widget.*

## Verification

Manually verified in `0.91.0-r3-dev20`. Targeted tests compare the standard Net Value Increase indicator and its neutral counterpart for a securities account and a securities account with its reference cash account.

## Regression plan

- Compare the neutral and effect endpoint with the corresponding chart series at matching settings.
- Compare the standard absolute result with Net Value Increase for a portfolio and a portfolio including its cash account; verify the internal currency transfer reconciliation and explicit fees.
- Verify each widget can use different periods, standard period notes, and independent standard data-series selection.
