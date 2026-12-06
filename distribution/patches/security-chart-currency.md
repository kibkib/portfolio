# Security chart currency

## Overview

**Type:** Enhancement

Choose a currency for the historical quote chart independently of the reporting currency. The preference applies to the security charts in the current portfolio file.

## How to use

1. Select a security and open its **Chart** tab.
2. Open **Configure chart → Chart currency** and select a currency. The menu starts with currencies used in the portfolio, followed by the available currency groups.
3. Select **Security currency** to restore the original chart. Select multiple securities to compare their percentage changes in the chosen currency.

## What changes in the chart

Quotes use the exchange rate for each quote date. Custom exchange-rate series and the built-in providers follow the same selection rules as the Statement of Assets. Moving averages, Bollinger Bands and MACD use the converted quotes. Transaction markers use recorded transaction amounts where applicable. FIFO and moving-average purchase prices follow the same cost calculation as the Statement of Assets for the same date and account filter.

When the chart uses a different currency, the tooltip shows **Quote in original currency** immediately below the converted quote. The original amount is the stored quote for the plotted observation, including its currency and available precision. In a multi-security comparison, each converted instrument shows the percentage change followed by the converted quote with its observation date and the corresponding original quote. Holding **Alt** (or **Option** on macOS) sorts instrument groups while keeping their quotes together.

A price limit follows its value in the chosen currency across the chart dates. The limit stored on the security keeps its original value. Missing or invalid rates are reported in the chart. The affected series or values are omitted. An individual index can still be viewed in points. The existing chart image export includes the display currency.

## Screenshots

The screenshots use the bundled Kommer example portfolio.

![Statement of Assets with Amazon selected and the Chart currency submenu open with EUR selected](../screenshots/chart-currency.png)

*The lower chart displays Amazon in EUR while the Statement of Assets is set to USD.*

![Amazon chart tooltip with a converted quote in EUR, the original quote in USD, and a FIFO purchase price in EUR](../screenshots/chart-currency-quote.png)

*The tooltip places the original USD quote immediately below the converted EUR quote for the same observation.*

## Comparison example

Select Amazon and a EUR-denominated ETF together, then choose EUR under **Chart currency**. Each series starts at 0% on its first displayed observation and shows the percentage change in EUR. The tooltip keeps each converted series together with its original quote when you hold **Alt**.

## Technical details

The chart uses the portfolio's standard exchange-rate factory. A chart-specific converter detects missing rates before plotting and keeps the converted quote precision through the indicator calculations. Portfolio quotes, transactions, and the calculations used by reports retain their existing behavior.

The implementation and its tests are developed independently of distribution identity. The UI provides English and Czech labels.

First included in [Portfolio Performance Custom 0.90.0-r14](https://github.com/kibkib/portfolio/releases/tag/kibkib-v0.90.0-r14). Author **kibkib, with AI assistance**. No upstream PR has been submitted.

## Upstream 0.91.0

Keep the upstream first-quote reset and fallback from 443c646116. Port converted and original quote detail rows into the in-place tooltip update from e3e220feef, preserve Alt grouping, and keep transaction overlays on the Custom converter with missing-rate checks. Merge Czech chart resource keys without replacing upstream translations.
