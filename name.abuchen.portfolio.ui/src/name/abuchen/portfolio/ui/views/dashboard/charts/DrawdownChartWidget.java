package name.abuchen.portfolio.ui.views.dashboard.charts;

import java.text.DecimalFormat;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.function.Supplier;

import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.PaintEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swtchart.ILineSeries;
import org.eclipse.swtchart.ILineSeries.PlotSymbolType;
import org.eclipse.swtchart.Range;

import name.abuchen.portfolio.model.Dashboard.Config;
import name.abuchen.portfolio.model.Dashboard.Widget;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.snapshot.PerformanceIndex;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.util.SimpleAction;
import name.abuchen.portfolio.ui.util.chart.TimelineChart;
import name.abuchen.portfolio.ui.util.format.AxisTickPercentNumberFormat;
import name.abuchen.portfolio.ui.views.dashboard.ChartHeightConfig;
import name.abuchen.portfolio.ui.views.dashboard.ChartShowYAxisConfig;
import name.abuchen.portfolio.ui.views.dashboard.DashboardData;
import name.abuchen.portfolio.ui.views.dashboard.DashboardResources;
import name.abuchen.portfolio.ui.views.dashboard.DataSeriesConfig;
import name.abuchen.portfolio.ui.views.dashboard.DrawdownChartPeriods;
import name.abuchen.portfolio.ui.views.dashboard.ReportingPeriodConfig;
import name.abuchen.portfolio.ui.views.dashboard.WidgetConfig;
import name.abuchen.portfolio.ui.views.dashboard.WidgetDelegate;
import name.abuchen.portfolio.ui.views.dataseries.DataSeries;
import name.abuchen.portfolio.ui.views.dataseries.DataSeriesCache;
import name.abuchen.portfolio.util.Interval;
import name.abuchen.portfolio.util.TextUtil;

public class DrawdownChartWidget extends WidgetDelegate<Object>
{
    private final class HighlightConfig implements WidgetConfig
    {
        boolean isEnabled()
        {
            return Boolean.parseBoolean(getWidget().getConfiguration().get(Config.FLAG_HIGHLIGHT_DRAWDOWN_PERIODS.name()));
        }

        @Override
        public void menuAboutToShow(IMenuManager manager)
        {
            var action = new SimpleAction(Messages.LabelHighlightDrawdownPeriods, IAction.AS_CHECK_BOX, event -> {
                getWidget().getConfiguration().put(Config.FLAG_HIGHLIGHT_DRAWDOWN_PERIODS.name(),
                                Boolean.toString(!isEnabled()));
                if (lineSeries != null)
                {
                    updateHighlights();
                    chart.redraw();
                }
                getClient().touch();
            });
            action.setChecked(isEnabled());
            manager.add(action);
        }

        @Override
        public String getLabel()
        {
            return Messages.LabelHighlightDrawdownPeriods + ": " + (isEnabled() ? Messages.LabelYes : Messages.LabelNo); //$NON-NLS-1$
        }
    }

    private final class SincePeakConfig implements WidgetConfig
    {
        boolean isEnabled()
        {
            return Boolean.parseBoolean(getWidget().getConfiguration().get(Config.FLAG_SHOW_DRAWDOWN_SINCE_PEAK.name()));
        }

        @Override
        public void menuAboutToShow(IMenuManager manager)
        {
            var action = new SimpleAction(Messages.LabelShowDrawdownSincePeak, IAction.AS_CHECK_BOX, event -> {
                getWidget().getConfiguration().put(Config.FLAG_SHOW_DRAWDOWN_SINCE_PEAK.name(),
                                Boolean.toString(!isEnabled()));
                if (index != null)
                    refreshSeries();
                getClient().touch();
            });
            action.setChecked(isEnabled());
            manager.add(action);
        }

        @Override
        public String getLabel()
        {
            return Messages.LabelShowDrawdownSincePeak + ": " + (isEnabled() ? Messages.LabelYes : Messages.LabelNo); //$NON-NLS-1$
        }
    }

