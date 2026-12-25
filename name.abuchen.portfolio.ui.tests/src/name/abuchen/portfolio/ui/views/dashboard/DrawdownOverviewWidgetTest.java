package name.abuchen.portfolio.ui.views.dashboard;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.number.IsCloseTo.closeTo;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.ScrolledComposite;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import name.abuchen.portfolio.junit.TestCurrencyConverter;
import name.abuchen.portfolio.model.Account;
import name.abuchen.portfolio.model.AccountTransaction;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.ClientFactory;
import name.abuchen.portfolio.model.Dashboard;
import name.abuchen.portfolio.model.Portfolio;
import name.abuchen.portfolio.model.PortfolioTransaction;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.money.CurrencyUnit;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.snapshot.PerformanceIndex;
import name.abuchen.portfolio.snapshot.ReportingPeriod;
import name.abuchen.portfolio.ui.util.swt.ColoredLabel;
import name.abuchen.portfolio.ui.views.dataseries.DataSeriesCache;
import name.abuchen.portfolio.util.Interval;

@SuppressWarnings("nls")
public class DrawdownOverviewWidgetTest
{
    private static final LocalDate START = LocalDate.of(2015, 1, 2);
    private static final double TOLERANCE = 1e-10;

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private record Fixture(Client client, Account account, Portfolio portfolio)
    {
        PerformanceIndex index(Interval period)
        {
            return PerformanceIndex.forClient(client, new TestCurrencyConverter(), period, new ArrayList<>());
        }

        void transfer(int day, int amount, AccountTransaction.Type type)
        {
            account.addTransaction(new AccountTransaction(START.plusDays(day).atStartOfDay(), CurrencyUnit.EUR,
                            Values.Amount.factorize(amount), null, type));
        }
    }

    @Test
    public void usesSeparateRiskIntervalsAndMatchesStandaloneNetChangeWithTransfers()
    {
        var fixture = portfolio(100, 150, 75, 160, 140, 165);
        fixture.transfer(1, 10, AccountTransaction.Type.DEPOSIT);
        fixture.transfer(2, 10, AccountTransaction.Type.REMOVAL);
        fixture.transfer(5, 1000, AccountTransaction.Type.DEPOSIT);
        var index = fixture.index(period(0, 5));

        var overview = DrawdownOverviewWidget.calculate(index);
        assertThat(overview.valueAtPeak(), is(Money.of(CurrencyUnit.EUR, 16000)));
        var maximum = overview.maximum();
        assertThat(maximum.interval(), is(period(1, 2)));
        assertThat(maximum.interval(), is(index.getDrawdown().getIntervalOfMaxDrawdown()));
        assertThat(maximum.drawdown(), is(index.getDrawdown().getMaxDrawdown()));
        assertThat(maximum.netChange(), is(standaloneNetChange(fixture, maximum.interval())));
        assertThat(maximum.netChange().getAmount(), is(Values.Amount.factorize(-75)));

        var current = overview.current();
        assertThat(current.interval(), is(period(3, 5)));
        assertThat(current.interval().getDays(), is(2L));
        assertThat(current.drawdown(), closeTo((140d / 160) * (1165d / 1140) - 1, TOLERANCE));
        assertThat(current.netChange(), is(standaloneNetChange(fixture, current.interval())));
        assertThat(current.netChange().getAmount(), is(Values.Amount.factorize(5)));
    }

    @Test
    public void keepsFirstPeakWhenTheHighIsReachedAgain()
    {
        var overview = DrawdownOverviewWidget.calculate(portfolio(100, 200, 100, 200).index(period(0, 3)));
        assertThat(overview.current().interval(), is(period(1, 3)));
        assertThat(overview.current().drawdown(), is(0.0));
        assertThat(overview.current().netChange().getAmount(), is(0L));
    }

    @Test
    public void valuesTheDisplayedPeakWhenALaterTieHasHigherAssets()
    {
        var fixture = portfolio(100, 200, 200, 150);
        fixture.transfer(2, 50, AccountTransaction.Type.DEPOSIT);
        var overview = DrawdownOverviewWidget.calculate(fixture.index(period(0, 3)));

        assertThat(overview.current().interval(), is(period(1, 3)));
        assertThat(overview.valueAtPeak(), is(Money.of(CurrencyUnit.EUR, 20000)));
    }

