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

Trades also offer optional entry and exit value columns in base currency. Each
allocated transaction is converted individually using PP's trade conversion
rules. Open trade exit value is a market valuation as of today. Taxonomy rows
use the existing trade weights and total rows aggregate the converted trades.
Existing transaction, cost and performance calculations are unchanged.

## Screenshots

![Security transactions with the optional Amount (EUR) column selected next to the original USD Amount](../screenshots/transaction-value-currency.png)

*The optional Amount (EUR) column displays the historical conversion of the USD purchase and follows the report currency.*

## Regression plan

- Check the historical rates on distinct dates, same-currency amounts, debit
  signs, missing transaction rows, dynamic base currency and configuration ID.
- Exercise the actual numeric comparator and standard CSV exporter, custom
  exchange-rate securities and standard missing-rate fallback.
- Check trade entry/exit values with several transaction dates and preservation
  of the original trade values.
- Run the existing Trades table and Custom currency-column regressions.
- Manually enable the column in each supported table, change the base currency,
  sort ascending and descending, export CSV, reopen the table and restore the
  original column configuration. Confirm the standard Amount is unchanged.
- Check the trade table in both base and security currency modes, with closed
  and open trades and taxonomy groupings. Confirm original costs and returns.
