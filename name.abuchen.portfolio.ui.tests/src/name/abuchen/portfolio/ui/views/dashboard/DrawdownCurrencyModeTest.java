package name.abuchen.portfolio.ui.views.dashboard;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.number.IsCloseTo.closeTo;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.Arrays;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.e4.ui.services.IStylingEngine;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import name.abuchen.portfolio.model.Account;
import name.abuchen.portfolio.model.AccountTransaction;
import name.abuchen.portfolio.model.BuySellEntry;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.ClientFactory;
import name.abuchen.portfolio.model.Dashboard;
import name.abuchen.portfolio.model.Portfolio;
import name.abuchen.portfolio.model.PortfolioTransaction;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.snapshot.ReportingPeriod;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.util.chart.TimelineChart;
import name.abuchen.portfolio.ui.util.swt.ColoredLabel;
import name.abuchen.portfolio.ui.views.dashboard.charts.DrawdownChartWidget;
import name.abuchen.portfolio.ui.views.dataseries.CurrencyPerformanceSeries.Metric;
import name.abuchen.portfolio.ui.views.dataseries.DataSeries;
import name.abuchen.portfolio.ui.views.dataseries.DataSeriesCache;
import name.abuchen.portfolio.util.Interval;

@SuppressWarnings("nls")
public class DrawdownCurrencyModeTest
{
    private static final LocalDate START = LocalDate.of(2023, 1, 1);
    private static final double TOLERANCE = 1e-10;

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Before
    public void initializeDisplay()
    {
        Display.getDefault();
    }

    @Test
    public void actualAndNeutralPeaksDifferAndNeutralDrawdownMatchesTheChart()
    {
        var fixture = fixture("CZK", new int[] { 20, 20, 40, 25, 30 }, 100, 150, 90, 120, 110);
        var data = dashboardData(fixture.client());
        var period = period(0, 4);
        var widget = neutralWidget(data);
        var series = widget.get(DataSeriesConfig.class).getDataSeries();
        var actual = DrawdownOverviewWidget.calculate(data.calculate(series, period));
        var neutral = widget.getUpdateTask().get();

        assertThat(actual.current().interval(), is(period(2, 4)));
        assertThat(actual.valueAtPeak(), is(amount("CZK", 3600)));
        assertThat(neutral.current().interval(), is(period(1, 4)));
        assertThat(neutral.maximum().interval(), is(period(1, 2)));
        assertThat(neutral.valueAtPeak(), is(amount("CZK", 3000)));
        assertThat(neutral.maximum().netChange(), is(amount("CZK", -2400)));
        assertThat(neutral.current().netChange(), is(amount("CZK", -1200)));
        var currentInterval = neutral.current().interval();
        var standaloneDelta = data.calculate(series, currentInterval).calculateDelta();
        var actualNetChange = Money.of("CZK", standaloneDelta[standaloneDelta.length - 1]);
        assertThat(neutral.currentCurrencyEffect(), is(amount("CZK", 1500)));
        assertThat(neutral.current().netChange().add(neutral.currentCurrencyEffect()), is(actualNetChange));
        assertThat(actualNetChange, is(amount("CZK", 300)));
        assertCurrentTooltip(widget, data, neutral);
        assertStandaloneAmounts(data, series, neutral);

        var values = data.getDataSeriesCache().lookupCurrency(series, period).series(Metric.TTWROR).values();
        assertThat(Arrays.stream(values).max().orElseThrow(), is(values[1]));
        assertThat(neutral.maximum().drawdown(), closeTo(1 - (1 + values[2]) / (1 + values[1]), TOLERANCE));
        assertThat(neutral.current().drawdown(), closeTo((1 + values[4]) / (1 + values[1]) - 1, TOLERANCE));

        fixture.client().setBaseCurrency("USD");
        var inUsd = neutralWidget(dashboardData(fixture.client())).getUpdateTask().get();
        assertThat(inUsd.current().interval(), is(neutral.current().interval()));
        assertThat(inUsd.maximum().interval(), is(neutral.maximum().interval()));
        assertThat(inUsd.durations(), is(neutral.durations()));
        assertThat(inUsd.current().drawdown(), closeTo(neutral.current().drawdown(), TOLERANCE));
        assertThat(inUsd.maximum().drawdown(), closeTo(neutral.maximum().drawdown(), TOLERANCE));
        assertThat(inUsd.valueAtPeak(), is(amount("USD", 150)));
    }