    @Test
    public void newPeakAtPeriodEndHasNoDrawdownOrElapsedDays()
    {
        var overview = DrawdownOverviewWidget.calculate(portfolio(100, 150, 200).index(period(0, 2)));
        assertThat(overview.current().interval(), is(period(2, 2)));
        assertThat(overview.current().drawdown(), is(0.0));
        assertThat(overview.maximum().drawdown(), is(0.0));
        assertThat(overview.maximum().netChange().getAmount(), is(0L));
    }

    @Test
    public void retainsStandaloneZeroCurrentDrawdownWithoutAPositiveWatermark()
    {
        var overview = DrawdownOverviewWidget.calculate(portfolio(100, 80, 60).index(period(0, 2)));
        assertThat(overview.current().interval(), is(period(0, 2)));
        assertThat(overview.current().drawdown(), is(0.0));
        assertThat(overview.current().netChange().getAmount(), is(Values.Amount.factorize(-40)));
        assertThat(overview.maximum().drawdown(), closeTo(0.4, TOLERANCE));
    }

    @Test
    public void emptyPortfolioHasNoOverview()
    {
        var index = PerformanceIndex.forClient(new Client(), new TestCurrencyConverter(), period(0, 2),
                        new ArrayList<>());
        assertNull(DrawdownOverviewWidget.calculate(index));
    }

    @Test
    public void noHistoricalValuationsAreUnavailable()
    {
        var fixture = portfolio(100, 80);
        assertNull(DrawdownOverviewWidget.calculate(fixture.index(period(-5, -1))));
    }

    @Test
    public void usesTheActualEndWhenTheSelectedPeriodExtendsIntoTheFuture()
    {
        var fixture = portfolio(100, 80);
        var today = LocalDate.now();
        var index = fixture.index(Interval.of(today.minusDays(1), today.plusDays(2)));
        var current = DrawdownOverviewWidget.calculate(index).current();
        assertThat(current.interval(), is(Interval.of(today.minusDays(1), today)));
        assertThat(current.interval().getDays(), is(1L));
    }

    @Test
    public void usesTheSelectedPortfolioAndIndexCurrency()
    {
        var fixture = portfolio(100, 400, 300);
        fixture.transfer(2, 1000, AccountTransaction.Type.DEPOSIT);
        var converter = new TestCurrencyConverter().with(CurrencyUnit.USD);
        var index = PerformanceIndex.forPortfolio(fixture.client(), converter, fixture.portfolio(), period(0, 2),
                        new ArrayList<>());
        var overview = DrawdownOverviewWidget.calculate(index);
        assertThat(overview.durations().get(0).interval(), is(period(1, 2)));
        assertThat(overview.durations().get(1).interval(), is(index.getDrawdown().getMaxDrawdownDuration()));
        assertThat(overview.durations().get(2).interval(), is(index.getDrawdown().getLongestRecoveryTime()));
        var result = overview.current();
        assertThat(result.drawdown(), closeTo(-0.25, TOLERANCE));
        assertThat(result.netChange().getCurrencyCode(), is(CurrencyUnit.USD));
        assertThat(result.netChange().getAmount(),
                        is(converter.convert(START.plusDays(2), Money.of(CurrencyUnit.EUR, -10000)).getAmount()));
    }

    @Test
    public void bothDrawdownConventionsRenderAsLossesWithUnsignedZero()
    {
        assertThat(DrawdownOverviewWidget.displayedDrawdown(0.25), is(-0.25));
        assertThat(DrawdownOverviewWidget.displayedDrawdown(-0.25), is(-0.25));
        assertThat(DrawdownOverviewWidget.displayedDrawdown(0.0), is(0.0));
        assertThat(DrawdownOverviewWidget.displayedDrawdown(-0.0), is(0.0));
    }

    @Test
    public void oneValuationHasNoDurationHistory()
    {
        var index = portfolio(100).index(period(0, 0));
        assertThat(DrawdownOverviewWidget.calculate(index).durations().isEmpty(), is(true));
    }

