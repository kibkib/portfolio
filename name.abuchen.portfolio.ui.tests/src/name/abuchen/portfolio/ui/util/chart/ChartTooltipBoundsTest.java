package name.abuchen.portfolio.ui.util.chart;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.text.DecimalFormat;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swtchart.Chart;
import org.eclipse.swtchart.ICircularSeries;
import org.eclipse.swtchart.ISeries.SeriesType;
import org.eclipse.swtchart.Range;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class ChartTooltipBoundsTest
{
    private static final LocalDate START = LocalDate.of(2020, 1, 1);
    private Shell shell;
    private final Listener offscreen = event -> {
        if (event.widget instanceof Shell popup && (popup.getStyle() & SWT.TOOL) != 0)
            popup.setLocation(-20000, -20000);
    };

    @Before
    public void setup()
    {
        shell = new Shell(Display.getDefault());
        shell.setLocation(-20000, -20000);
        shell.setLayout(new FillLayout());
        shell.setSize(650, 400);
        shell.getDisplay().addFilter(SWT.Show, offscreen);
    }

    @After
    public void dispose()
    {
        shell.getDisplay().removeFilter(SWT.Show, offscreen);
        shell.dispose();
    }

    private TimelineChart timeline(int... days)
    {
        var chart = new TimelineChart(shell);
        var dates = Arrays.stream(days).mapToObj(START::plusDays).toArray(LocalDate[]::new);
        chart.addDateSeries("samples", dates, new double[days.length], "Samples");
        shell.layout(true, true);
        range(chart, -2, 32);
        return chart;
    }

    private void range(TimelineChart chart, double lower, double upper)
    {
        chart.getAxisSet().getXAxis(0).setRange(new Range(START.toEpochDay() + lower, START.toEpochDay() + upper));
    }

    private Object at(TimelineChart chart, int x)
    {
        var event = new Event();
        event.x = x;
        return chart.getToolTip().getFocusObjectAt(event);
    }

    @Test
    public void paddingAndDifferentSeriesExtents()
    {
        var chart = timeline(0, 20);
        chart.addDateSeries("later", new LocalDate[] { START.plusDays(10), START.plusDays(30) },
                        new double[] { 1, 1 }, "Later");
        chart.addDateSeries("ignored", new LocalDate[] { START.minusDays(2) }, new double[] { 2 }, "Ignored");
        chart.getToolTip().addSeriesExclude("ignored");
        assertEquals(START, at(chart, 0));
        assertEquals(START.plusDays(30), at(chart, chart.getToolTip().getPlotArea().getClientArea().width - 1));
        range(chart, 11.5, 15);
        assertEquals(START.plusDays(12), at(chart, 0));
    }

    @Test
    public void renderedDatesMatchTheTooltipAtBothEdgesAndInTheMiddle()
    {
        var chart = timeline(0, 10, 30);
        var axis = chart.getAxisSet().getXAxis(0);
        int width = chart.getToolTip().getPlotArea().getClientArea().width;
        for (int day : new int[] { 0, 10, 30 })
            assertEquals(START.plusDays(day), at(chart, axis.getPixelCoordinate(START.toEpochDay() + day)));
        range(chart, 0, 30);
        assertEquals(START.plusDays(30), at(chart, width - 1));
    }

    @Test
    public void emptySeries()
    {
        var chart = timeline();
        assertNull(at(chart, 0));
        chart.getToolTip().showToolTipOnlyForDatesInDataSeries("samples");
        assertNull(at(chart, 0));
    }

    @Test
    public void singlePoint()
    {
        var chart = timeline(12);
        assertEquals(START.plusDays(12), at(chart, 0));
        chart.getToolTip().showToolTipOnlyForDatesInDataSeries("samples");
        assertEquals(START.plusDays(12), at(chart, 0));
        range(chart, 15, 20);
        assertNull(at(chart, 0));
    }

    @Test
    public void nearestVisibleQuote()
    {
        var chart = timeline(0, 10, 30);
        chart.getToolTip().showToolTipOnlyForDatesInDataSeries("samples");
        range(chart, 0, 31);
        var axis = chart.getAxisSet().getXAxis(0);
        assertEquals(START.plusDays(10), at(chart, axis.getPixelCoordinate(START.toEpochDay() + 6.5)));
        assertEquals(START.plusDays(30), at(chart, axis.getPixelCoordinate(START.toEpochDay() + 20.5)));
        range(chart, 1, 11);
        assertEquals(START.plusDays(10), at(chart, 0));
        range(chart, 11, 29);
        assertNull(at(chart, 0));
    }

    private void send(Composite plot, int type, int x, int y, int mask)
    {
        var event = new Event();
        event.x = x;
        event.y = y;
        event.button = type == SWT.MouseDown || type == SWT.MouseUp ? 1 : 0;
        event.stateMask = mask;
        plot.notifyListeners(type, event);
    }

    private Shell popup(AbstractChartToolTip tip) throws ReflectiveOperationException
    {
        var field = AbstractChartToolTip.class.getDeclaredField("tip");
        field.setAccessible(true);
        return (Shell) field.get(tip);
    }

    private void exercise(Chart chart) throws ReflectiveOperationException
    {
        shell.layout(true, true);
        var plot = (Composite) chart.getPlotArea().getControl();
        var tip = (AbstractChartToolTip) Arrays.stream(plot.getListeners(SWT.MouseMove))
                        .filter(AbstractChartToolTip.class::isInstance).findFirst().orElseThrow();
        var area = plot.getClientArea();
        int x = area.width / 2, y = area.height / 2;
        if (chart instanceof CircularChart)
            x += area.height / 5;
        send(plot, SWT.MouseDown, x, y, SWT.MOD3);
        var focus = tip.getFocusedObject();
        assertNotNull(focus);
        assertTrue(popup(tip).isVisible());
        for (int[] point : new int[][] { { -1, y }, { area.width, y }, { x, -1 }, { x, area.height } })
        {
            send(plot, SWT.MouseMove, point[0], point[1], SWT.BUTTON1);
            assertNull(tip.getFocusedObject());
            assertNull(popup(tip));
            send(plot, SWT.MouseMove, x, y, SWT.BUTTON1);
            assertEquals(focus, tip.getFocusedObject());
            assertTrue(popup(tip).isVisible());
            assertTrue(tip.isAltPressed());
        }
        send(plot, SWT.MouseExit, -1, y, SWT.BUTTON1);
        assertNull(popup(tip));
        send(plot, SWT.MouseEnter, x, y, SWT.BUTTON1);
        assertEquals(focus, tip.getFocusedObject());
        send(plot, SWT.MouseExit, -1, y, SWT.BUTTON1);
        send(plot, SWT.MouseUp, -1, y, SWT.BUTTON1);
        send(plot, SWT.MouseMove, x, y, SWT.BUTTON1);
        assertNull(popup(tip));
        send(plot, SWT.MouseDown, -1, y, 0);
        assertNull(popup(tip));
    }

    @Test
    public void altSortAndExtraInfoSurviveReentry() throws ReflectiveOperationException
    {
        var chart = timeline(0, 30);
        chart.addDateSeries("higher", new LocalDate[] { START, START.plusDays(30) }, new double[] { 9, 9 }, "High");
        var tip = chart.getToolTip();
        tip.addExtraInfo(date -> List.of("Interval " + date));
        var plot = tip.getPlotArea();
        int x = plot.getClientArea().width / 2;
        send(plot, SWT.MouseDown, x, 10, 0);
        assertFirstValue(tip, 0);
        send(plot, SWT.MouseUp, x, 10, SWT.BUTTON1);
        send(plot, SWT.MouseDown, x, 10, SWT.MOD3);
        assertFirstValue(tip, 9);
        send(plot, SWT.MouseMove, x, -1, SWT.BUTTON1);
        assertNull(popup(tip));
        send(plot, SWT.MouseMove, x, 10, SWT.BUTTON1);
        assertFirstValue(tip, 9);
        send(plot, SWT.MouseExit, -1, 10, SWT.BUTTON1);
        send(plot, SWT.MouseEnter, x, 10, 0);
        assertNull(popup(tip));
    }

    private void assertFirstValue(TimelineChartToolTip tip, int value) throws ReflectiveOperationException
    {
        var container = (Composite) popup(tip).getChildren()[0];
        var table = (Composite) container.getChildren()[0];
        assertEquals(tip.getDefaultValueFormat().format(value), ((Label) table.getChildren()[3]).getText());
        assertEquals("Interval " + tip.getFocusedObject(), ((Label) container.getChildren()[1]).getText());
    }

    @Test
    public void timelineGesture() throws ReflectiveOperationException
    {
        exercise(timeline(0, 30));
    }

    @Test
    public void bars() throws ReflectiveOperationException
    {
        var bars = new BarChart(shell, "Periods");
        bars.setCategories(List.of("A", "B", "C"));
        bars.addSeries("bar", "Bars", new double[] { 4, 5, 6 }, shell.getDisplay().getSystemColor(SWT.COLOR_BLUE), true);
        shell.layout(true, true);
        bars.adjustRange();
        exercise(bars);
    }

    @Test
    public void scatter() throws ReflectiveOperationException
    {
        var chart = new ScatterChart(shell);
        chart.addScatterSeries("left", new double[] { 1 }, new double[] { 1 }, "Left");
        chart.addScatterSeries("right", new double[] { 3 }, new double[] { 1 }, "Right");
        chart.getAxisSet().getXAxis(0).getTick().setFormat(new DecimalFormat("0.00"));
        chart.getAxisSet().getYAxis(0).getTick().setFormat(new DecimalFormat("0.00"));
        shell.layout(true, true);
        chart.adjustRange();
        exercise(chart);
    }

    @Test
    public void pie() throws ReflectiveOperationException
    {
        var chart = new CircularChart(shell, SeriesType.PIE);
        var pie = (ICircularSeries<?>) chart.getSeriesSet().createSeries(SeriesType.PIE, "pie");
        pie.getRootNode().addChild("slice", 1);
        chart.updateAngleBounds();
        exercise(chart);
    }
}
