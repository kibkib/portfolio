package name.abuchen.portfolio.ui.views.dashboard;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.e4.ui.services.IStylingEngine;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swtchart.ILineSeries;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import name.abuchen.portfolio.junit.TestCurrencyConverter;
import name.abuchen.portfolio.model.Account;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.ClientFactory;
import name.abuchen.portfolio.model.Dashboard;
import name.abuchen.portfolio.model.Portfolio;
import name.abuchen.portfolio.model.PortfolioTransaction;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.snapshot.PerformanceIndex;
import name.abuchen.portfolio.snapshot.ReportingPeriod;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.util.Colors;
import name.abuchen.portfolio.ui.util.chart.TimelineChart;
import name.abuchen.portfolio.ui.views.dashboard.DrawdownChartPeriods.Kind;
import name.abuchen.portfolio.ui.views.dashboard.charts.DrawdownChartWidget;
import name.abuchen.portfolio.ui.views.dataseries.DataSeriesCache;
import name.abuchen.portfolio.util.Interval;

@SuppressWarnings("nls")
public class DrawdownChartHighlightsTest
{
    private static final LocalDate START = LocalDate.of(2020, 1, 1);
    private static final Interval PERIOD = Interval.of(START, START.plusDays(4));

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void periodsMatchOverviewAndPreserveSharedBoundaries()
    {
        var end = START.plusDays(5);
        var index = index(client(100, 150, 140, 130, 140, 145), Interval.of(START, end));
        var overview = DrawdownOverviewWidget.calculate(index);
        var periods = DrawdownChartPeriods.of(index);
        assertThat(periods.range(Kind.CURRENT).orElseThrow(), is(overview.current().interval()));
        assertThat(periods.range(Kind.DECLINE).orElseThrow(), is(overview.durations().get(0).interval()));
        assertThat(periods.range(Kind.DRAWDOWN).orElseThrow(), is(overview.durations().get(1).interval()));
        assertThat(periods.range(Kind.RECOVERY).orElseThrow(), is(overview.durations().get(2).interval()));
        assertThat(periods.boundaries().get(START.plusDays(1)),
                        is(List.of(Kind.CURRENT, Kind.DECLINE, Kind.DRAWDOWN)));
        assertThat(periods.boundaries().get(START.plusDays(3)), is(List.of(Kind.DECLINE, Kind.RECOVERY)));
        assertFalse(periods.boundaries().containsKey(end));

        var atTrough = periods.tooltip(START.plusDays(3));
        assertTrue(atTrough.contains(Messages.LabelCurrentDrawdown));
        assertTrue(atTrough.contains(Messages.LabelMaximumDeclineDuration));
        assertTrue(atTrough.contains(Messages.LabelMaximumDrawdownDuration));
        assertTrue(atTrough.contains(Messages.LabelMaximumRecoveryDuration));
        assertTrue(atTrough.contains(DrawdownTooltip.range(overview.durations().get(0).interval())));
        assertTrue(atTrough.contains(Messages.TooltipDrawdownOverviewOngoing));
        assertTrue(periods.tooltip(end.plusDays(1)).isEmpty());
    }

    @Test
    public void aFreshTroughOnTheLastDayUsesTheRecoveryIntervalProvidedByRisk()
    {
        var end = START.plusDays(5);
        var index = index(client(100, 90, 120, 110, 115, 100), Interval.of(START, end));
        var periods = DrawdownChartPeriods.of(index);
        var recovery = index.getDrawdown().getLongestRecoveryTime();
        assertThat(periods.range(Kind.DECLINE).orElseThrow(), is(Interval.of(START.plusDays(2), end)));
        assertThat(recovery, is(Interval.of(START.plusDays(1), START.plusDays(2))));
        assertThat(periods.range(Kind.RECOVERY).orElseThrow(), is(recovery));
        assertThat(periods.boundaries().get(START.plusDays(2)).containsAll(List.of(Kind.DECLINE, Kind.RECOVERY)),
                        is(true));
        assertThat(DrawdownOverviewWidget.calculate(index).durations().get(2).interval(), is(recovery));
        assertFalse(periods.boundaries().containsKey(end));
        var lines = periods.tooltip(recovery.getEnd());
        assertTrue(lines.contains(Messages.LabelMaximumRecoveryDuration));
        assertTrue(lines.contains(DrawdownTooltip.range(recovery)));
        assertThat(periods.tooltip(end).contains(Messages.LabelMaximumRecoveryDuration),
                        is(recovery.getEnd().equals(end)));
    }