    @Test
    public void durationMenuTogglesOnlyItsOwnWidgetAndPersistsAcrossReload() throws IOException
    {
        var fixture = portfolio(100, 80);
        var dashboard = new Dashboard("drawdown-test");
        var column = new Dashboard.Column();
        var widget = new Dashboard.Widget();
        widget.setType("DRAWDOWN_OVERVIEW");
        widget.setLabel("Custom label");
        widget.getConfiguration().put(Dashboard.Config.DATA_SERIES.name(),
                        "Portfolio" + fixture.portfolio().getUUID());
        widget.getConfiguration().put(Dashboard.Config.REPORTING_PERIOD.name(),
                        new ReportingPeriod.LastX(1, 0).getCode());
        var data = dashboardData(fixture.client());
        var config = durations(widget, data);
        var other = widget.copy();
        var otherConfig = durations(other, data);
        assertThat(config.isVisible(), is(false));
        var menu = new MenuManager();
        config.menuAboutToShow(menu);
        var toggle = ((org.eclipse.jface.action.ActionContributionItem) menu.getItems()[0]).getAction();
        assertThat(toggle.getStyle(), is(IAction.AS_CHECK_BOX));
        toggle.run();
        assertThat(config.isVisible(), is(true));
        assertThat(otherConfig.isVisible(), is(false));
        toggle.run();
        assertThat(config.isVisible(), is(false));
        toggle.run();
        column.getWidgets().add(widget);
        column.getWidgets().add(other);
        dashboard.getColumns().add(column);
        fixture.client().addDashboard(dashboard);

        File file = folder.newFile("drawdown.xml");
        ClientFactory.save(fixture.client(), file);
        var client = ClientFactory.load(file, null, new NullProgressMonitor());
        var widgets = client.getDashboards().findFirst().orElseThrow().getColumns().get(0).getWidgets();
        var reloaded = widgets.get(0);
        assertThat(durations(reloaded, dashboardData(client)).isVisible(), is(true));
        assertThat(durations(widgets.get(1), dashboardData(client)).isVisible(), is(false));
        assertThat(reloaded.getType(), is(widget.getType()));
        assertThat(reloaded.getLabel(), is(widget.getLabel()));
        assertThat(reloaded.getConfiguration(), is(widget.getConfiguration()));
    }

    @Test
    public void firstUpdateLaysOutANewWidgetWithTheDurationRowOff()
    {
        var fixture = portfolio(100, 150, 100);
        Display.getDefault();
        assertInitialLayout(fixture.client(), WidgetFactory.DRAWDOWN_OVERVIEW.constructWidget(), false);
    }

    @Test
    public void firstUpdateLaysOutSavedWidgetsWithTheDurationRowOffAndOn() throws IOException
    {
        var fixture = portfolio(100, 150, 100);
        Display.getDefault();
        var board = new Dashboard("layout-test");
        var column = new Dashboard.Column();
        board.getColumns().add(column);
        fixture.client().addDashboard(board);
        for (boolean enabled : new boolean[] { false, true })
        {
            var widget = WidgetFactory.DRAWDOWN_OVERVIEW.constructWidget();
            widget.getConfiguration().put(Dashboard.Config.FLAG_SHOW_DRAWDOWN_DURATIONS.name(),
                            Boolean.toString(enabled));
            column.getWidgets().add(widget);
        }

        var file = folder.newFile("drawdown-layout.xml");
        ClientFactory.save(fixture.client(), file);
        var client = ClientFactory.load(file, null, new NullProgressMonitor());
        var widgets = client.getDashboards().findFirst().orElseThrow().getColumns().get(0).getWidgets();
        assertInitialLayout(client, widgets.get(0), false);
        assertInitialLayout(client, widgets.get(1), true);
    }

