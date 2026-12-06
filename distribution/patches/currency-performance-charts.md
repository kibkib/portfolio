# Currency performance chart series

Add the optional currency metrics through the standard derived-data series picker. The Performance Chart offers neutral TTWROR and currency effect in percentage points. The Statement of Assets History chart offers **Net Performance excl. FX** and absolute currency effect. Both the standard and neutral series use the reporting-period net delta for the selected data series. Use the same reporting period and selected data series as a dashboard indicator to compare its value with the chart endpoint. Performance aggregation samples the cumulative result at the usual period boundaries. All points use closing rates for the entire displayed period. Standard chart styling, legend, configuration and CSV exports are retained.

## Screenshots

![Statement of Assets History chart with the two optional absolute currency performance series highlighted in the data-series picker](../screenshots/currency-performance-assets-chart.png)

*The r3 screenshot shows the previous label for Net Performance excl. FX. Add this series and absolute currency effect through the derived data-series picker. Select the accounts, securities or classification relevant to the report.*

![Performance Chart displaying neutral TTWROR with its two currency performance choices in the data-series picker](../screenshots/currency-performance-chart.png)

*The cumulative performance chart offers neutral TTWROR and currency effect in percentage points.*

## Verification

Manually verified in `0.91.0-r3-dev20`. Targeted tests compare plotted end values with the shared calculation used by the dashboard indicators.

## Regression plan

- Verify daily points and endpoint, and standard-minus-neutral identities for the selected data series.
- Verify derived data series selection, configuration and CSV exports, including aggregated performance.
- Verify regular chart series and styling are unchanged.
