# Drawdown chart highlights

**Enhancement** · First included in Custom 0.91.0-r2. Last updated for 0.91.0-r4.

The **Drawdown chart** widget menu has independent checkboxes. They start
off and are saved separately for each chart.

- **Highlight drawdown periods** displays the four highlights below.
- **Show since last peak** displays the existing drawdown series from the first day
  of the last continuous zero-drawdown run through the final available date
  of the reporting period. Clear it to display the full chart again.
- **[Exclude FX](currency-neutral-drawdown-overview.md)** uses the currency-neutral
  performance index for the line, highlights, boundary markers and last-peak view.

| Highlight | How to read it |
|---|---|
| Current drawdown | A solid gray line marks the TTWROR performance peak at the start of the current drawdown. |
| Maximum decline duration | A solid purple line follows the curve from the peak to the trough of the longest decline. |
| Maximum drawdown duration | A translucent blue fill replaces the red fill between the curve and zero for the longest drawdown. |
| Maximum recovery duration | A solid dark green line (`#008000`) follows the curve during the longest recovery. |

Solid colored markers show the boundaries. When several boundaries fall on the
same date, their colors alternate without gaps on a single vertical line. The
year separators keep their dashed style. Unlabeled minor grid lines sit halfway
between the main percentage grid lines, follow the current scale, and use a
subtler shade in both themes. They appear with either checkbox setting.

Click a date for the standard chart value and the names, full date ranges and
calendar days of all highlighted periods containing that date. The tooltip
indicates intervals still open at the end of the reporting period. It includes
start and end dates, even when the visible chart shows only part of an interval.

## Data and rendering

The chart uses its configured reporting period, data series and currency to
build the shared performance index. The display option keeps that period and
all calculated values. The displayed series begins at the first day of the
last continuous run of zero drawdown and includes every following point through
the period end. For example, a peak reached on December 18 followed by zero
drawdown through December 21 displays a horizontal zero line for all four days.
If a decline follows the run, its later points remain visible.
The Current Drawdown highlight and Drawdown overview still use the first
occurrence of a tied cumulative TTWROR high. The chart scales the
percentage axis to the displayed values and includes zero. A last run that
consists of only one final-date peak is drawn as a horizontal zero line across
the plot. The data series retains its single genuine observation and the tooltip
remains restricted to that date.
When no peak can be determined, the chart displays the original series and axes.

Historical intervals are computed over the full effective period, then clipped
to the visible dates for drawing. The purple and dark green strokes use the chart's public coordinate
projection, line thickness and antialiasing. They are drawn as separate
line segments to keep sharp turns free of spikes. A recovery begins at the
trough of its own negative drawdown episode and ends at the first return to
zero, or at the reporting end if still open.
A flat high after recovery contributes no recovery duration. The maximum
drawdown and decline calculations retain their existing methodology.
The blue and red fills cover separate intervals so the colors do not stack.

## Verification

The user manually verified the final chart in development candidate
`0.91.0-r3-dev21`. The integrated QUICK qualification passed all 51 selected
tests, including the original risk and chart-tooltip regressions and the new
pixel checks for the horizontal zero line.

Tests compare intervals and peak dates with the overview, including the
corrected recovery, a shared boundary, tied highs and empty histories. SWT
tests restore both settings from a saved portfolio, switch between the four
combinations, compare displayed values and axis ranges, and update the
reporting period through a new peak, one genuine zero point and contiguous
zero runs with and without a subsequent decline. They compare the exact cropped
suffix against the full series, the painted horizontal zero line and recovery colors.
They also check a peak before the
reporting period, and a period ending today.

For manual verification, use a portfolio with multiple drawdowns. Check the
curve and solid markers at shared dates, tooltips for partially visible
intervals, and the original appearance with both options off. Repeat in narrow
and wide charts and in the light and dark themes. Save and reopen the portfolio
with both options enabled.

Requested and specified by kibkib. Implemented with Codex. No upstream
pull request has been submitted.

When focusing on the last peak, the chart uses the normal chart ranges and
time grid, with focused range protection for a single point and a readable
percentage scale for flat or tiny drawdowns. Intervals still open at the end of the reporting period omit their end marker. A decline ending at an earlier trough keeps its marker.