    private static void assertInitialLayout(Client client, Dashboard.Widget widget, boolean durationsVisible)
    {
        var data = dashboardData(client);
        data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(START, START.plusDays(2)));
        var delegate = new DrawdownOverviewWidget(widget, data);
        var shell = new Shell(Display.getDefault());
        try
        {
            var scrolled = new ScrolledComposite(shell, SWT.V_SCROLL);
            scrolled.setSize(560, 360);
            scrolled.setExpandHorizontal(true);
            scrolled.setExpandVertical(true);
            var dashboard = new Composite(scrolled, SWT.NONE);
            dashboard.setLayout(new DashboardLayout());
            var column = new Composite(dashboard, SWT.NONE);
            column.setData(new Dashboard.Column());
            GridLayoutFactory.fillDefaults().applyTo(column);
            var control = delegate.createControl(column, new DashboardResources(shell));
            GridDataFactory.fillDefaults().grab(true, false).applyTo(control);
            scrolled.setContent(dashboard);

            // The dashboard performs a layout before the asynchronous results arrive.
            dashboard.layout(true, true);
            resizeScrollArea(scrolled, dashboard);
            delegate.update(delegate.getUpdateTask().get());
            resizeScrollArea(scrolled, dashboard);

            var values = Arrays.stream(control.getChildren()).filter(ColoredLabel.class::isInstance)
                            .map(ColoredLabel.class::cast).toList();
            assertThat(values.size(), is(9));
            assertValueBounds(control, values, durationsVisible);
            assertTrue(values.get(1).getToolTipText().contains(Values.Percent2.format(-1d / 3)));
            assertTrue(values.get(0).getToolTipText()
                            .contains(Values.Money.format(Money.of(CurrencyUnit.EUR, 15000), CurrencyUnit.EUR)));

            var config = delegate.get(DrawdownOverviewWidget.DurationConfig.class);
            config.setVisible(!durationsVisible);
            assertValueBounds(control, values, !durationsVisible);
            config.setVisible(durationsVisible);
            assertValueBounds(control, values, durationsVisible);
        }
        finally
        {
            shell.dispose();
        }
    }

    private static void assertValueBounds(Composite widget, List<ColoredLabel> values, boolean durationsVisible)
    {
        for (int i = 0; i < values.size(); i++)
        {
            var value = values.get(i);
            boolean visible = i < 6 || durationsVisible;
            assertThat("Value " + i + " visibility", value.getVisible(), is(visible));
            if (visible)
            {
                assertTrue("Value " + i + " has height after layout", value.getBounds().height > 0);
                assertTrue("Value " + i + " fits inside the widget",
                                value.getBounds().y + value.getBounds().height <= widget.getClientArea().height);
            }
        }
    }

    private static void resizeScrollArea(ScrolledComposite scrolled, Composite dashboard)
    {
        scrolled.setMinSize(dashboard.computeSize(scrolled.getSize().x, SWT.DEFAULT));
    }

    private static DashboardData dashboardData(Client client)
    {
        var factory = new ExchangeRateProviderFactory(client);
        return new DashboardData(client, new PreferenceStore(), null, factory, new DataSeriesCache(client, factory));
    }

    private static DrawdownOverviewWidget.DurationConfig durations(Dashboard.Widget widget, DashboardData data)
    {
        return new DrawdownOverviewWidget(widget, data).get(DrawdownOverviewWidget.DurationConfig.class);
    }

    private static Interval period(int start, int end)
    {
        return Interval.of(START.plusDays(start), START.plusDays(end));
    }

    private static Money standaloneNetChange(Fixture fixture, Interval interval)
    {
        var index = fixture.index(interval);
        long[] delta = index.calculateDelta();
        return Money.of(index.getCurrency(), delta[delta.length - 1]);
    }

    private static Fixture portfolio(int... prices)
    {
        var client = new Client();
        client.setBaseCurrency(CurrencyUnit.EUR);
        var account = new Account();
        account.setCurrencyCode(CurrencyUnit.EUR);
        client.addAccount(account);

        var portfolio = new Portfolio();
        portfolio.setReferenceAccount(account);
        client.addPortfolio(portfolio);

        var security = new Security("Drawdown test", CurrencyUnit.EUR);
        client.addSecurity(security);
        for (int day = 0; day < prices.length; day++)
            security.addPrice(new SecurityPrice(START.plusDays(day), Values.Quote.factorize(prices[day])));
        portfolio.addTransaction(new PortfolioTransaction(START.atStartOfDay(), CurrencyUnit.EUR,
                        Values.Amount.factorize(prices[0]), security, Values.Share.factorize(1),
                        PortfolioTransaction.Type.DELIVERY_INBOUND, 0, 0));
        return new Fixture(client, account, portfolio);
    }
}
