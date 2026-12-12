package name.abuchen.portfolio.ui.views.dashboard.charts;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.eclipse.swt.SWT;
import org.eclipse.swt.events.PaintEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Path;
import org.eclipse.swtchart.IAxis;
import org.eclipse.swtchart.ICustomPaintListener;
import org.eclipse.swtchart.ILineSeries;

import name.abuchen.portfolio.ui.util.Colors;
import name.abuchen.portfolio.ui.util.chart.TimelineChart;
import name.abuchen.portfolio.ui.views.dashboard.DrawdownChartPeriods;
import name.abuchen.portfolio.ui.views.dashboard.DrawdownChartPeriods.Kind;
import name.abuchen.portfolio.util.Interval;

final class DrawdownChartPainter
{
    private static final int RED_FILL_ALPHA = 50;
    private static final int BLUE_FILL_ALPHA = 58;
    private static final int DASH = 5;
    private static final int GAP = 3;

    private record Span(int start, int end)
    {
    }

    private final TimelineChart chart;
    private ILineSeries<?> series;
    private LocalDate[] dates;
    private double[] values;
    private DrawdownChartPeriods periods;
    private Span decline;
    private Span drawdown;
    private Span recovery;
    private Map<LocalDate, List<Kind>> boundaries = Map.of();

    DrawdownChartPainter(TimelineChart chart)
    {
        this.chart = chart;
        chart.getPlotArea().addCustomPaintListener(new ICustomPaintListener()
        {
            @Override
            public boolean drawBehindSeries()
            {
                return true;
            }

            @Override
            public void paintControl(PaintEvent event)
            {
                paintFill(event.gc);
            }
        });
        chart.addPlotPaintListener(event -> paintHighlights(event.gc));
    }

    void update(ILineSeries<?> series, LocalDate[] dates, double[] values, DrawdownChartPeriods periods)
    {
        this.series = series;
        this.dates = dates;
        this.values = values;
        this.periods = periods;
        decline = span(Kind.DECLINE);
        drawdown = span(Kind.DRAWDOWN);
        recovery = span(Kind.RECOVERY);
        boundaries = periods == null ? Map.of() : periods.boundaries();
        series.enableArea(drawdown == null);
    }

    List<String> tooltip(Object focus)
    {
        return periods != null && focus instanceof LocalDate date ? periods.tooltip(date) : List.of();
    }

    private Span span(Kind kind)
    {
        return periods == null ? null : periods.range(kind).map(this::span).orElse(null);
    }

    private Span span(Interval interval)
    {
        int start = Arrays.binarySearch(dates, interval.getStart());
        int end = Arrays.binarySearch(dates, interval.getEnd());
        return start >= 0 && end > start ? new Span(start, end) : null;
    }

    private void paintFill(GC gc)
    {
        if (drawdown == null)
            return;

        int alpha = gc.getAlpha();
        var background = gc.getBackground();
        try
        {
            gc.setAlpha(RED_FILL_ALPHA);
            gc.setBackground(series.getLineColor());
            paintCurve(gc, new Span(0, drawdown.start()), true);
            paintCurve(gc, new Span(drawdown.end(), dates.length - 1), true);

            gc.setAlpha(BLUE_FILL_ALPHA);
            gc.setBackground(color(Kind.DRAWDOWN));
            paintCurve(gc, drawdown, true);
        }
        finally
        {
            gc.setAlpha(alpha);
            gc.setBackground(background);
        }
    }

    private void paintHighlights(GC gc)
    {
        if (boundaries.isEmpty())
            return;

        var foreground = gc.getForeground();
        var line = gc.getLineAttributes();
        int antialias = gc.getAntialias();
        try
        {
            gc.setAntialias(SWT.ON);
            gc.setLineStyle(SWT.LINE_SOLID);
            gc.setLineWidth(series.getLineWidth() + 1);
            gc.setForeground(color(Kind.DECLINE));
            paintCurve(gc, decline, false);
            gc.setForeground(color(Kind.RECOVERY));
            paintRecovery(gc);

            gc.setAntialias(SWT.OFF);
            gc.setLineWidth(1);
            paintBoundaries(gc);
        }
        finally
        {
            gc.setForeground(foreground);
            gc.setLineAttributes(line);
            gc.setAntialias(antialias);
        }
    }

