# Currency-neutral drawdowns

**Enhancement** · First included in Custom 0.91.0-r4.

Enable **Exclude FX** in the **Drawdown overview** or **Drawdown chart**
widget menu. This checkbox defaults to off and is saved with each widget.
Use multiple instances side by side to compare actual and currency-neutral
performance over the same period. Automatic titles include **excl. FX**
while the option is active. A custom title is kept when the setting changes.
**Reset label** restores the automatic title for the current settings.

In the neutral mode, both widgets use the same currency-neutral index as
the performance chart for the selected data series and reporting period.
The shared drawdown analysis supplies the peaks, percentages and intervals.
In the Drawdown chart, the line, period highlights, boundary markers and
**Show since last peak** follow that same index. Benchmark charts also
use the neutral valuation converter and retain the standard benchmark
date alignment.

The overview shows **Net Performance excl. FX** over the maximum and
current drawdown intervals. The current drawdown tooltip also shows **Currency
effect (abs.)** and **Net Performance incl. FX**. All three amounts use the
same interval from the displayed neutral performance peak to the effective
period end. Neutral net performance plus the currency effect equals the
actual net performance for that interval. Each interval uses the existing method at
its own closing exchange rates. The **Value at peak** tooltip and the
amount beside the day count show the actual closing asset value on the
displayed TTWROR peak date. The amounts use the reporting currency and the
configured monetary precision.

## Screenshots

![Two drawdown charts for 2020 with Exclude FX enabled in the lower chart](../screenshots/drawdown-exclude-fx.png)

*The lower chart excludes currency effects. Both instances use the entire portfolio and the same reporting period.*

## Verification

Run the standard and FX-exclusion drawdown widget tests, the currency
performance chart and widget tests, and the drawdown recovery regressions.
The FX-exclusion tests check moved peaks, corresponding actual valuations,
separately scoped net performance amounts, currency changes, cash flows,
trades, historical periods and persistence. They also exercise the chart
checkbox, the cropped curve, highlight dates and resetting a custom title.

For manual verification, add two copies of each widget with identical
series and periods. Toggle **Exclude FX** on one copy of each. Verify that
the results match with no foreign currency exposure. On a
foreign-currency fixture, compare dates and percentages with the
currency-neutral performance chart. Compare both monetary drawdown amounts
with **Net Performance excl. FX** indicators scoped to the tooltip dates. On the
current drawdown, compare the currency effect and actual net performance with
standalone indicators over that same interval.
Check the actual valuation at the overview's displayed peak date. In the
chart, verify the curve, colors and boundaries with **Highlight drawdown
periods** and **Show since last peak** enabled. Change currency and
monetary precision, then save and reopen the dashboard.
