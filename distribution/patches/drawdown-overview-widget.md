# Drawdown overview

**New feature** · First included in Custom 0.91.0-r2. Last updated in Custom 0.91.0-r4.

On the dashboard, add **Drawdown overview** from **Risk Indicators**. The
widget presents the performance peak, maximum drawdown and current drawdown in
three columns. Use the widget menu to choose a data series and a reporting
period or inherit the dashboard period. It uses the portfolio's standard
reporting currency. The usual title and reset-title options apply.
Enable **[Exclude FX](currency-neutral-drawdown-overview.md)** to use currency-neutral
performance for this widget's peaks, drawdowns and durations. The peak asset
value continues to use the actual closing valuation on the displayed date.

| Group | Main value | Value below |
|---|---|---|
| Performance peak | First date of the highest cumulative TTWROR in the period | Calendar days from that date to the effective end of the period, followed by the closing asset value at the displayed peak |
| Maximum drawdown | Maximum percentage drawdown | Net change from the peak preceding the deepest drawdown to its trough |
| Current drawdown | Percentage drawdown at the end of the period | Net change from the displayed performance peak to the effective end |

Hover over any cell to see the date or interval and the meaning of the net
change or elapsed days. The performance peak tooltip also shows **Value at
peak**, the actual closing asset value for the displayed date, series, and
reporting currency. It uses the configured monetary precision. The highest
portfolio value and the highest cumulative TTWROR can occur on different
dates. Both drawdowns display as negative percentages in
the current theme's red foreground. Zero drawdown uses the neutral foreground
and has no minus sign. Net change keeps its sign, standard Portfolio
Performance colors and the selected monetary precision. It can be positive
during a percentage drawdown.

## Optional duration row

Enable **Show drawdown and recovery durations** in the widget menu to add
three figures in calendar days below the main values. The option starts off
and takes effect immediately. Each widget remembers its own setting when you
save and reopen the portfolio. Turn the option off to return to the compact
layout.

| Column | What it measures |
|---|---|
| Max. decline duration | Longest time from a performance peak to the deepest point of its drawdown |
| Max. drawdown duration | The same interval as Portfolio Performance’s standalone Max Drawdown Duration widget |
| Max. recovery duration | The same interval as the longest recovery in that standalone widget’s tooltip |

Hover over a duration for its full name, start and end dates, and day count.
The tooltip also indicates when the selected drawdown was still open at the
end of the period. The three durations can come from different drawdowns.

The maximum and current drawdown tooltips show their date ranges and elapsed
calendar days. They also show the percentage and net change for each interval
in the overview. The corresponding standalone widgets show the elapsed days
in their tooltips as well.

## Calculation and boundaries

In the default mode, one cached dashboard performance index supplies all values for the same
period, data series and reporting currency. Maximum drawdown and its interval
come from `Risk.Drawdown`. The current drawdown follows the standalone
widget's strict high-watermark comparison and requires a positive watermark.
A new peak at the end produces zero days. If the series only recovers to an
earlier peak, the first date stays visible and elapsed days keep running even
when the current percentage is zero. A series with no positive cumulative
return can show zero current drawdown despite losses. The standalone widget
has the same limitation.

The risk analysis records decline intervals in its existing pass through the
shared index. It keeps the first occurrence of equal peaks and of equal
deepest points within an episode, and the first interval when lengths tie.
For an open drawdown, decline ends at the deepest point reached so far.
Drawdown and recovery durations retain the existing treatment of intervals
that reach the reporting period’s end. The tooltip notes when the selected
episode was still open. Duration values show as unavailable when the period
contains no history after the first valuation.

For each interval, the widget subtracts the starting entry of
`PerformanceIndex.calculateDelta()` from the ending entry. This agrees with
the standalone net-change widget for the same half-open interval. The opening
valuation is the reference, with flows and performance included through the
closing day. Deposits and withdrawals do not become investment gains or
losses. Historical intervals stop at their effective end and a period that
extends into the future stops at the last available index date. The index
uses the standard Portfolio Performance quote handling. Without a recorded
nonzero valuation in the period, the widget shows the standard unavailable
label.

## Layout and compatibility

![Drawdown overview with three duration values below the main figures and the Risk Indicators menu open](../screenshots/drawdown-overview.png)

*The optional row shows 76 days of decline, 87 days of drawdown and 16 days of
recovery. Both rows share the same three columns. Use **Column width** in the
dashboard menu to adjust the space available to the widget.*

The heading row can wrap inside the three columns. The percentage, date and
money labels use their natural widths, preserve the displayed precision and
follow the dashboard's font and theme. At very high scaling or for very long
amounts, use the dashboard's horizontal scrolling.

The saved widget uses the existing dashboard widget type, label and
configuration fields. No calculated values are stored. Official Portfolio
Performance 0.91.0 skips unknown widget types when drawing a dashboard.
The standard XML loader retains the widget settings as data, and Custom
recognizes the widget when the file is opened again.

## Verification

`DrawdownOverviewWidgetTest` checks separate drawdown intervals and the
matching standalone net changes, transfers crossing the interval boundaries,
a positive net change during a decline, tied and fresh peaks, the
nonpositive-high-watermark rule, an empty portfolio, filtered valuations,
conversion and percentage signs. SWT tests check the first display of a new
widget, the first display after reopening with the duration row off or on,
and toggling the row after the values load.

For manual verification, add the widget alongside the existing two drawdown
widgets. Set the same data series, currency and closed reporting period.
Compare magnitudes, inspect the dates in the tooltips and compare both net
changes against net-change widgets using those intervals. Check a fresh peak
and a drawdown, switch themes, resize the column, change monetary precision,
and try a separate period and the reset-title command. Check that the value
beside the elapsed days and the value in the tooltip equal the actual
historical valuation on the displayed peak date. Test a deposit that makes
the portfolio value higher after the performance peak. Turn the duration row
on and off in two widget instances and compare its date ranges with the
standalone risk widget in a closed period. Check narrow columns with the
duration row enabled and confirm the compact layout returns when disabled.
Reopen a copy of the portfolio with each setting and confirm the correct rows
appear without toggling the option.

Requested and specified by kibkib. Implemented with Codex. No upstream
pull request has been submitted.
