# Transaction value in report currency

Enable the optional Amount column with the currency shown in parentheses using
the usual table column menu. It follows the client's base currency selected
in Statement of Assets. PP stores the column visibility, width and sort order
as usual. The currency itself uses the existing client setting.

The shared transaction viewer covers All Transactions, the details for
securities and portfolios, Statement of Assets, trades and other reports which
embed the Transactions pane. Account transactions, Payments transactions,
Performance earnings/taxes/fees and Securities Performance calculation details
use the same optional column implementation. The amount follows the original
table's gross, net or signed account amount. Securities Performance shows real
transaction amounts, including dividends, and leaves synthetic valuation rows
blank. The standard historical converter handles missing rates and user rates.

## Trades in the security currency

In the Trades report, enable **Entry value (security currency)**,
**Exit value (security currency)**, **Return excl. FX**, and **IRR excl. FX**
from the column menu. Amounts show the security's currency code and follow
the configured money precision. The four results are independent of the
portfolio's selected report currency. Existing entry and exit column
preferences apply to the renamed optional columns.

The original trade calculation supplies the amounts and percentages. Each
trade retains the transaction allocations determined by the selected trade
grouping, including purchases from multiple dates and partial sales.
Net values and IRR include fees and taxes. When a transaction settles in a
different currency, the security-currency calculation uses PP's existing
transaction exchange-rate rules. An open trade is marked to its current
quote in the security currency.

A category row or report total with one security currency uses the existing
weighted aggregation. Return is calculated from aggregate net profit or loss
and entry value. IRR combines the dated cash flows in that currency.
In a mixed-currency summary, the two amount cells are blank. Return and IRR
translate security-currency amounts and cash flows at fixed rates from the
latest closing or valuation date in the summary. The alphabetically first
security currency acts as the shared reference currency. This keeps the
relative weights independent of the report currency and excludes FX movements
during the trades. IRR is annualized, so a large gain over a short period can
produce a much larger percentage than the trade's return.

## Screenshots

![Security transactions with the optional Amount (EUR) column selected next to the original USD Amount](../screenshots/transaction-value-currency.png)

*The optional Amount (EUR) column displays the historical conversion of the USD purchase and follows the report currency.*

![Trades column menu highlighting buy and sell FX rates, prices, fees and IRR excluding FX](../screenshots/trades-execution-columns.png)

*Enable the buy and sell execution columns from the Trades column menu. IRR excluding FX is available under IRR.*

## Regression plan

- Check the historical rates on distinct dates, same-currency amounts, debit
  signs, missing transaction rows, dynamic base currency and configuration ID.
- Exercise the actual numeric comparator and standard CSV exporter, custom
  exchange-rate securities and standard missing-rate fallback.
- Compare all four optional trade columns in CZK, EUR, and USD reporting
  currencies. Check multiple purchases, partial sales, fees, taxes, and open
  position valuation against the original trade calculation in the security
  currency.
- Check stored settlement rates against historical rates and verify weighted
  same-currency amounts, aggregate return and dated-cash-flow IRR. Check
  that mixed-currency category and total rows retain the two return metrics
  across report currencies and leave the amount cells blank.
- Run the existing Trades table and Custom currency-column regressions.
- Manually enable the column in each supported table, change the base currency,
  sort ascending and descending, export CSV, reopen the table and restore the
  original column configuration. Confirm the standard Amount is unchanged.
- Check closed and open trades with the four optional columns and the original
  PP columns displayed side by side. Switch reporting currencies, change
  taxonomy grouping, sort, export CSV and reopen the saved column layout.

## Trade execution columns

The **Trades** report offers six optional columns for actual purchases and sales:

- **Buy FX rate** and **Sell FX rate** show the factor used to convert the transaction amount into the portfolio currency selected in **Statement of Assets**. The currency pair is displayed with the factor. If the transaction is already in the portfolio currency, the factor is one. When executions use different rates or currency pairs, the cell indicates multiple rates and the tooltip lists the dated rates.
- **Buy price per share** and **Sell price per share** divide gross execution value in the security currency by the number of shares on that side. Multiple executions are weighted by shares.
- **Buy fees** and **Sell fees** show the transaction fee amounts in the security currency, excluding taxes. A recorded native fee amount is used where available.

Category and overall total rows leave all six columns blank. An unexecuted side is blank. The sale columns of an open long trade therefore do not show a market value. The holding-period total is an average of distinct trades, with taxonomy category rows weighted by assignment. The new columns do not change it.

For manual verification, use a trade with purchases at different prices and FX rates, a sale with a fee and a tax, and an open trade. Change the Statement of Assets currency and confirm that the FX columns follow the new portfolio currency while prices and fees stay in the security currency. Compare the rate with the historical series for a foreign-currency transaction and with the recorded factor for a transaction that uses one. Check that grouped and ungrouped summary rows leave the new columns blank.
