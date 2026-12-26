package name.abuchen.portfolio.ui.views.dashboard;

import java.text.MessageFormat;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;

import name.abuchen.portfolio.model.Dashboard.Config;
import name.abuchen.portfolio.model.Dashboard.Widget;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.snapshot.PerformanceIndex;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.UIConstants;
import name.abuchen.portfolio.ui.util.Colors;
import name.abuchen.portfolio.ui.util.SimpleAction;
import name.abuchen.portfolio.ui.util.ValueColorScheme;
import name.abuchen.portfolio.ui.util.swt.ColoredLabel;
import name.abuchen.portfolio.ui.views.dataseries.CurrencyPerformanceSeries.Metric;
import name.abuchen.portfolio.ui.views.dataseries.DataSeries;
import name.abuchen.portfolio.util.Interval;
import name.abuchen.portfolio.util.TextUtil;

public class DrawdownOverviewWidget extends WidgetDelegate<DrawdownOverviewWidget.Overview>
{
    record PeriodResult(Interval interval, double drawdown, Money netChange)
    {
    }

    record Duration(Interval interval, boolean ongoing)
    {
    }

    record Overview(PeriodResult maximum, PeriodResult current, List<Duration> durations, Money valueAtPeak,
                    Money currentCurrencyEffect)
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

    static final class DurationConfig implements WidgetConfig
    {
        private final DrawdownOverviewWidget widget;

        DurationConfig(DrawdownOverviewWidget widget)
        {
            this.widget = widget;
        }

        boolean isVisible()
        {
            return Boolean.parseBoolean(widget.getWidget().getConfiguration()
                            .get(Config.FLAG_SHOW_DRAWDOWN_DURATIONS.name()));
        }

        void setVisible(boolean visible)
        {
            widget.getWidget().getConfiguration().put(Config.FLAG_SHOW_DRAWDOWN_DURATIONS.name(),
                            Boolean.toString(visible));
            if (!widget.durationControls.isEmpty())
            {
                widget.applyDurationVisibility(visible);
                var container = widget.title.getParent();
                var dashboard = container.getParent().getParent();
                dashboard.layout(true, true);
                if (dashboard.getData(DashboardView.VIEW_KEY) instanceof DashboardView view)
                    view.updateScrolledCompositeMinSize();
            }
            widget.getClient().touch();
        }

        @Override
        public void menuAboutToShow(IMenuManager manager)
        {
            var action = new SimpleAction(Messages.LabelShowDrawdownDurations, IAction.AS_CHECK_BOX,
                            a -> setVisible(!isVisible()));
            action.setChecked(isVisible());
            manager.add(action);
        }

        @Override
        public String getLabel()
        {
            return detail(Messages.LabelShowDrawdownDurations, isVisible() ? Messages.LabelYes : Messages.LabelNo);
        }
    }

    private List<Label> durationHeadings = List.of();
    private List<ColoredLabel> durationValues = List.of();
    private List<Control> durationControls = List.of();
    private List<ColoredLabel> valueLabels = List.of();
    private Label title;
    private Column peak;
    private Column maximum;
    private Column current;

    public DrawdownOverviewWidget(Widget widget, DashboardData dashboardData)
    {
        super(widget, dashboardData);
        addConfig(new DataSeriesConfig(this, false));
        addConfig(new ReportingPeriodConfig(this));
        addConfig(new DurationConfig(this));
        addConfig(new DrawdownCurrencyConfig(this));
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

        durationHeadings = List.of(createHeading(container, Messages.LabelMaxDeclineDurationShort),
                        createHeading(container, Messages.LabelMaxDrawdownDurationShort),
                        createHeading(container, Messages.LabelMaxRecoveryDurationShort));
        for (Label heading : durationHeadings)
            ((GridData) heading.getLayoutData()).verticalIndent = 3;
        durationValues = createValueRow(container);
        for (var label : durationValues)
            label.setData(UIConstants.CSS.CLASS_NAME, UIConstants.CSS.KPI);
        durationControls = Stream.concat(durationHeadings.stream(), durationValues.stream())
                        .map(Control.class::cast).toList();
        valueLabels = Stream.of(primary, secondary, durationValues).flatMap(List::stream).toList();
        applyDurationVisibility(get(DurationConfig.class).isVisible());
        return container;
    }