    private Label title;
    private TimelineChart chart;
    private DrawdownChartPainter painter;
    private ILineSeries<?> lineSeries;
    private PerformanceIndex index;
    private boolean sincePeak;
    private LocalDate[] displayedDates;
    private double[] displayedValues;
    private static final Color colorDrawdown = Display.getDefault().getSystemColor(SWT.COLOR_RED);

    public DrawdownChartWidget(Widget widget, DashboardData dashboardData)
    {
        super(widget, dashboardData);

        addConfig(new DataSeriesConfig(this, true));
        addConfig(new ReportingPeriodConfig(this));
        addConfig(new ChartShowYAxisConfig(this, true));
        addConfig(new ChartHeightConfig(this));
        addConfig(new HighlightConfig());
        addConfig(new SincePeakConfig());
    }

    @Override
    public Composite createControl(Composite parent, DashboardResources resources)
    {
        Composite container = new Composite(parent, SWT.NONE);
        GridLayoutFactory.fillDefaults().numColumns(1).margins(5, 5).applyTo(container);

        title = new Label(container, SWT.NONE);
        title.setText(TextUtil.tooltip(getWidget().getLabel()));
        GridDataFactory.fillDefaults().grab(true, false).applyTo(title);

        chart = new TimelineChart(container)
        {
            @Override
            public void adjustRange()
            {
                if (sincePeak)
                    adjustPeakRange();
                else
                    super.adjustRange();
            }

            @Override
            protected void paintTimeGrid(PaintEvent event)
            {
                if (sincePeak && displayedDates[displayedDates.length - 1].toEpochDay()
                                - displayedDates[0].toEpochDay() <= 31)
                    paintShortDateLabels(event);
                else
                    super.paintTimeGrid(event);
            }
        };
        chart.getTitle().setVisible(false);
        chart.getTitle().setText(title.getText());
        chart.getAxisSet().getYAxis(0).getTick().setVisible(get(ChartShowYAxisConfig.class).getIsShowYAxis());
        chart.getToolTip().setDefaultValueFormat(new DecimalFormat("0.##%")); //$NON-NLS-1$
        chart.getToolTip().reverseLabels(true);
        painter = new DrawdownChartPainter(chart);
        chart.getToolTip().addExtraInfo(painter::tooltip);

        int yHint = get(ChartHeightConfig.class).getPixel();
        GridDataFactory.fillDefaults().hint(SWT.DEFAULT, yHint).grab(true, false).span(2, 1).applyTo(chart);

        getDashboardData().getStylingEngine().style(chart);

        container.layout();

        return container;
    }

    @Override
    public Control getTitleControl()
    {
        return title;
    }

    @Override
    public Supplier<Object> getUpdateTask()
    {
        // just fill the cache - the chart series builder will look it up and
        // pass it directly to the chart

        DataSeriesCache cache = getDashboardData().getDataSeriesCache();

        DataSeries serie = get(DataSeriesConfig.class).getDataSeries();
        Interval interval = get(ReportingPeriodConfig.class).getReportingPeriod().toInterval(LocalDate.now());

        return () -> {
            cache.lookup(serie, interval);
            return null;
        };
    }

    @Override
    public void update(Object object)
    {
        title.setText(TextUtil.tooltip(getWidget().getLabel()));

        try
        {
            chart.suspendUpdate(true);

            get(ChartHeightConfig.class).updateGridData(chart, title.getParent());

            chart.getTitle().setText(title.getText());

            chart.getAxisSet().getYAxis(0).getTick().setFormat(new AxisTickPercentNumberFormat("0.#%")); //$NON-NLS-1$
            chart.getAxisSet().getYAxis(0).getTick().setVisible(get(ChartShowYAxisConfig.class).getIsShowYAxis());

            Interval reportingPeriod = get(ReportingPeriodConfig.class).getReportingPeriod()
                            .toInterval(LocalDate.now());

            index = getDashboardData().getDataSeriesCache()
                            .lookup(get(DataSeriesConfig.class).getDataSeries(), reportingPeriod);

            replaceSeries();
            chart.adjustRange();
        }
        finally
        {
            chart.suspendUpdate(false);
        }
        chart.redraw();
    }

    private void refreshSeries()
    {
        chart.suspendUpdate(true);
        try
        {
            replaceSeries();
            chart.adjustRange();
        }
        finally
        {
            chart.suspendUpdate(false);
        }
        chart.redraw();
    }

