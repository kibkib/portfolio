package name.abuchen.portfolio.ui.views.dashboard;

import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;

import name.abuchen.portfolio.model.Dashboard.Widget;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.snapshot.PerformanceIndex;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.UIConstants;
import name.abuchen.portfolio.ui.util.Colors;
import name.abuchen.portfolio.ui.util.ValueColorScheme;
import name.abuchen.portfolio.ui.util.swt.ColoredLabel;
import name.abuchen.portfolio.util.Interval;
import name.abuchen.portfolio.util.TextUtil;

public class DrawdownOverviewWidget extends WidgetDelegate<DrawdownOverviewWidget.Overview>
{
    record PeriodResult(Interval interval, double drawdown, Money netChange)
    {
    }

    record Overview(PeriodResult maximum, PeriodResult current)
    {
    }

    private record Column(Label heading, ColoredLabel primary, ColoredLabel secondary)
    {
        void setTooltip(String tooltip)
        {
            heading.setToolTipText(tooltip);
            primary.setToolTipText(tooltip);
            secondary.setToolTipText(tooltip);
        }
    }

    private Label title;
    private Column peak;
    private Column maximum;
    private Column current;

    public DrawdownOverviewWidget(Widget widget, DashboardData dashboardData)
    {
        super(widget, dashboardData);
        addConfig(new DataSeriesConfig(this, false));
        addConfig(new ReportingPeriodConfig(this));
    }

    @Override
    public Composite createControl(Composite parent, DashboardResources resources)
    {
        var container = new Composite(parent, SWT.NONE);
        container.setBackground(parent.getBackground());
        container.setData(UIConstants.CSS.CLASS_NAME, getContainerCssClassNames());
        GridLayoutFactory.fillDefaults().margins(5, 5).numColumns(3).spacing(8, 2).applyTo(container);

        title = new Label(container, SWT.NONE);
        title.setBackground(container.getBackground());
        title.setData(UIConstants.CSS.CLASS_NAME, UIConstants.CSS.TITLE);
        title.setText(TextUtil.tooltip(getWidget().getLabel()));
        GridDataFactory.fillDefaults().grab(true, false).span(3, 1).applyTo(title);

        var headings = List.of(createHeading(container, Messages.LabelPerformancePeak),
                        createHeading(container, Messages.LabelMaxDrawdown),
                        createHeading(container, Messages.LabelCurrentDrawdown));
        var primary = createValueRow(container);
        var secondary = createValueRow(container);
        for (var label : primary)
            label.setData(UIConstants.CSS.CLASS_NAME, UIConstants.CSS.KPI);

        peak = new Column(headings.get(0), primary.get(0), secondary.get(0));
        maximum = new Column(headings.get(1), primary.get(1), secondary.get(1));
        current = new Column(headings.get(2), primary.get(2), secondary.get(2));
        return container;
    }

    private static Label createHeading(Composite parent, String text)
    {
        var label = new Label(parent, SWT.WRAP);
        label.setText(text);
        label.setBackground(parent.getBackground());
        GridDataFactory.fillDefaults().align(SWT.FILL, SWT.END).grab(true, false).minSize(0, SWT.DEFAULT)
                        .applyTo(label);
        return label;
    }

    private static List<ColoredLabel> createValueRow(Composite parent)
    {
        var labels = List.of(new ColoredLabel(parent, SWT.NONE), new ColoredLabel(parent, SWT.NONE),
                        new ColoredLabel(parent, SWT.NONE));
        for (var label : labels)
        {
            label.setBackground(parent.getBackground());
            GridDataFactory.fillDefaults().applyTo(label);
        }
        return labels;
    }

    @Override
    public Control getTitleControl()
    {
        return title;
    }

    @Override
    public Supplier<Overview> getUpdateTask()
    {
        return () -> {
            var series = get(DataSeriesConfig.class).getDataSeries();
            var period = get(ReportingPeriodConfig.class).getReportingPeriod().toInterval(LocalDate.now());
            return calculate(getDashboardData().calculate(series, period));
        };
    }

