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
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Region;
import org.eclipse.swtchart.IAxis;
import org.eclipse.swtchart.ICustomPaintListener;
import org.eclipse.swtchart.ILineSeries;
import org.eclipse.swtchart.LineStyle;

import name.abuchen.portfolio.ui.util.Colors;
import name.abuchen.portfolio.ui.util.chart.TimelineChart;
import name.abuchen.portfolio.ui.views.dashboard.DrawdownChartPeriods;
import name.abuchen.portfolio.ui.views.dashboard.DrawdownChartPeriods.Kind;
import name.abuchen.portfolio.util.Interval;

final class DrawdownChartPainter
{
    private static final int RED_FILL_ALPHA = 50;
    private static final int BLUE_FILL_ALPHA = 58;
    private static final int BOUNDARY_SEGMENT = 6;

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
    private boolean singleZero;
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
                paintMinorGrid(event.gc);
                paintFill(event.gc);
            }
        });
        chart.addPlotPaintListener(event -> paintHighlights(event.gc));
    }

    void update(ILineSeries<?> series, LocalDate[] dates, double[] values, DrawdownChartPeriods periods,
                    boolean singleZero)
    {
        this.series = series;
        this.dates = dates;
        this.values = values;
        this.periods = periods;
        this.singleZero = singleZero;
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
        if (dates.length < 2 || interval.getEnd().isBefore(dates[0])
                        || interval.getStart().isAfter(dates[dates.length - 1]))
            return null;
        int start = neighbor(interval.getStart().toEpochDay(), 0);
        int end = neighbor(interval.getEnd().toEpochDay(), -1);
        return end > start ? new Span(start, end) : null;
    }

    private void paintMinorGrid(GC gc)
    {
        var axis = chart.getAxisSet().getYAxis(0);
        var grid = axis.getGrid();
        if (!grid.isVisible() || grid.getStyle() == LineStyle.NONE)
            return;

        var plot = chart.getPlotArea();
        var size = plot.getSize();
        var ticks = axis.getTick().getTickLabelValues();
        var previousBackground = gc.getBackground();
        try
        {
            gc.setBackground(Colors.getColor(Colors.interpolate(plot.getBackground().getRGB(),
                            grid.getForeground().getRGB(), 0.4f)));
            for (int i = 1; i < ticks.length; i++)
            {
                int first = axis.getPixelCoordinate(ticks[i - 1]);
                int second = axis.getPixelCoordinate(ticks[i]);
                if (Math.abs(first - second) > 1)
                {
                    int row = first + (second - first) / 2;
                    if (row >= 0 && row < size.y)
                        gc.fillRectangle(0, row, size.x, 1);
                }
            }
        }
        finally
        {
            gc.setBackground(previousBackground);
        }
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
            paintFillSpan(gc, new Span(0, drawdown.start()));
            paintFillSpan(gc, new Span(drawdown.end(), dates.length - 1));

            gc.setAlpha(BLUE_FILL_ALPHA);
            gc.setBackground(color(Kind.DRAWDOWN));
            paintFillSpan(gc, drawdown);
        }
        finally
        {
            gc.setAlpha(alpha);
            gc.setBackground(background);
        }
    }

    private void paintHighlights(GC gc)
    {
        if (boundaries.isEmpty() && !singleZero)
            return;

        var foreground = gc.getForeground();
        var background = gc.getBackground();
        var line = gc.getLineAttributes();
        int antialias = gc.getAntialias();
        int alpha = gc.getAlpha();
        try
        {
            gc.setAlpha(255);
            if (singleZero)
            {
                // Display the single zero as a line without adding hypothetical dates to the data series.
                gc.setForeground(series.getLineColor());
                gc.setLineWidth(series.getLineWidth());
                gc.setLineStyle(SWT.LINE_SOLID);
                int y = chart.getAxisSet().getYAxis(0).getPixelCoordinate(0);
                gc.drawLine(0, y, chart.getPlotArea().getControl().getSize().x - 1, y);
            }
            paintStroke(gc, decline, Kind.DECLINE);
            paintStroke(gc, recovery, Kind.RECOVERY);

            gc.setAntialias(SWT.OFF);
            paintBoundaries(gc);
        }
        finally
        {
            gc.setForeground(foreground);
            gc.setBackground(background);
            gc.setLineAttributes(line);
            gc.setAntialias(antialias);
            gc.setAlpha(alpha);
        }
    }

    private void paintStroke(GC gc, Span span, Kind kind)
    {
        if (span == null)
            return;

        var axis = chart.getAxisSet().getXAxis(0);
        var range = axis.getRange();
        long first = dates[span.start()].toEpochDay();
        long last = dates[span.end()].toEpochDay();
        if (last < range.lower || first > range.upper)
            return;

        var size = chart.getPlotArea().getControl().getSize();
        int left = axis.getPixelCoordinate(Math.max(first, range.lower));
        int right = axis.getPixelCoordinate(Math.min(last, range.upper));
        var originalClip = new Region(gc.getDevice());
        var strokeClip = new Region(gc.getDevice());
        try
        {
            gc.getClipping(originalClip);
            strokeClip.add(originalClip);
            strokeClip.intersect(left, 0, right - left + 1, size.y);
            gc.setClipping(strokeClip);
            gc.setForeground(color(kind));
            gc.setAntialias(series.getAntialias());
            gc.setLineWidth(series.getLineWidth());
            gc.setLineStyle(SWT.LINE_SOLID);
            int start = Math.max(span.start(), neighbor((long) Math.floor(range.lower), -1));
            int end = Math.min(span.end(), neighbor((long) Math.ceil(range.upper), 0));
            drawStroke(gc, start, end);
        }
        finally
        {
            gc.setClipping(originalClip);
            strokeClip.dispose();
            originalClip.dispose();
        }
    }

    private void drawStroke(GC gc, int start, int end)
    {
        // Use the series' public projection and independent segments, as the
        // chart does, so sharp turns cannot produce a miter overhang.
        Point previous = null;
        int low = 0;
        int high = 0;
        for (int i = start; i <= end; i++)
        {
            var point = Double.isFinite(values[i]) ? series.getPixelCoordinates(i) : null;
            if (previous != null && (point == null || point.x != previous.x))
            {
                if (low != high)
                    gc.drawLine(previous.x, low, previous.x, high);
                if (point != null)
                    gc.drawLine(previous.x, previous.y, point.x, point.y);
            }
            if (point != null)
            {
                boolean sameColumn = previous != null && previous.x == point.x;
                low = sameColumn ? Math.min(low, point.y) : point.y;
                high = sameColumn ? Math.max(high, point.y) : point.y;
            }
            previous = point;
        }
        if (previous != null && low != high)
            gc.drawLine(previous.x, low, previous.x, high);
    }

    private void paintFillSpan(GC gc, Span span)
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
                drawFillRun(gc, x, y, zero, first, last);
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

    private void drawFillRun(GC gc, IAxis x, IAxis y, int zero, int first, int last)
    {
        var path = new Path(gc.getDevice());
        try
        {
            int startX = x.getPixelCoordinate(dates[first].toEpochDay());
            path.moveTo(startX, y.getPixelCoordinate(values[first]));
            for (int i = first + 1; i <= last; i++)
                path.lineTo(x.getPixelCoordinate(dates[i].toEpochDay()), y.getPixelCoordinate(values[i]));
            path.lineTo(x.getPixelCoordinate(dates[last].toEpochDay()), zero);
            path.lineTo(startX, zero);
            path.close();
            gc.fillPath(path);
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
        if (bounds.width <= 0 || bounds.height <= 0)
            return;
        var range = xAxis.getRange();
        for (var entry : boundaries.entrySet())
        {
            long day = entry.getKey().toEpochDay();
            if (day < range.lower || day > range.upper)
                continue;
            // SWTChart maps the upper endpoint to width, outside the final pixel.
            int x = Math.clamp(xAxis.getPixelCoordinate(day), 0, bounds.width - 1);
            var colors = entry.getValue().stream().map(this::color).toList();
            int length = colors.size() == 1 ? bounds.height : BOUNDARY_SEGMENT;
            for (int y = 0, segment = 0; y < bounds.height; y += length, segment++)
            {
                gc.setBackground(colors.get(segment % colors.size()));
                gc.fillRectangle(x, y, 1, Math.min(bounds.height - y, length));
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
            case RECOVERY -> Colors.getColor(0, 128, 0);
        };
    }
}