    private void applyDurationVisibility(boolean visible)
    {
        for (Control control : durationControls)
        {
            ((GridData) control.getLayoutData()).exclude = !visible;
            control.setVisible(visible);
        }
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
            var data = getDashboardData();
            var actual = data.calculate(series, period);
            var currency = get(DrawdownCurrencyConfig.class);
            if (!currency.isEnabled())
                return calculate(actual);

            if (actual.getFirstDataPoint().isEmpty())
                return null;

            // Both measures use the same period-scoped index, including its closing rates.
            return calculate(currency.calculateIndex(series, period), actual,
                            interval -> netChange(interval, Metric.ABSOLUTE, series, actual.getCurrency()),
                            interval -> netChange(interval, Metric.ABSOLUTE_EFFECT, series, actual.getCurrency()));
        };
    }

    private Money netChange(Interval interval, Metric metric, DataSeries series, String currency)
    {
        if (interval.getDays() == 0)
            return Money.of(currency, 0);

        return getDashboardData().getDataSeriesCache().lookupCurrency(series, interval).amount(metric);
    }

    static Overview calculate(PerformanceIndex index)
    {
        var dates = index.getDates();
        if (dates.length == 0 || index.getFirstDataPoint().isEmpty())
            return null;

        long[] delta = index.calculateDelta();
        return calculate(index, index, interval -> {
            // Subtract the opening cumulative gain to match a standalone period of (start, end].
            int start = Arrays.binarySearch(dates, interval.getStart());
            int end = Arrays.binarySearch(dates, interval.getEnd());
            return Money.of(index.getCurrency(), delta[end] - delta[start]);
        }, null);
    }

    private static Overview calculate(PerformanceIndex index, PerformanceIndex actual, Function<Interval, Money> netChange,
                    Function<Interval, Money> currencyEffect)
    {
        var dates = index.getDates();
        var firstDataPoint = index.getFirstDataPoint();
        if (dates.length == 0 || firstDataPoint.isEmpty())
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

        var durations = firstDataPoint.orElseThrow().isBefore(dates[lastDay])
                        ? List.of(new Duration(drawdown.getMaxDeclineDuration(), drawdown.isMaxDeclineOngoing()),
                                        new Duration(drawdown.getMaxDrawdownDuration(), drawdown.isMaxDrawdownOngoing()),
                                        new Duration(drawdown.getLongestRecoveryTime(), drawdown.isRecoveryOngoing()))
                        : List.<Duration>of();
        int valuationDay = Arrays.binarySearch(actual.getDates(), dates[peakDay]);
        return new Overview(
                        new PeriodResult(maximumInterval, drawdown.getMaxDrawdown(), netChange.apply(maximumInterval)),
                        new PeriodResult(currentInterval, currentDrawdown, netChange.apply(currentInterval)), durations,
                        Money.of(actual.getCurrency(), actual.getTotals()[valuationDay]),
                        currencyEffect != null ? currencyEffect.apply(currentInterval) : null);
    }

    static double displayedDrawdown(double value)
    {
        return value == 0.0 ? 0.0 : -Math.abs(value);
    }

    @Override
    public void update(Overview overview)
    {
        title.setText(TextUtil.tooltip(getWidget().getLabel()));
        updateValues(overview);

        // A new ColoredLabel measures zero until its text arrives. Redrawing
        // it does not replace the bounds assigned by the first grid layout.
        Control[] changed = valueLabels.stream().filter(Control::getVisible).toArray(Control[]::new);
        title.getParent().getParent().layout(changed);
    }

    private void updateValues(Overview overview)
    {
        updateDurations(overview == null ? List.of() : overview.durations());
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

        var longDate = DrawdownTooltip.dates();
        var currentInterval = overview.current().interval();
        var days = MessageFormat.format(Messages.LabelXDays, currentInterval.getDays());
        setNeutral(peak.primary(), Values.Date.format(currentInterval.getStart()));
        String peakValue = Values.Money.format(overview.valueAtPeak(), getClient().getBaseCurrency());
        setNeutral(peak.secondary(), days + ", " + peakValue); //$NON-NLS-1$
        peak.setTooltip(detail(Messages.LabelPerformancePeak, longDate.format(currentInterval.getStart()))
                        + "\n" + detail(Messages.LabelCurrentDrawdownDuration, days) //$NON-NLS-1$
                        + "\n" + detail(Messages.TooltipDrawdownValueAtPeak, peakValue)); //$NON-NLS-1$

        updateDrawdown(maximum, overview.maximum(), Messages.LabelMaxDrawdown, null);
        updateDrawdown(current, overview.current(), Messages.LabelCurrentDrawdown, overview.currentCurrencyEffect());
    }

    private void updateDurations(List<Duration> durations)
    {
        var titles = List.of(Messages.LabelMaximumDeclineDuration, Messages.LabelMaximumDrawdownDuration,
                        Messages.LabelMaximumRecoveryDuration);
        for (int i = 0; i < titles.size(); i++)
        {
            String value = Messages.LabelNotAvailable;
            String tooltip = titles.get(i) + "\n" + value; //$NON-NLS-1$
            if (!durations.isEmpty())
            {
                var duration = durations.get(i);
                value = DrawdownTooltip.days(duration.interval().getDays());
                tooltip = titles.get(i) + "\n" + DrawdownTooltip.range(duration.interval()); //$NON-NLS-1$
                if (duration.ongoing())
                    tooltip += "\n" + Messages.TooltipDrawdownOverviewOngoing; //$NON-NLS-1$
            }
            setNeutral(durationValues.get(i), value);
            durationValues.get(i).setToolTipText(tooltip);
            durationHeadings.get(i).setToolTipText(tooltip);
        }
    }

    private void updateDrawdown(Column column, PeriodResult result, String heading, Money currencyEffect)
    {
        var scheme = ValueColorScheme.current();
        double loss = displayedDrawdown(result.drawdown());
        boolean available = Double.isFinite(loss);
        String percentage = available ? Values.Percent2.format(loss) : Messages.LabelNotAvailable;
        column.primary().setText(percentage);
        column.primary().setTextColor(available && loss < 0.0 ? Colors.theme().redForeground()
                        : Colors.theme().defaultForeground());

        var money = result.netChange();
        String amount = Values.Money.format(money, getClient().getBaseCurrency());
        column.secondary().setText(amount);
        column.secondary().setTextColor(money.isNegative() ? scheme.negativeForeground() : scheme.positiveForeground());

        var range = DrawdownTooltip.range(result.interval());
        boolean neutral = get(DrawdownCurrencyConfig.class).isEnabled();
        String tooltip = range + "\n" + detail(heading, percentage) + "\n" //$NON-NLS-1$ //$NON-NLS-2$
                        + detail(neutral ? Messages.LabelCurrencyNeutralNetPerformance : Messages.LabelDelta, amount);
        if (neutral && currencyEffect != null)
        {
            String currency = getClient().getBaseCurrency();
            tooltip += "\n" + detail(Messages.LabelCurrencyEffectAbsolute, Values.Money.format(currencyEffect, currency)); //$NON-NLS-1$
            tooltip += "\n" + detail(Messages.TooltipDrawdownNetPerformanceIncludingFx, //$NON-NLS-1$
                            Values.Money.format(money.add(currencyEffect), currency));
        }
        column.setTooltip(tooltip);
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
