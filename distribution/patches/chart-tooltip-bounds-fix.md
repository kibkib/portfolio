# Chart tooltip bounds fix

**Bug fix** · First included and last updated in Custom 0.91.0-r2.

Hold the left mouse button over a chart to inspect values. Moving outside
the plot hides the tooltip. Move back while still holding the button to
resume at the pointer, even over the same point. Releasing outside ends
the gesture. Alt-click still sorts the values.

## Reproduce in Portfolio Performance 0.91.0

1. Display a drawdown chart covering 1–31 January 2020.
2. Hold the left mouse button inside the plot and drag past either side.
3. Move above and below the plot. Return to the same point, then release outside.

In 0.91.0 the popup remains visible and the date can move into December
or February. Even inside the plot, axis padding can select a date outside
January. Bar and scatter charts can retain a category or point outside
the plot. Pie and doughnut charts use the same event handler and their
own slice selection.

## Cause and correction

During capture SWT can send plot-relative coordinates beyond the control.
The shared handler passed them straight to each chart. Positioning the
popup did not constrain hit testing. The timeline converted the horizontal
coordinate to an epoch day without checking the data bounds.

The handler now checks both coordinates against the plot client area and
clears the popup and focus on exit. The gesture can resume until button
release. Timeline dates stay within the intersection of the visible axis
and the overall span of participating series. Each series retains its
existing value lookup. Empty data yields no tooltip. A single visible
point yields its own date. Quote charts select the nearest visible quote,
preferring the later quote on ties.

The drawdown chart uses the displayed series, including when restricted
to the last peak. Additional interval lines, currency details, chart
scales, rendering and financial calculations are unchanged.

## Regression and retirement

Run ChartTooltipBoundsTest on the upstream tag and with the patch. Check
all four edges, exit and return, release outside, Alt ordering, extra
lines, padding, empty and single-point series, different spans and sparse
quotes. In Custom also check the drawdown chart with both options enabled,
security currency details and the latest quote line.

Retire this independent patch when a supported upstream release provides
equivalent behavior and passes these checks without the patch.

Reported by kibkib and implemented with Codex against Portfolio Performance
0.91.0. No upstream issue or pull request has been submitted.

A distinct date is selected at its rendered pixel, including the first and last points. Dates sharing a pixel remain limited by chart resolution.
