# Security chart currency

[Česká dokumentace](security-chart-currency.cs.md)

## Overview

**Type:** Enhancement

Choose the historical quote chart currency independently of the reporting currency. When viewing one security, select additional currencies to compare its quote development on the same axis. Both selections are saved with the current portfolio file.

## How to use

1. Select a security and open its **Chart** tab.
2. Open **Configure chart → Chart currency** and select a currency. The menu starts with currencies used in the portfolio, followed by the available currency groups.
3. Select **Security currency** to restore the original currency of the main curve. Select multiple securities to compare their percentage changes in the chosen currency.
4. For one security, open **Chart currency → Additional currencies** and check any desired currencies, including **Security currency**. Each additional curve starts at the main curve's first displayed quote. The selections are saved with the portfolio file. Clear the additional selections to return to a single price curve.

## What changes in the chart

Quotes use the exchange rate for each quote date. Custom exchange-rate series and the built-in providers follow the same selection rules as the Statement of Assets. Moving averages, Bollinger Bands and MACD use the converted quotes. Transaction markers use recorded transaction amounts where applicable. FIFO and moving-average purchase prices follow the same cost calculation as the Statement of Assets for the same date and account filter.

When the chart uses a different currency, the tooltip shows **Quote in original currency** immediately below the converted quote. The original amount is the stored quote for the plotted observation, including its currency and available precision. In a multi-security comparison, each converted instrument shows the percentage change followed by the converted quote with its observation date and the corresponding original quote. Holding **Alt** (or **Option** on macOS) sorts instrument groups while keeping their quotes together.

A price limit follows its value in the chosen currency across the chart dates. The limit stored on the security keeps its original value. Missing or invalid rates are reported in the chart. The affected series or values are omitted. An individual index can still be viewed in points. The existing chart image export includes the display currency.

## Additional currency curves

The main curve remains on the existing price axis. Each supplementary curve shows its relative quote development on that same scale with a distinct color and currency in the legend. For an additional quote `A(t)` and first displayed main quote `M(t0)`, the plotted value is `M(t0) × A(t) / A(t0)`. Changing the displayed period recalculates the shared starting point. Only the main curve carries transactions, moving averages, indicators, cost and limit lines, and the latest quote line.

Each currency's tooltip row shows the actual quote in that currency and the percentage change since the first displayed quote. Converted main quotes retain their original-currency detail. If a valid rate or normalization reference is unavailable, the affected supplementary curve is omitted and the chart reports the reason. A currency selected both as the main and an additional currency appears once. Additional selections are applied only for a single currency-denominated security.

## Screenshots

The screenshots use the bundled Kommer example portfolio.

![Statement of Assets with Amazon selected and the Chart currency submenu open with EUR selected](../screenshots/chart-currency.png)

*The lower chart displays Amazon in EUR while the Statement of Assets is set to USD.*

![Amazon chart tooltip with a converted quote in EUR, the original quote in USD, and a FIFO purchase price in EUR](../screenshots/chart-currency-quote.png)

*The tooltip places the original USD quote immediately below the converted EUR quote for the same observation.*

![Amazon quote chart with the original USD curve, normalized EUR curve, and Additional currencies menu open](../screenshots/chart-additional-currencies.png)

*The main curve remains in USD. The green EUR curve shares the first displayed quote value, and the FIFO purchase price line belongs to the main curve.*

## Comparison example

Select Amazon and a EUR-denominated ETF together, then choose EUR under **Chart currency**. Each series starts at 0% on its first displayed observation and shows the percentage change in EUR. The tooltip keeps each converted series together with its original quote when you hold **Alt**.

## Verification

The additional-currency extension was manually verified and approved in `0.91.0-r3-dev22`. All 44 selected QUICK tests passed, including the saved currency choices, deduplication, chart normalization, actual quote and change in the tooltip, period and currency changes, missing rates, main overlays, multi-security comparison and latest-quote regression.

## Technical details

The chart uses the portfolio's standard exchange-rate factory. A chart-specific converter detects missing rates before plotting and keeps the converted quote precision through the indicator calculations. Portfolio quotes, transactions, and the calculations used by reports retain their existing behavior.

The implementation and its tests are developed independently of distribution identity. The further comparison feature reuses the same historical quote observations, currency provider and chart-series rendering as the existing chart. The UI provides English and Czech labels.

First included in [Portfolio Performance Custom 0.90.0-r14](https://github.com/kibkib/portfolio/releases/tag/kibkib-v0.90.0-r14). Author **kibkib, with AI assistance**. No upstream PR has been submitted.

## Upstream 0.91.0

Keep the upstream first-quote reset and fallback from 443c646116. Port converted and original quote detail rows into the in-place tooltip update from e3e220feef, preserve Alt grouping, and keep transaction overlays on the Custom converter with missing-rate checks. Merge Czech chart resource keys without replacing upstream translations.