    private void replaceSeries()
    {
        String lineID = get(DataSeriesConfig.class).getDataSeries().getUUID() + Messages.LabelDrawdown;
        String label = Messages.LabelDrawdown + " (" + get(DataSeriesConfig.class).getDataSeries().getLabel() + ")"; //$NON-NLS-1$//$NON-NLS-2$

        for (var series : chart.getSeriesSet().getSeries())
            chart.getSeriesSet().deleteSeries(series.getId());

        var dates = index.getDates();
        var values = index.getDrawdown().getMaxDrawdownSerie();
        int start = get(SincePeakConfig.class).isEnabled() ? lastPeakIndex(dates, values) : -1;
        sincePeak = start >= 0;
        displayedDates = sincePeak ? Arrays.copyOfRange(dates, start, dates.length) : dates;
        displayedValues = sincePeak ? Arrays.copyOfRange(values, start, values.length) : values;
        lineSeries = chart.addDateSeries(lineID, displayedDates, displayedValues, colorDrawdown, label);
        boolean singlePoint = sincePeak && displayedDates.length == 1;
        if (singlePoint)
        {
            lineSeries.setSymbolType(PlotSymbolType.CIRCLE);
            lineSeries.setSymbolColor(colorDrawdown);
        }
        chart.getToolTip().showToolTipOnlyForDatesInDataSeries(singlePoint ? lineID : null);
        updateHighlights();
    }

    private int lastPeakIndex(LocalDate[] dates, double[] values)
    {
        var firstDataPoint = index.getFirstDataPoint().orElse(null);
        if (firstDataPoint == null)
            return -1;

        for (int day = dates.length - 1; day >= 0 && !dates[day].isBefore(firstDataPoint); day--)
        {
            if (values[day] == 0)
                return day;
        }
        return -1;
    }

    private void adjustPeakRange()
    {
        // SWTChart expands a constant range by half the coordinate (or by
        // one for zero). That is unsuitable for epoch days and drawdown ratios.
        double first = displayedDates[0].toEpochDay();
        double last = displayedDates[displayedDates.length - 1].toEpochDay();
        double dateMargin = Math.max(1, (last - first) * 0.02);

        double minimum = Arrays.stream(displayedValues).min().orElse(0);
        // Keep the percentage ticks readable even for a flat or tiny drawdown.
        double depth = Math.max(0.005, -minimum);
        double valueMargin = depth * 0.1;

        chart.setRedraw(false);
        try
        {
            chart.getAxisSet().getXAxis(0).setRange(new Range(first - dateMargin, last + dateMargin));
            chart.getAxisSet().getYAxis(0).setRange(new Range(-depth - valueMargin, valueMargin));
        }
        finally
        {
            chart.setRedraw(true);
        }
    }

    private void paintShortDateLabels(PaintEvent event)
    {
        // The normal monthly grid has no label when all visible dates are
        // inside a month. Use only real displayed dates in the short view.
        var axis = chart.getAxisSet().getXAxis(0);
        event.gc.setForeground(chart.getTitle().getForeground());
        int previousEnd = -5;
        int last = displayedDates.length - 1;
        String endLabel = Values.Date.format(displayedDates[last]);
        int endWidth = event.gc.textExtent(endLabel).x;
        int endX = Math.max(0, Math.min(axis.getPixelCoordinate(displayedDates[last].toEpochDay()) + 5,
                        event.width - endWidth));

        for (int i = 0; i <= last; i++)
        {
            String label = Values.Date.format(displayedDates[i]);
            int width = event.gc.textExtent(label).x;
            int x = Math.max(0, Math.min(axis.getPixelCoordinate(displayedDates[i].toEpochDay()) + 5,
                            event.width - width));
            if (x >= previousEnd + 5 && (i == 0 || i == last || x + width + 5 <= endX))
            {
                event.gc.drawText(label, x, 5, true);
                previousEnd = x + width;
            }
        }
    }

    private void updateHighlights()
    {
        var periods = get(HighlightConfig.class).isEnabled() ? DrawdownChartPeriods.of(index) : null;
        painter.update(lineSeries, displayedDates, displayedValues, periods);
    }
}
