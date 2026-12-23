# Assign trading calendars by exchange

Run **Online → Assign trading calendars by exchange** to resolve existing calendars for all securities, including retired securities. Yahoo Finance and Yahoo Finance (Adjusted Close) use `exchangeName` from their quote-response metadata. The Portfolio Performance feed uses exact market symbol, configured currency and ISIN in its existing search API. An unsupported provider, missing symbol, unknown exchange, ambiguous match or provider failure leaves the existing calendar intact. A summary displays changed and unchanged assignments and reasons for unsuccessful assignments. The operation never changes quotes.

The optional Calendar column in the Data Quality group displays the existing calendar description, including the inherited default. The column is read-only and sortable. Use the existing security editor to change the calendar. The bulk assignment refreshes data quality and missing trading days.

Mappings use existing PP codes (NYSE includes NASDAQ, Frankfurt and XETRA use Germany, Milan uses the Italian calendar, Santiago uses the Chilean calendar). Provider identifiers are checked against the [Yahoo exchange-code reference](https://github.com/ranaroussi/yfinance/blob/main/yfinance/const.py) and [ISO 10383 MIC directory](https://www.iso20022.org/market-identifier-codes); unknown codes remain unassigned.

## Screenshots

![Online menu with the assign trading calendars by exchange command highlighted](../screenshots/assign-trading-calendar.png)

*Run the bulk calendar assignment from the Online menu.*

![Calendar assignment summary with counts and reasons for instruments left unchanged](../screenshots/assign-trading-calendar-summary.png)

*The summary lists successful assignments and the reason each unresolved instrument was not changed.*

![Optional Calendar column highlighted in the Data quality submenu of the Securities report](../screenshots/trading-calendar-column.png)

*Show inherited or explicit calendars in the sortable, read-only column.*

## Regression plan

- Check both Yahoo quote parsers, configured PP market symbol/currency/ISIN, matching equivalent calendars, unknown and conflicting exchanges, and provider error handling.
- Verify all requested mappings refer to existing PP calendars.
- Verify inherited and explicit column labels and read-only behaviour, sorting, data-quality refresh and hidden default visibility.
- Run the bulk command on mixed providers, retired instruments and existing calendars; compare unchanged historical and latest quotes and inspect the summary.

## Verification

Manually verified in Custom 0.91.0-r3-dev25.