    private void paintRecovery(GC gc)
    {
        if (recovery == null)
            return;

        if (decline == null || recovery.end() <= decline.start() || decline.end() <= recovery.start())
        {
            paintCurve(gc, recovery, false);
            return;
        }

        // The risk algorithm can retain a recovery interval that reaches a
        // fresh trough on the last day. Alternate both colors on its overlap.
        int start = Math.max(recovery.start(), decline.start());
        int end = Math.min(recovery.end(), decline.end());
        paintCurve(gc, new Span(recovery.start(), start), false);
        paintCurve(gc, new Span(end, recovery.end()), false);
        gc.setLineStyle(SWT.LINE_DASH);
        paintCurve(gc, new Span(start, end), false);
        gc.setLineStyle(SWT.LINE_SOLID);
    }

    private void paintCurve(GC gc, Span span, boolean fill)
    {
        if (span == null)
            return;
        var x = chart.getAxisSet().getXAxis(0);
        var y = chart.getAxisSet().getYAxis(0);
        var visible = x.getRange();
        if (dates[span.end()].toEpochDay() < visible.lower || dates[span.start()].toEpochDay() > visible.upper)
            return;
        int start = Math.max(span.start(), neighbor((long) Math.floor(visible.lower), -1));
        int end = Math.min(span.end(), neighbor((long) Math.ceil(visible.upper), 0));
        int zero = y.getPixelCoordinate(0);

        int first = start;
        while (first < end)
        {
            while (first <= end && !Double.isFinite(values[first]))
                first++;
            int last = first;
            while (last < end && Double.isFinite(values[last + 1]))
                last++;
            if (last > first)
                drawRun(gc, x, y, zero, first, last, fill);
            first = last + 1;
        }
    }

    private int neighbor(long day, int offset)
    {
        // Clamp before converting so an axis overshoot cannot exceed LocalDate's range.
        long bounded = Math.clamp(day, dates[0].toEpochDay(), dates[dates.length - 1].toEpochDay());
        int match = Arrays.binarySearch(dates, LocalDate.ofEpochDay(bounded));
        return match >= 0 ? match : -match - 1 + offset;
    }

    private void drawRun(GC gc, IAxis x, IAxis y, int zero, int first, int last, boolean fill)
    {
        var path = new Path(gc.getDevice());
        try
        {
            int startX = x.getPixelCoordinate(dates[first].toEpochDay());
            path.moveTo(startX, y.getPixelCoordinate(values[first]));
            for (int i = first + 1; i <= last; i++)
                path.lineTo(x.getPixelCoordinate(dates[i].toEpochDay()), y.getPixelCoordinate(values[i]));
            if (fill)
            {
                path.lineTo(x.getPixelCoordinate(dates[last].toEpochDay()), zero);
                path.lineTo(startX, zero);
                path.close();
                gc.fillPath(path);
            }
            else
            {
                gc.drawPath(path);
            }
        }
        finally
        {
            path.dispose();
        }
    }

    private void paintBoundaries(GC gc)
    {
        var xAxis = chart.getAxisSet().getXAxis(0);
        var bounds = chart.getPlotArea().getControl().getBounds();
        var range = xAxis.getRange();
        for (var entry : boundaries.entrySet())
        {
            long day = entry.getKey().toEpochDay();
            if (day < range.lower || day > range.upper)
                continue;
            int x = xAxis.getPixelCoordinate(day);
            var colors = entry.getValue().stream().map(this::color).toList();
            for (int y = 0, dash = 0; y < bounds.height; y += DASH + GAP, dash++)
            {
                gc.setForeground(colors.get(dash % colors.size()));
                gc.drawLine(x, y, x, Math.min(bounds.height - 1, y + DASH - 1));
            }
        }
    }

    private Color color(Kind kind)
    {
        var background = chart.getPlotArea().getControl().getBackground().getRGB();
        boolean dark = 299 * background.red + 587 * background.green + 114 * background.blue < 128_000;
        return switch (kind)
        {
            case CURRENT -> dark ? Colors.getColor(190, 190, 190) : Colors.getColor(85, 85, 85);
            case DECLINE -> dark ? Colors.getColor(202, 145, 231) : Colors.getColor(140, 57, 182);
            case DRAWDOWN -> dark ? Colors.getColor(108, 173, 246) : Colors.getColor(51, 121, 197);
            case RECOVERY -> dark ? Colors.getColor(255, 171, 71) : Colors.getColor(239, 140, 0);
        };
    }
}