    static Overview calculate(PerformanceIndex index)
    {
        var dates = index.getDates();
        if (dates.length == 0 || index.getFirstDataPoint().isEmpty())
            return null;

        var accumulated = index.getAccumulatedPercentage();
        double highWatermark = Double.NEGATIVE_INFINITY;
        int peakDay = 0;
        for (int day = 0; day < accumulated.length; day++)
        {
            // Match the standalone widget's first occurrence of a tied peak.
            if (accumulated[day] > highWatermark)
            {
                highWatermark = accumulated[day];
                peakDay = day;
            }
        }

        var drawdown = index.getDrawdown();
        var maximumInterval = drawdown.getIntervalOfMaxDrawdown();
        int lastDay = dates.length - 1;
        var currentInterval = Interval.of(dates[peakDay], dates[lastDay]);

        double finalValue = index.getFinalAccumulatedPercentage();
        // Match the standalone widget's positive-high-watermark rule.
        double currentDrawdown = 0.0;
        if (highWatermark > 0 && finalValue < highWatermark)
        {
            double peakValue = 1 + highWatermark;
            currentDrawdown = -(peakValue - (1 + finalValue)) / peakValue;
        }

        // subtract the delta at the opening boundary to exclude earlier gains
        // and transfers, just as a standalone period of (start, end] does
        long[] delta = index.calculateDelta();
        String currency = index.getCurrency();
        int maximumStart = Arrays.binarySearch(dates, maximumInterval.getStart());
        int maximumEnd = Arrays.binarySearch(dates, maximumInterval.getEnd());
        return new Overview(
                        new PeriodResult(maximumInterval, drawdown.getMaxDrawdown(),
                                        Money.of(currency, delta[maximumEnd] - delta[maximumStart])),
                        new PeriodResult(currentInterval, currentDrawdown,
                                        Money.of(currency, delta[lastDay] - delta[peakDay])));
    }

    static double displayedDrawdown(double value)
    {
        return value == 0.0 ? 0.0 : -Math.abs(value);
    }

    @Override
    public void update(Overview overview)
    {
        title.setText(TextUtil.tooltip(getWidget().getLabel()));
        if (overview == null)
        {
            for (var column : List.of(peak, maximum, current))
            {
                setNeutral(column.primary(), Messages.LabelNotAvailable);
                setNeutral(column.secondary(), Messages.LabelNotAvailable);
                column.setTooltip(Messages.LabelNotAvailable);
            }
            return;
        }

        var shortDate = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT);
        var longDate = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG);
        var currentInterval = overview.current().interval();
        var days = MessageFormat.format(Messages.LabelXDays, currentInterval.getDays());
        setNeutral(peak.primary(), shortDate.format(currentInterval.getStart()));
        setNeutral(peak.secondary(), days);
        peak.setTooltip(detail(Messages.LabelPerformancePeak, longDate.format(currentInterval.getStart()))
                        + "\n" + detail(Messages.LabelCurrentDrawdownDuration, days)); //$NON-NLS-1$

        updateDrawdown(maximum, overview.maximum(), Messages.LabelMaxDrawdown, longDate);
        updateDrawdown(current, overview.current(), Messages.LabelCurrentDrawdown, longDate);
    }

    private void updateDrawdown(Column column, PeriodResult result, String heading, DateTimeFormatter longDate)
    {
        var scheme = ValueColorScheme.current();
        double loss = displayedDrawdown(result.drawdown());
        String percentage = Double.isFinite(loss) ? Values.Percent2.format(loss) : Messages.LabelNotAvailable;
        setNeutral(column.primary(), percentage);
        if (Double.isFinite(loss) && loss < 0.0)
            column.primary().setTextColor(scheme.negativeForeground());

        var money = result.netChange();
        String amount = Values.Money.format(money, getClient().getBaseCurrency());
        column.secondary().setText(amount);
        column.secondary().setTextColor(money.isNegative() ? scheme.negativeForeground() : scheme.positiveForeground());

        var interval = result.interval();
        var range = MessageFormat.format(Messages.LabelDateXToY, longDate.format(interval.getStart()),
                        longDate.format(interval.getEnd()));
        column.setTooltip(range + "\n" + detail(heading, percentage) + "\n" //$NON-NLS-1$ //$NON-NLS-2$
                        + detail(Messages.LabelDelta, amount));
    }

    private static void setNeutral(ColoredLabel label, String text)
    {
        label.setText(text);
        label.setTextColor(Colors.theme().defaultForeground());
    }

    private static String detail(String label, String value)
    {
        return MessageFormat.format(Messages.LabelColonSeparated, label, value);
    }
}
