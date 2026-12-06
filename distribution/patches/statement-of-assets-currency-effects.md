# Currency effects in Statement of Assets

Five optional reporting-period columns compare PP performance with currency-neutral performance. Add each column independently for the reporting periods of interest.

- Abs. Perf. excl. FX calculates the existing absolute return in the security currency and converts it to the report currency at the effective period end.
- TTWROR excl. FX uses the existing native-currency security performance index. Groups and portfolio totals use the existing daily index with closing exchange rates and reconciled monetary flows.
- Currency-neutral IRR returns the security's annualized IRR in its own currency. Groups and totals compute one IRR over the combined dated flows and the opening and closing valuations.
- FX effect (abs.) subtracts the neutral amount from the standard absolute return after the usual aggregation and rounding.
- FX effect (pp) subtracts the neutral TTWROR from the standard TTWROR and expresses the difference in percentage points.

The native calculation starts with PP's opening holdings and uses the recorded gross trade amount, fees and taxes in the security currency where available. With a missing stored foreign amount it uses the standard historical exchange provider. The calculation projects the related transactions into a temporary read-only client and uses the existing security performance record. The original security index's treatment of taxes, dividends and expenses applies.

Group TTWROR uses the existing filtered client scope, with closing rates and reconciliation of the inputs to the unchanged daily index formula. Deliveries use native trade amounts translated at closing rates. Internal trade and currency transfer principal differences are reconciled on the respective day. Explicit charges remain costs. When the transaction contains only the exchanged principal amounts, an implicit spread cannot be distinguished reliably from the exchange-rate difference. Actual portfolio holdings, account balances, historical costs, market valuations and weights are independent of these columns.

Group and total IRR use the standard scope for each row, including cash accounts where the standard indicator includes them. Valuations and normalized flows use one set of exchange rates from the effective end of the selected period. The stable reference currency comes from the scope rather than the report currency. The shared transfer reconciliation removes internal conversion effects and retains explicit charges. Security IRR follows the existing security-record tax treatment.

Absolute sums use existing security-only aggregation, including the Custom weighted grouping and full-security total rules. Group TTWROR uses the standard classification or portfolio scope and preserves existing blank cells. Periods and notes use the normal reporting-period column options.

## Screenshots

![Statement of Assets showing four FX performance columns and the reporting period menu for Abs. Perf. excl. FX](../screenshots/statement-of-assets-currency-effects.png)

*The highlighted USD holding illustrates the comparison of actual and currency-neutral performance. Add the four optional columns using the standard reporting-period menu.*

## Verification

Manually verified in `0.91.0-r3-dev20`. The linked dashboard and chart patches use the standard selected-series methodology and reporting periods. This table continues to calculate absolute returns for the securities represented in the holdings report. See [the shared currency performance calculation](currency-performance-series.md) for the corresponding dashboard and chart metrics.

## Regression plan

- Buy 100 USD for CZK 2,200 and value at USD 120 with a closing exchange rate of 21. Check CZK 320 actual, CZK 420 neutral, CZK -100 currency effect, and 20% neutral TTWROR. Repeat with a different period and verify the opening boundary.
- Verify trades and dividends settled in a third currency, explicit taxes and fees, transfers and normal historical rate fallback. Confirm the original transactions remain intact.
- Compare grouped amounts with each weighted security contribution and with the full-security report total. Verify grouped TTWROR and the original percentage totals for Custom grouping.
- Verify an internal CZK 2,200 to USD 100 transfer at closing rate 21 has zero neutral return from the principal, with an explicit fee retained. Verify the source account amounts remain intact.
- Verify previous standard column calculations, notes and reporting-period options; test the distribution window title using the candidate and final release metadata.

- Check the annualized neutral IRR across CZK, EUR, and USD, and compare the column with the dashboard widget with matching scope and period.
