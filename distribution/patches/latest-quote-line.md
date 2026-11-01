# Latest quote line

## Overview

**Type:** Enhancement

See which historical prices were above or below the security’s latest available quote. A thin dashed line marks that price across the security chart.

## How to use

Select one security and open its **Chart** tab. In the chart settings menu, choose **Markings → Latest quote line**. The option starts off and is saved with the other chart markings. The toolbar's hide-markings action also hides the line.

## Behavior

The last chart observation uses the same quote as the **Quote** column on that date. If an updated quote and a historical quote share the final date, the chart displays the updated value once. Earlier historical observations and the stored quotes remain intact. This applies when the line is off or on. The line uses the latest available quote even when the displayed period ends earlier. When the chart shows a different currency, the line uses the exchange rate on the date of the latest quote. It appears in the standard chart legend and tooltip. The auto-range includes the line, so a latest quote outside the displayed historical range can expand the price axis.

The line is available on linear and logarithmic scales. A chart with one valid point shows a short line across that date. It is omitted for a multi-security comparison, when the selected period has no plotted quotes, or when the latest price or required exchange rate is unavailable. The chart uses the theme’s neutral foreground color.

## Implementation and verification

The feature uses the existing dashed price-reference series, chart settings property and quote retrieval. It shares the chart’s currency conversion and uses a dedicated series identifier.

The chart uses one effective quote series for prices, comparisons, indicators and tooltips. It resolves the final observation with the same price lookup used by valuation. The previous-close and change columns retain the existing upstream calculation, including its preference for a historical close when the dates coincide.

The regression suite includes quote precedence, historical-only and live-only data, live updates, currency conversion, earlier periods, and the dashed line. All 7 focused regressions passed. The combined r15 candidate recorded 5,692 Maven tests with zero failures and errors and 1 skipped. Source audit and Czech translation verification passed. The portable ZIP, Windows installer and Linux archive were packaged from the same commit using the verified Maven outputs. The installer and Linux release received static package checks.

## Suggested screenshot captures

Use the bundled Kommer example and select one security. Capture the settings menu with **Markings → Latest quote line** visible. Then enable the option and capture the full lower chart with its line and legend. Use a period that contains example quotes.

## Credits

Introduced in Portfolio Performance Custom 0.90.0-r15. Author **kibkib, with AI assistance**. No upstream PR has been submitted.