    @Test
    public void recoveryHighlightEndsAtTheFirstZeroBeforeAFlatHigh()
    {
        var end = START.plusDays(7);
        var client = client(100, 98, 97, 101, 101, 101, 101, 101);
        var index = index(client, Interval.of(START, end));
        var periods = DrawdownChartPeriods.of(index);
        var recovery = Interval.of(START.plusDays(2), START.plusDays(3));
        assertEquals(recovery, index.getDrawdown().getLongestRecoveryTime());
        assertFalse(index.getDrawdown().isRecoveryOngoing());
        assertEquals(recovery, periods.range(Kind.RECOVERY).orElseThrow());
        assertEquals(recovery, DrawdownOverviewWidget.calculate(index).durations().get(2).interval());
        assertTrue(periods.boundaries().get(recovery.getStart()).contains(Kind.RECOVERY));
        assertTrue(periods.boundaries().get(recovery.getEnd()).contains(Kind.RECOVERY));
        assertFalse(periods.tooltip(end).contains(Messages.LabelMaximumRecoveryDuration));

        var data = dashboardData(client);
        data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(START, end));
        var widget = new DrawdownChartWidget(WidgetFactory.DRAWDOWN_CHART.constructWidget(), data);
        var shell = new Shell(Display.getDefault());
        try
        {
            var chart = createChart(widget, shell);
            checkbox(widget).run();
            var series = singleSeries(chart);
            var x = chart.getAxisSet().getXAxis(0);
            var y = chart.getAxisSet().getYAxis(0);
            var pixels = renderPlot(chart);
            assertColorNear(pixels, x.getPixelCoordinate(START.plusDays(2).toEpochDay() + 0.5),
                            y.getPixelCoordinate(series.getYSeries()[2] / 2), new RGB(0, 128, 0));
            assertColorNear(pixels, x.getPixelCoordinate(START.plusDays(5).toEpochDay()),
                            y.getPixelCoordinate(0), new RGB(255, 0, 0));
        }
        finally
        {
            shell.dispose();
        }
    }

    @Test
    public void newHighClosesCurrentPeriodAndEmptyOrMonotonicHistoryHasNoHighlights()
    {
        var completed = DrawdownChartPeriods.of(index(client(100, 150, 130, 140, 160), PERIOD));
        assertTrue(completed.range(Kind.CURRENT).isEmpty());
        assertFalse(completed.range(Kind.DECLINE).isEmpty());
        assertTrue(completed.boundaries().get(START.plusDays(2)).contains(Kind.DECLINE));
        assertTrue(completed.boundaries().get(START.plusDays(4)).contains(Kind.DRAWDOWN));
        assertFalse(completed.tooltip(START.plusDays(2)).contains(Messages.TooltipDrawdownOverviewOngoing));
        var monotonic = DrawdownChartPeriods.of(index(client(100, 110, 125, 135, 150), PERIOD));
        assertTrue(monotonic.boundaries().isEmpty());
        assertTrue(DrawdownChartPeriods.of(index(new Client(), PERIOD)).boundaries().isEmpty());
        var oneDay = Interval.of(PERIOD.getStart(), PERIOD.getStart());
        assertTrue(DrawdownChartPeriods.of(index(client(100), oneDay)).boundaries().isEmpty());
    }

    @Test
    public void restoredChartsApplyTheSingleOptionOnFirstUpdateAndKeepOriginalSeriesAndAxes() throws IOException
    {
        var display = Display.getDefault();
        var client = client(100, 150, 140, 130, 140);
        var dashboard = new Dashboard("drawdown-chart-test");
        client.addDashboard(dashboard);
        var column = new Dashboard.Column();
        dashboard.getColumns().add(column);
        var enabled = WidgetFactory.DRAWDOWN_CHART.constructWidget();
        var off = WidgetFactory.DRAWDOWN_CHART.constructWidget();
        var key = Dashboard.Config.FLAG_HIGHLIGHT_DRAWDOWN_PERIODS.name();
        enabled.getConfiguration().put(key, "true");
        column.getWidgets().addAll(List.of(off, enabled));

        var file = folder.newFile("drawdown-chart.xml");
        ClientFactory.save(client, file);
        client = ClientFactory.load(file, null, new NullProgressMonitor());
        var saved = client.getDashboards().findFirst().orElseThrow().getColumns().get(0).getWidgets();

        var shell = new Shell(display);
        try
        {
            var data = dashboardData(client);
            var original = new DrawdownChartWidget(saved.get(0), data);
            var highlighted = new DrawdownChartWidget(saved.get(1), data);
            var plain = createChart(original, shell);
            var decorated = createChart(highlighted, shell);
            var plainSeries = singleSeries(plain);
            var decoratedSeries = singleSeries(decorated);
            assertTrue(plainSeries.isAreaEnabled());
            assertFalse(decoratedSeries.isAreaEnabled());
            assertArrayEquals(plainSeries.getXSeries(), decoratedSeries.getXSeries(), 0);
            assertArrayEquals(plainSeries.getYSeries(), decoratedSeries.getYSeries(), 0);
            assertAxes(plain, decorated);

            var toggle = checkbox(highlighted);
            assertThat(toggle.getStyle(), is(IAction.AS_CHECK_BOX));
            assertTrue(toggle.isChecked());
            toggle.run();
            assertTrue(decoratedSeries.isAreaEnabled());
            assertThat(saved.get(0).getConfiguration().containsKey(key), is(false));
            assertThat(saved.get(1).getConfiguration().get(key), is("false"));
            assertFalse(checkbox(highlighted).isChecked());
            checkbox(highlighted).run();
            assertFalse(decoratedSeries.isAreaEnabled());
            assertAxes(plain, decorated);
            plain.adjustRange();
            decorated.adjustRange();
            assertAxes(plain, decorated);
            assertArrayEquals(plainSeries.getYSeries(), singleSeries(decorated).getYSeries(), 0);

            data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(START, START.plusDays(1)));
            highlighted.update();
            assertTrue(singleSeries(decorated).isAreaEnabled());
            data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(PERIOD));
            highlighted.update();
            assertFalse(singleSeries(decorated).isAreaEnabled());
        }
        finally
        {
            shell.dispose();
        }
    }

    @Test
    public void peakMatchesTheCurrentDrawdownAndUsesTheFirstTiedHigh()
    {
        var client = client(100, 150, 100, 150, 125);
        var period = Interval.of(START, LocalDate.now().plusDays(3));
        var index = index(client, period);
        var peak = index.getDates()[DrawdownChartPeriods.peakIndex(index).orElseThrow()];
        assertThat(peak, is(START.plusDays(1)));
        assertThat(peak, is(DrawdownOverviewWidget.calculate(index).current().interval().getStart()));
        assertThat(peak, is(DrawdownChartPeriods.of(index).range(Kind.CURRENT).orElseThrow().getStart()));
        assertThat(index.getDates()[index.getDates().length - 1], is(LocalDate.now()));
        assertTrue(DrawdownChartPeriods.peakIndex(index(new Client(), PERIOD)).isEmpty());
    }

    @Test
    public void sincePeakUsesTheStartOfTheLastContinuousZeroRun()
    {
        var client = client(200, 200, 200, 100, 400, 390, 380, 500, 500, 490);
        var data = dashboardData(client);
        var ongoingEnd = START.plusDays(3);
        var completedEnd = START.plusDays(5);
        assertTrue(index(client, Interval.of(START, ongoingEnd)).getDrawdown().isMaxDrawdownOngoing());
        assertFalse(index(client, Interval.of(START, completedEnd)).getDrawdown().isMaxDrawdownOngoing());

        var widget = new DrawdownChartWidget(WidgetFactory.DRAWDOWN_CHART.constructWidget(), data);
        var shell = new Shell(Display.getDefault());
        try
        {
            data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(START, ongoingEnd));
            var chart = createChart(widget, shell);
            checkbox(widget, Messages.LabelShowDrawdownSincePeak).run();
            assertArrayEquals(new double[] { START.toEpochDay(), START.plusDays(1).toEpochDay(),
                            START.plusDays(2).toEpochDay(), ongoingEnd.toEpochDay() },
                            singleSeries(chart).getXSeries(), 0);

            data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(START, completedEnd));
            widget.update();
            assertArrayEquals(new double[] { START.plusDays(4).toEpochDay(), completedEnd.toEpochDay() },
                            singleSeries(chart).getXSeries(), 0);

            // The effective series still starts at the reporting boundary when
            // an earlier peak falls outside the reporting period.
            data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(completedEnd, START.plusDays(6)));
            widget.update();
            assertArrayEquals(new double[] { completedEnd.toEpochDay(), START.plusDays(6).toEpochDay() },
                            singleSeries(chart).getXSeries(), 0);

            var today = LocalDate.now();
            data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(START, today));
            widget.update();
            var dates = singleSeries(chart).getXSeries();
            assertEquals(START.plusDays(7).toEpochDay(), dates[0], 0);
            assertEquals(today.toEpochDay(), dates[dates.length - 1], 0);
        }
        finally
        {
            shell.dispose();
        }
    }

    @Test
    public void sincePeakAxesStayLocalForOnePointAndTinyDrawdown()
    {
        var client = client(100000, 90000, 110000, 109999, 109998, 109997, 110001, 110001, 109999);
        var data = dashboardData(client);
        var widget = new DrawdownChartWidget(WidgetFactory.DRAWDOWN_CHART.constructWidget(), data);
        var fullWidget = new DrawdownChartWidget(WidgetFactory.DRAWDOWN_CHART.constructWidget(), data);
        var shell = new Shell(Display.getDefault());
        try
        {
            var peak = START.plusDays(2);
            data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(START, peak));
            var chart = createChart(widget, shell);
            var fullChart = createChart(fullWidget, shell);
            checkbox(widget, Messages.LabelShowDrawdownSincePeak).run();
            assertArrayEquals(new double[] { peak.toEpochDay() }, singleSeries(chart).getXSeries(), 0);
            assertArrayEquals(new double[] { 0 }, singleSeries(chart).getYSeries(), 0);
            assertLocalAxes(chart, peak, peak);
            assertCroppedSuffix(chart, fullChart);
            assertZeroPointPainted(chart, peak);

            for (int days : new int[] { 1, 3 })
            {
                var end = peak.plusDays(days);
                data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(START, end));
                widget.update();
                fullWidget.update();
                assertEquals(days + 1, singleSeries(chart).getXSeries().length);
                assertTrue(singleSeries(chart).getYSeries()[1] < 0);
                assertTrue(singleSeries(chart).getYSeries()[1] > -0.001);
                assertLocalAxes(chart, peak, end);
                assertCroppedSuffix(chart, fullChart);
            }

            var lastPeak = START.plusDays(6);
            data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(START, lastPeak));
            widget.update();
            fullWidget.update();
            assertArrayEquals(new double[] { lastPeak.toEpochDay() }, singleSeries(chart).getXSeries(), 0);
            assertArrayEquals(new double[] { 0 }, singleSeries(chart).getYSeries(), 0);
            assertLocalAxes(chart, lastPeak, lastPeak);
            assertCroppedSuffix(chart, fullChart);
            assertZeroPointPainted(chart, lastPeak);

            var end = START.plusDays(7);
            data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(START, end));
            widget.update();
            fullWidget.update();
            assertArrayEquals(new double[] { lastPeak.toEpochDay(), end.toEpochDay() },
                            singleSeries(chart).getXSeries(), 0);
            assertArrayEquals(new double[] { 0, 0 }, singleSeries(chart).getYSeries(), 0);
            assertLocalAxes(chart, lastPeak, end);
            assertCroppedSuffix(chart, fullChart);

            end = START.plusDays(8);
            data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(START, end));
            widget.update();
            fullWidget.update();
            assertArrayEquals(new double[] { lastPeak.toEpochDay(), end.minusDays(1).toEpochDay(), end.toEpochDay() },
                            singleSeries(chart).getXSeries(), 0);
            assertTrue(singleSeries(chart).getYSeries()[2] < 0);
            assertLocalAxes(chart, lastPeak, end);
            assertCroppedSuffix(chart, fullChart);

            checkbox(widget, Messages.LabelShowDrawdownSincePeak).run();
            assertArrayEquals(singleSeries(fullChart).getXSeries(), singleSeries(chart).getXSeries(), 0);
            assertArrayEquals(singleSeries(fullChart).getYSeries(), singleSeries(chart).getYSeries(), 0);
            assertTrue(chart.getAxisSet().getYAxis(0).getRange().lower < -0.05);
        }
        finally
        {
            shell.dispose();
        }
    }

    private static void assertCroppedSuffix(TimelineChart chart, TimelineChart fullChart)
    {
        var full = singleSeries(fullChart);
        var cropped = singleSeries(chart);
        var values = full.getYSeries();
        int lastZero = values.length - 1;
        while (lastZero > 0 && values[lastZero] != 0)
            lastZero--;
        assertEquals(0, values[lastZero], 0);
        while (lastZero > 0 && values[lastZero - 1] == 0)
            lastZero--;
        assertArrayEquals(Arrays.copyOfRange(full.getXSeries(), lastZero, values.length), cropped.getXSeries(), 0);
        assertArrayEquals(Arrays.copyOfRange(values, lastZero, values.length), cropped.getYSeries(), 0);
    }

    private static ImageData renderPlot(TimelineChart chart)
    {
        var plot = chart.getPlotArea().getControl();
        var white = plot.getDisplay().getSystemColor(SWT.COLOR_WHITE);
        plot.setBackground(white);
        chart.getTitle().setForeground(plot.getDisplay().getSystemColor(SWT.COLOR_BLACK));
        var size = plot.getSize();
        var image = new Image(plot.getDisplay(), size.x, size.y);
        var gc = new GC(image);
        try
        {
            gc.setBackground(white);
            gc.fillRectangle(0, 0, size.x, size.y);
            var event = new Event();
            event.gc = gc;
            event.width = size.x;
            event.height = size.y;
            plot.notifyListeners(SWT.Paint, event);
            return image.getImageData();
        }
        finally
        {
            gc.dispose();
            image.dispose();
        }
    }

    private static void assertColorNear(ImageData pixels, int x, int y, RGB expected)
    {
        for (int row = Math.max(0, y - 2); row <= Math.min(pixels.height - 1, y + 2); row++)
        {
            for (int col = Math.max(0, x - 2); col <= Math.min(pixels.width - 1, x + 2); col++)
            {
                if (colorDistance(pixels.palette.getRGB(pixels.getPixel(col, row)), expected) < 70)
                    return;
            }
        }
        assertTrue("Expected curve color " + expected + " near " + x + ", " + y, false);
    }

    private static void assertZeroPointPainted(TimelineChart chart, LocalDate date)
    {
        var pixels = renderPlot(chart);
        var x = chart.getAxisSet().getXAxis(0);
        var y = chart.getAxisSet().getYAxis(0);
        assertTrue(Arrays.stream(y.getTick().getTickLabelValues()).anyMatch(value -> value == 0));
        int horizontal = x.getPixelCoordinate(date.toEpochDay());
        int vertical = y.getPixelCoordinate(0);
        assertMarkerColor(pixels.palette.getRGB(pixels.getPixel(horizontal, vertical)), new RGB(255, 0, 0));
    }

    private static void assertLocalAxes(TimelineChart chart, LocalDate first, LocalDate last)
    {
        var x = chart.getAxisSet().getXAxis(0).getRange();
        var y = chart.getAxisSet().getYAxis(0).getRange();
        assertTrue(x.lower < first.toEpochDay());
        assertTrue(x.upper > last.toEpochDay());
        assertTrue(x.lower >= first.toEpochDay() - 2);
        assertTrue(x.upper <= last.toEpochDay() + 2);
        assertTrue(y.lower <= -0.005);
        assertTrue(y.lower > -0.01);
        assertTrue(y.upper > 0 && y.upper < 0.01);
    }

    @Test
    public void restoredSincePeakChartUsesOriginalValuesKeepsThePeriodAndUpdatesItsAxes() throws IOException
    {
        var display = Display.getDefault();
        var client = client(100, 150, 60, 200, 190, 195, 198);
        var dashboard = new Dashboard("since-peak-test");
        client.addDashboard(dashboard);
        var column = new Dashboard.Column();
        dashboard.getColumns().add(column);
        var full = WidgetFactory.DRAWDOWN_CHART.constructWidget();
        var restricted = WidgetFactory.DRAWDOWN_CHART.constructWidget();
        var sincePeakKey = Dashboard.Config.FLAG_SHOW_DRAWDOWN_SINCE_PEAK.name();
        restricted.getConfiguration().put(sincePeakKey, "true");
        restricted.getConfiguration().put(Dashboard.Config.FLAG_HIGHLIGHT_DRAWDOWN_PERIODS.name(), "true");
        column.getWidgets().addAll(List.of(full, restricted));

        var file = folder.newFile("drawdown-since-peak.xml");
        ClientFactory.save(client, file);
        client = ClientFactory.load(file, null, new NullProgressMonitor());
        var saved = client.getDashboards().findFirst().orElseThrow().getColumns().get(0).getWidgets();

        var shell = new Shell(display);
        try
        {
            var data = dashboardData(client);
            var end = START.plusDays(6);
            var period = new ReportingPeriod.FromXtoY(START, end);
            data.setDefaultReportingPeriod(period);
            var fullWidget = new DrawdownChartWidget(saved.get(0), data);
            var restrictedWidget = new DrawdownChartWidget(saved.get(1), data);
            var fullChart = createChart(fullWidget, shell);
            var chart = createChart(restrictedWidget, shell);
            var fullSeries = singleSeries(fullChart);
            var slice = singleSeries(chart);
            var peak = START.plusDays(3);
            assertTrue(checkbox(restrictedWidget).isChecked());
            assertTrue(checkbox(restrictedWidget, Messages.LabelShowDrawdownSincePeak).isChecked());
            assertFalse(checkbox(fullWidget, Messages.LabelShowDrawdownSincePeak).isChecked());
            assertArrayEquals(Arrays.copyOfRange(fullSeries.getXSeries(), 3, 7), slice.getXSeries(), 0);
            assertArrayEquals(Arrays.copyOfRange(fullSeries.getYSeries(), 3, 7), slice.getYSeries(), 0);
            var x = chart.getAxisSet().getXAxis(0);
            var y = chart.getAxisSet().getYAxis(0);
            assertTrue(x.getRange().lower < peak.toEpochDay());
            assertTrue(x.getRange().upper > end.toEpochDay());
            assertTrue(y.getRange().lower > fullChart.getAxisSet().getYAxis(0).getRange().lower);
            assertTrue(y.getRange().upper >= 0);
            assertThat(restrictedWidget.get(ReportingPeriodConfig.class).getReportingPeriod(), is(period));
            assertBoundaryPixels(chart, display.getSystemColor(SWT.COLOR_WHITE), new RGB(85, 85, 85),
                            new RGB(51, 121, 197));
            assertBoundaryPixels(chart, Colors.getColor(81, 86, 88), new RGB(190, 190, 190),
                            new RGB(108, 173, 246));

            checkbox(restrictedWidget).run();
            assertTrue(singleSeries(chart).isAreaEnabled());
            assertArrayEquals(slice.getYSeries(), singleSeries(chart).getYSeries(), 0);
            checkbox(restrictedWidget, Messages.LabelShowDrawdownSincePeak).run();
            assertArrayEquals(fullSeries.getXSeries(), singleSeries(chart).getXSeries(), 0);
            assertArrayEquals(fullSeries.getYSeries(), singleSeries(chart).getYSeries(), 0);
            var originalX = fullChart.getAxisSet().getXAxis(0).getRange();
            var originalY = fullChart.getAxisSet().getYAxis(0).getRange();
            // SWTChart calculates its margins from the current plot geometry.
            assertEquals(originalX.lower, x.getRange().lower, 0.01);
            assertEquals(originalX.upper, x.getRange().upper, 0.01);
            assertEquals(originalY.lower, y.getRange().lower, 0.001);
            assertEquals(originalY.upper, y.getRange().upper, 0.001);
            checkbox(restrictedWidget).run();
            assertTrue(checkbox(restrictedWidget).isChecked());
            assertFalse(checkbox(restrictedWidget, Messages.LabelShowDrawdownSincePeak).isChecked());
            checkbox(restrictedWidget, Messages.LabelShowDrawdownSincePeak).run();
            assertTrue(checkbox(restrictedWidget).isChecked());
            assertArrayEquals(Arrays.copyOfRange(fullSeries.getYSeries(), 3, 7), singleSeries(chart).getYSeries(), 0);

            data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(START, START.plusDays(2)));
            restrictedWidget.update();
            assertTrue(x.getRange().lower < START.plusDays(1).toEpochDay());
            data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(START, peak));
            restrictedWidget.update();
            assertArrayEquals(new double[] { peak.toEpochDay() }, singleSeries(chart).getXSeries(), 0);
            assertArrayEquals(new double[] { 0 }, singleSeries(chart).getYSeries(), 0);
            assertTrue(x.getRange().lower < peak.toEpochDay() && x.getRange().upper > peak.toEpochDay());
            assertTrue(y.getRange().lower <= 0 && y.getRange().upper >= 0);
            assertThat(fullSeries.getYSeries().length, is(7));
            assertFalse(saved.get(0).getConfiguration().containsKey(sincePeakKey));
        }
        finally
        {
            shell.dispose();
        }
    }

    private static void assertBoundaryPixels(TimelineChart chart, Color background, RGB current, RGB drawdown)
    {
        var plot = chart.getPlotArea().getControl();
        plot.setBackground(background);
        var size = plot.getSize();
        var image = new Image(plot.getDisplay(), size.x, size.y);
        var gc = new GC(image);
        try
        {
            gc.setBackground(background);
            gc.fillRectangle(0, 0, size.x, size.y);
            var event = new Event();
            event.gc = gc;
            event.width = size.x;
            event.height = size.y;
            plot.notifyListeners(SWT.Paint, event);
        }
        finally
        {
            gc.dispose();
        }
        try
        {
            var pixels = image.getImageData();
            // Both starts share a date inside the padded axis. The ongoing
            // intervals have no end markers at the end of the data.
            var backdrop = plot.getBackground().getRGB();
            var axis = chart.getAxisSet().getXAxis(0);
            int left = axis.getPixelCoordinate(singleSeries(chart).getXSeries()[0]);
            int end = axis.getPixelCoordinate(singleSeries(chart).getXSeries()[singleSeries(chart).getXSeries().length - 1]);
            assertMarkerColor(pixels.palette.getRGB(pixels.getPixel(left, 2)), current);
            assertMarkerColor(pixels.palette.getRGB(pixels.getPixel(left, 8)), drawdown);
            assertTrue(colorDistance(pixels.palette.getRGB(pixels.getPixel(end, 2)), backdrop) < 40);
            assertTrue(colorDistance(pixels.palette.getRGB(pixels.getPixel(end, 8)), backdrop) < 40);
        }
        finally
        {
            image.dispose();
        }
    }

    private static void assertMarkerColor(RGB actual, RGB expected)
    {
        // A one-pixel marker can be blended when SWT scales the off-screen image.
        assertTrue("Expected a marker near " + expected + " but was " + actual, colorDistance(actual, expected) < 70);
    }

    private static int colorDistance(RGB first, RGB second)
    {
        return Math.max(Math.abs(first.red - second.red),
                        Math.max(Math.abs(first.green - second.green), Math.abs(first.blue - second.blue)));
    }

    private static TimelineChart createChart(DrawdownChartWidget widget, Shell shell)
    {
        var composite = widget.createControl(shell, new DashboardResources(shell));
        composite.setSize(520, 200);
        composite.layout(true, true);
        widget.update(widget.getUpdateTask().get());
        return (TimelineChart) Arrays.stream(composite.getChildren()).filter(TimelineChart.class::isInstance)
                        .findFirst().orElseThrow();
    }

    private static IAction checkbox(DrawdownChartWidget widget)
    {
        return checkbox(widget, Messages.LabelHighlightDrawdownPeriods);
    }

    private static IAction checkbox(DrawdownChartWidget widget, String label)
    {
        var menu = new MenuManager();
        widget.getWidgetConfigs().filter(c -> c.getLabel().startsWith(label))
                        .findFirst().orElseThrow().menuAboutToShow(menu);
        assertThat(menu.getItems().length, is(1));
        return ((ActionContributionItem) menu.getItems()[0]).getAction();
    }

    private static ILineSeries<?> singleSeries(TimelineChart chart)
    {
        var series = chart.getSeriesSet().getSeries();
        assertThat(series.length, is(1));
        return (ILineSeries<?>) series[0];
    }

    private static void assertAxes(TimelineChart plain, TimelineChart decorated)
    {
        var plainX = plain.getAxisSet().getXAxis(0).getRange();
        var decoratedX = decorated.getAxisSet().getXAxis(0).getRange();
        var plainY = plain.getAxisSet().getYAxis(0).getRange();
        var decoratedY = decorated.getAxisSet().getYAxis(0).getRange();
        assertThat(decoratedX.lower, is(plainX.lower));
        assertThat(decoratedX.upper, is(plainX.upper));
        assertThat(decoratedY.lower, is(plainY.lower));
        assertThat(decoratedY.upper, is(plainY.upper));
    }

    private static PerformanceIndex index(Client client, Interval interval)
    {
        return PerformanceIndex.forClient(client, new TestCurrencyConverter(), interval, new ArrayList<>());
    }

    private static DashboardData dashboardData(Client client)
    {
        var factory = new ExchangeRateProviderFactory(client);
        var styling = (IStylingEngine) Proxy.newProxyInstance(IStylingEngine.class.getClassLoader(),
                        new Class<?>[] { IStylingEngine.class }, (proxy, method, args) -> null);
        var data = new DashboardData(client, new PreferenceStore(), styling, factory, new DataSeriesCache(client, factory));
        data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(PERIOD));
        return data;
    }

    private static Client client(int... prices)
    {
        var client = new Client();
        client.setBaseCurrency("EUR");
        var account = new Account();
        account.setCurrencyCode("EUR");
        client.addAccount(account);
        var portfolio = new Portfolio();
        portfolio.setReferenceAccount(account);
        client.addPortfolio(portfolio);
        var security = new Security("Sample", "EUR");
        client.addSecurity(security);
        for (int day = 0; day < prices.length; day++)
            security.addPrice(new SecurityPrice(START.plusDays(day), Values.Quote.factorize(prices[day])));
        portfolio.addTransaction(new PortfolioTransaction(START.atStartOfDay(), "EUR",
                        Values.Amount.factorize(prices[0]), security, Values.Share.factorize(1),
                        PortfolioTransaction.Type.DELIVERY_INBOUND, 0, 0));
        return client;
    }
}