    @Test
    public void agreesWithStandardWidgetWithoutFxThroughDepositsWithdrawalsAndTrades()
    {
        var fixture = fixture("USD", null, 100, 150, 90, 120, 200);
        fixture.transfer(2, 200, AccountTransaction.Type.DEPOSIT);
        fixture.trade(2, 90, PortfolioTransaction.Type.BUY);
        fixture.trade(3, 120, PortfolioTransaction.Type.SELL);
        fixture.transfer(3, 50, AccountTransaction.Type.REMOVAL);
        var data = dashboardData(fixture.client());
        var widget = neutralWidget(data);
        var series = widget.get(DataSeriesConfig.class).getDataSeries();

        data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(period(0, 3)));
        var duringDrawdown = widget.getUpdateTask().get();
        assertMatchesStandardWithoutCurrencyEffect(duringDrawdown, DrawdownOverviewWidget.calculate(data.calculate(series, period(0, 3))));
        assertThat(duringDrawdown.maximum().interval(), is(period(1, 2)));
        assertThat(duringDrawdown.maximum().netChange(), is(amount("USD", -60)));
        assertThat(duringDrawdown.current().netChange(), is(amount("USD", 0)));
        assertStandaloneAmounts(data, series, duringDrawdown);

        data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(period(0, 4)));
        var recovered = widget.getUpdateTask().get();
        assertMatchesStandardWithoutCurrencyEffect(recovered, DrawdownOverviewWidget.calculate(data.calculate(series, period(0, 4))));
        assertThat(recovered.current().interval(), is(period(4, 4)));
        assertThat(recovered.current().drawdown(), is(0.0));
        assertThat(recovered.current().netChange(), is(amount("USD", 0)));
    }

    @Test
    public void restoresHistoricalPeriodSelectedSeriesLabelAndDurationRow() throws IOException
    {
        var fixture = fixture("CZK", new int[] { 20, 20, 40, 25, 30 }, 100, 150, 90, 120, 110);
        fixture.transfer(1, 400, AccountTransaction.Type.DEPOSIT);
        var widget = WidgetFactory.DRAWDOWN_OVERVIEW.constructWidget();
        enableCurrencyMode(widget);
        widget.setLabel("My drawdown");
        widget.getConfiguration().put(Dashboard.Config.DATA_SERIES.name(), "Portfolio" + fixture.portfolio().getUUID());
        widget.getConfiguration().put(Dashboard.Config.REPORTING_PERIOD.name(),
                        new ReportingPeriod.FromXtoY(START, START.plusDays(2)).getCode());
        widget.getConfiguration().put(Dashboard.Config.FLAG_SHOW_DRAWDOWN_DURATIONS.name(), "true");
        var board = new Dashboard("Risk");
        var column = new Dashboard.Column();
        column.getWidgets().add(widget);
        var chart = WidgetFactory.DRAWDOWN_CHART.constructWidget();
        enableCurrencyMode(chart);
        column.getWidgets().add(chart);
        column.getWidgets().add(WidgetFactory.DRAWDOWN_CHART.constructWidget());
        board.getColumns().add(column);
        fixture.client().addDashboard(board);

        var file = folder.newFile("risk.xml");
        ClientFactory.save(fixture.client(), file);
        var client = ClientFactory.load(file, null, new NullProgressMonitor());
        var stored = client.getDashboards().findFirst().orElseThrow().getColumns().get(0).getWidgets();
        var data = dashboardData(client);
        var delegate = (DrawdownOverviewWidget) WidgetFactory.DRAWDOWN_OVERVIEW.constructDelegate(stored.get(0), data);
        assertTrue(delegate.get(DrawdownCurrencyConfig.class).isEnabled());
        assertTrue(WidgetFactory.DRAWDOWN_CHART.constructDelegate(stored.get(1), data).get(DrawdownCurrencyConfig.class).isEnabled());
        assertFalse(WidgetFactory.DRAWDOWN_CHART.constructDelegate(stored.get(2), data).get(DrawdownCurrencyConfig.class).isEnabled());
        assertThat(delegate.getWidget().getLabel(), is("My drawdown"));
        assertThat(delegate.get(DrawdownOverviewWidget.DurationConfig.class).isVisible(), is(true));
        assertThat(delegate.get(DataSeriesConfig.class).getDataSeries().getType(), is(DataSeries.Type.PORTFOLIO));

        var result = delegate.getUpdateTask().get();
        assertThat(result.current().interval(), is(period(1, 2)));
        assertThat(result.valueAtPeak(), is(amount("CZK", 3000)));
    }

    @Test
    public void togglesChartCurveHighlightsAndLastPeakWhileRespectingWidgetTitles()
    {
        // An initial drawdown separates the later zero runs from the opening date.
        var fixture = fixture("CZK", new int[] { 20, 20, 12, 40, 25, 30 }, 100, 80, 150, 90, 120, 110);
        var data = dashboardData(fixture.client());
        data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(period(0, 5)));
        var delegate = (DrawdownChartWidget) WidgetFactory.DRAWDOWN_CHART.constructNewWidget(data);
        var other = WidgetFactory.DRAWDOWN_CHART.constructNewWidget(data);
        var config = delegate.get(DrawdownCurrencyConfig.class);
        delegate.getWidget().getConfiguration().put(Dashboard.Config.FLAG_SHOW_DRAWDOWN_SINCE_PEAK.name(), "true");
        delegate.getWidget().getConfiguration().put(Dashboard.Config.FLAG_HIGHLIGHT_DRAWDOWN_PERIODS.name(), "true");

        var shell = new Shell(Display.getDefault());
        try
        {
            var control = delegate.createControl(shell, new DashboardResources(shell));
            control.setSize(520, 200);
            control.layout(true, true);
            var chart = Arrays.stream(control.getChildren()).filter(TimelineChart.class::isInstance)
                            .map(TimelineChart.class::cast).findFirst().orElseThrow();
            delegate.update();
            assertThat(chart.getSeriesSet().getSeries()[0].getXSeries()[0], is((double) START.plusDays(3).toEpochDay()));

            var menu = new MenuManager();
            config.menuAboutToShow(menu);
            var toggle = ((ActionContributionItem) menu.getItems()[0]).getAction();
            assertFalse(toggle.isChecked());
            toggle.run();

            assertTrue(config.isEnabled());
            assertFalse(other.get(DrawdownCurrencyConfig.class).isEnabled());
            assertThat(delegate.getWidget().getLabel(), is(delegate.getDefaultLabel()));
            assertTrue(delegate.getWidget().getLabel().contains(Messages.LabelDrawdownExcludingFx));
            var line = chart.getSeriesSet().getSeries()[0];
            assertThat(line.getXSeries()[0], is((double) START.plusDays(2).toEpochDay()));
            assertThat(line.getYSeries()[1], closeTo(-0.4, TOLERANCE));
            var highlights = DrawdownChartPeriods.of(delegate.getUpdateTask().get());
            assertThat(highlights.range(DrawdownChartPeriods.Kind.CURRENT).orElseThrow(), is(period(2, 5)));
            assertTrue(highlights.boundaries().containsKey(START.plusDays(2)));

            delegate.getWidget().setLabel("My chart");
            toggle.run();
            assertFalse(config.isEnabled());
            assertThat(delegate.getWidget().getLabel(), is("My chart"));
            toggle.run();
            assertThat(delegate.getWidget().getLabel(), is("My chart"));
            var labels = new MenuManager();
            labels.add(new Separator(DashboardView.INFO_MENU_GROUP_NAME));
            delegate.get(LabelConfig.class).menuAboutToShow(labels);
            Arrays.stream(labels.getItems()).filter(ActionContributionItem.class::isInstance)
                            .map(ActionContributionItem.class::cast).map(ActionContributionItem::getAction)
                            .filter(action -> Messages.MenuResetLabel.equals(action.getText())).findFirst().orElseThrow().run();
            assertThat(delegate.getWidget().getLabel(), is(delegate.getDefaultLabel()));
            assertTrue(delegate.getWidget().getLabel().contains(Messages.LabelDrawdownExcludingFx));
        }
        finally
        {
            shell.dispose();
        }
    }

    private static void assertMatchesStandardWithoutCurrencyEffect(DrawdownOverviewWidget.Overview neutral,
                    DrawdownOverviewWidget.Overview standard)
    {
        assertThat(neutral.maximum(), is(standard.maximum()));
        assertThat(neutral.current(), is(standard.current()));
        assertThat(neutral.durations(), is(standard.durations()));
        assertThat(neutral.valueAtPeak(), is(standard.valueAtPeak()));
        assertThat(neutral.currentCurrencyEffect(), is(amount("USD", 0)));
    }

    private static void assertCurrentTooltip(DrawdownOverviewWidget widget, DashboardData data,
                    DrawdownOverviewWidget.Overview overview)
    {
        var shell = new Shell(Display.getDefault());
        try
        {
            var control = widget.createControl(shell, new DashboardResources(shell));
            widget.update(overview);
            var values = Arrays.stream(control.getChildren()).filter(ColoredLabel.class::isInstance)
                            .map(ColoredLabel.class::cast).toList();
            var tooltip = values.get(2).getToolTipText();
            assertTrue(tooltip.contains(Messages.LabelCurrencyNeutralNetPerformance));
            assertTrue(tooltip.contains(Messages.LabelCurrencyEffectAbsolute));
            assertTrue(tooltip.contains(Messages.TooltipDrawdownNetPerformanceIncludingFx));
            for (int value : new int[] { -1200, 1500, 300 })
                assertTrue(tooltip.contains(Values.Money.format(amount("CZK", value), "CZK")));
            assertFalse(values.get(1).getToolTipText().contains(Messages.LabelCurrencyEffectAbsolute));

            var original = new DrawdownOverviewWidget(WidgetFactory.DRAWDOWN_OVERVIEW.constructWidget(), data);
            var originalControl = original.createControl(shell, new DashboardResources(shell));
            original.update(original.getUpdateTask().get());
            var originalCurrent = Arrays.stream(originalControl.getChildren()).filter(ColoredLabel.class::isInstance)
                            .map(ColoredLabel.class::cast).skip(2).findFirst().orElseThrow().getToolTipText();
            assertTrue(originalCurrent.contains(Messages.LabelDelta));
            assertFalse(originalCurrent.contains(Messages.LabelCurrencyEffectAbsolute));
            assertFalse(originalCurrent.contains(Messages.TooltipDrawdownNetPerformanceIncludingFx));
        }
        finally
        {
            shell.dispose();
        }
    }

    private static void assertStandaloneAmounts(DashboardData data, DataSeries series, DrawdownOverviewWidget.Overview overview)
    {
        for (var loss : new DrawdownOverviewWidget.PeriodResult[] { overview.maximum(), overview.current() })
        {
            var standalone = data.getDataSeriesCache().lookupCurrency(series, loss.interval()).amount(Metric.ABSOLUTE);
            assertThat(loss.netChange(), is(standalone));
        }
    }

    private static DrawdownOverviewWidget neutralWidget(DashboardData data)
    {
        var widget = WidgetFactory.DRAWDOWN_OVERVIEW.constructWidget();
        enableCurrencyMode(widget);
        return new DrawdownOverviewWidget(widget, data);
    }

    private static void enableCurrencyMode(Dashboard.Widget widget)
    {
        widget.getConfiguration().put(Dashboard.Config.FLAG_EXCLUDE_DRAWDOWN_FX.name(), "true");
    }

    private static DashboardData dashboardData(Client client)
    {
        var factory = new ExchangeRateProviderFactory(client);
        var styling = (IStylingEngine) Proxy.newProxyInstance(IStylingEngine.class.getClassLoader(),
                        new Class<?>[] { IStylingEngine.class }, (proxy, method, args) -> null);
        var data = new DashboardData(client, new PreferenceStore(), styling, factory, new DataSeriesCache(client, factory));
        data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(START, START.plusDays(4)));
        return data;
    }

    private static Money amount(String currency, int amount)
    {
        return Money.of(currency, Values.Amount.factorize(amount));
    }

    private static Interval period(int start, int end)
    {
        return Interval.of(START.plusDays(start), START.plusDays(end));
    }

    private record Fixture(Client client, Account account, Portfolio portfolio, Security security)
    {
        void transfer(int day, int value, AccountTransaction.Type type)
        {
            account.addTransaction(new AccountTransaction(START.plusDays(day).atStartOfDay(), "USD",
                            Values.Amount.factorize(value), null, type));
        }

        void trade(int day, int value, PortfolioTransaction.Type type)
        {
            var entry = new BuySellEntry(portfolio, account);
            entry.setDate(START.plusDays(day).atStartOfDay());
            entry.setType(type);
            entry.setSecurity(security);
            entry.setShares(Values.Share.factorize(1));
            entry.setMonetaryAmount(amount("USD", value));
            entry.insert();
        }
    }

    private static Fixture fixture(String currency, int[] rates, int... prices)
    {
        var client = new Client();
        client.setBaseCurrency(currency);
        var account = new Account("Cash");
        account.setCurrencyCode("USD");
        client.addAccount(account);
        var portfolio = new Portfolio("Portfolio");
        portfolio.setReferenceAccount(account);
        client.addPortfolio(portfolio);
        if (rates != null)
        {
            var exchange = new Security("USD/CZK", "USD");
            exchange.setTargetCurrencyCode("CZK");
            for (int day = 0; day < rates.length; day++)
                exchange.addPrice(new SecurityPrice(START.plusDays(day), Values.Quote.factorize(rates[day])));
            client.addSecurity(exchange);
        }
        var security = new Security("Asset", "USD");
        for (int day = 0; day < prices.length; day++)
            security.addPrice(new SecurityPrice(START.plusDays(day), Values.Quote.factorize(prices[day])));
        client.addSecurity(security);
        portfolio.addTransaction(new PortfolioTransaction(START.atStartOfDay(), "USD", Values.Amount.factorize(prices[0]),
                        security, Values.Share.factorize(1), PortfolioTransaction.Type.DELIVERY_INBOUND, 0, 0));
        return new Fixture(client, account, portfolio, security);
    }
}
