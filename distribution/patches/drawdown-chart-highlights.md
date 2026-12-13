# Drawdown chart highlights

**Enhancement** · First included and last updated in Custom 0.91.0-r2.

The **Drawdown chart** widget menu has two independent checkboxes. Both start
off and are saved separately for each chart.

- **Highlight drawdown periods** displays the four highlights below.
- **Show since last peak** displays the existing drawdown series from the last
  cumulative TTWROR peak through the final available date of the effective
  reporting period. Clear it to display the full chart again.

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

## Screenshots

![Drawdown charts with colored intervals and the Highlight drawdown periods and Show since last peak menu options](../screenshots/drawdown-chart-highlights.png)

*The upper chart shows highlighted periods. The lower chart focuses on the period after the last performance peak.*

## Data and rendering

The chart uses its configured reporting period, data series and currency to
build the shared performance index. The display option keeps that period and
all calculated values. It picks the first occurrence of a tied cumulative
TTWROR high, as Current Drawdown and Drawdown overview do. It scales the
percentage axis to the displayed values and includes zero. A peak on the final
date is shown as one genuine zero point with room around the date on the axis.
When no peak can be determined, the chart displays the original series and axes.

Historical intervals are computed over the full effective period, then clipped
to the visible dates for drawing. The purple and dark green strokes use the chart's public coordinate
projection, line thickness and antialiasing. They are drawn as separate
line segments to keep sharp turns free of spikes. A decline ends at the
trough where its recovery starts. With the
[recovery calculation fix](drawdown-recovery-fix.md), the longest decline and
recovery can share a boundary but cannot overlap for any positive duration.
The blue and red fills cover separate intervals so the colors do not stack.

## Verification

Tests compare intervals and peak dates with the overview, including the
corrected recovery, a shared boundary, tied highs and empty histories. SWT
tests restore both settings from a saved portfolio, switch between the four
combinations, compare displayed values and axis ranges, and update the
reporting period through a new peak and a single zero point.

For manual verification, use a portfolio with multiple drawdowns. Check the
curve and solid markers at shared dates, tooltips for partially visible
intervals, and the original appearance with both options off. Repeat in narrow
and wide charts and in the light and dark themes. Save and reopen the portfolio
with both options enabled.

Requested and specified by kibkib. Implemented with Codex. No upstream
pull request has been submitted.

When focusing on the last peak, the chart retains the usual axis margins. Intervals still open at the end of the reporting period omit their end marker. A decline ending at an earlier trough keeps its marker.
