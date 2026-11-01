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

Screenshots await user-supplied captures from the demonstration portfolio. The planned captures show the currency menu, the same security in its original currency and in EUR, and a comparison of securities quoted in different currencies. A combined purchase-price and price-limit example is optional. See the [screenshot guide](../screenshots/README.md).

## Technical details

The chart uses the portfolio's standard exchange-rate factory. A chart-specific converter detects missing rates before plotting and keeps the converted quote precision through the indicator calculations. Portfolio quotes, transactions, and the calculations used by reports retain their existing behavior.

The implementation and its tests are developed independently of distribution identity. There is no upstream PR for this patch. The UI provides English and Czech labels.
