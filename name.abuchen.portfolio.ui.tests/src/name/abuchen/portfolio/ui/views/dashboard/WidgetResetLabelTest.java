package name.abuchen.portfolio.ui.views.dashboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.Shell;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import name.abuchen.portfolio.junit.AccountBuilder;
import name.abuchen.portfolio.junit.PortfolioBuilder;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.ClientFactory;
import name.abuchen.portfolio.model.ConfigurationSet;
import name.abuchen.portfolio.model.Dashboard;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.snapshot.ReportingPeriod;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.views.PerformanceChartView;
import name.abuchen.portfolio.ui.views.StatementOfAssetsHistoryView;
import name.abuchen.portfolio.ui.views.dataseries.BasicDataSeriesConfigurator;
import name.abuchen.portfolio.ui.views.dataseries.DataSeries;
import name.abuchen.portfolio.ui.views.dataseries.DataSeriesCache;
import name.abuchen.portfolio.ui.views.dataseries.DataSeriesSerializer;
import name.abuchen.portfolio.ui.views.dataseries.DataSeriesSet;

@SuppressWarnings("nls")
public class WidgetResetLabelTest
{
    private Shell shell;

    @Before
    public void setup()
    {
        shell = new Shell(Display.getDefault());
    }

    private static class TestDelegate extends WidgetDelegate<Object>
    {
        private int updates;
        private String displayedLabel;

        TestDelegate(Dashboard.Widget widget, DashboardData data)
        {
            super(widget, data);
        }

        @Override
        public Composite createControl(Composite parent, DashboardResources resources)
        {
            return null;
        }

        @Override
        public Control getTitleControl()
        {
            return null;
        }

        @Override
        public Supplier<Object> getUpdateTask()
        {
            return () -> null;
        }

        @Override
        public void update(Object data)
        {
            updates++;
            displayedLabel = getWidget().getLabel();
        }
    }

    private static class TestRatio extends RatioWidget
    {
        private String displayedLabel;

        TestRatio(Dashboard.Widget widget, DashboardData data)
        {
            super(widget, data);
        }

        @Override
        public Supplier<Object> getUpdateTask()
        {
            return () -> 1d;
        }

        @Override
        public void update(Object data)
        {
            displayedLabel = getWidget().getLabel();
        }
    }

    private static class TestChart extends ChartWidget
    {
        TestChart(Dashboard.Widget widget, DashboardData data, DataSeries.UseCase useCase)
        {
            super(widget, data, useCase);
        }

        @Override
        public Supplier<Object> getUpdateTask()
        {
            return () -> null;
        }

        @Override
        public void update(Object data)
        {
            // The test exercises the menu and model without a chart control.
        }
    }

    private DashboardData data(Client client)
    {
        var factory = new ExchangeRateProviderFactory(client);
        return new DashboardData(client, new PreferenceStore(), null, factory, new DataSeriesCache(client, factory));
    }

    private MenuManager menu(WidgetDelegate<?> delegate)
    {
        var manager = new MenuManager();
        manager.add(new Separator(DashboardView.INFO_MENU_GROUP_NAME));
        delegate.get(LabelConfig.class).menuAboutToShow(manager);
        return manager;
    }

    private IAction reset(WidgetDelegate<?> delegate)
    {
        return Arrays.stream(menu(delegate).getItems()).filter(ActionContributionItem.class::isInstance)
                        .map(ActionContributionItem.class::cast).map(ActionContributionItem::getAction)
                        .filter(a -> Messages.MenuResetLabel.equals(a.getText())).findFirst().orElseThrow();
    }

    @After
    public void dispose()
    {
        if (shell != null)
            shell.dispose();
    }

    @Test
    public void oldLabelAlwaysOffersResetBesideRenameWithoutAutomaticChanges()
    {
        var widget = WidgetFactory.HEADING.constructWidget();
        widget.setLabel("Old translated heading");
        var delegate = new TestDelegate(widget, data(new Client()));
        var actions = Arrays.stream(menu(delegate).getItems()).filter(ActionContributionItem.class::isInstance)
                        .map(ActionContributionItem.class::cast).map(ActionContributionItem::getAction).toList();
        int rename = -1;
        for (int index = 0; index < actions.size(); index++)
            if (Messages.MenuRenameLabel.equals(actions.get(index).getText()))
                rename = index;
        assertTrue(rename >= 0);
        assertEquals(Messages.MenuResetLabel, actions.get(rename + 1).getText());
        assertTrue(actions.get(rename + 1).isEnabled());
        assertEquals("Old translated heading", widget.getLabel());
        assertTrue(widget.getConfiguration().isEmpty());
        assertEquals(0, delegate.updates);
    }

    @Test
    public void resetImmediatelyUpdatesRealHeadingAndTouchesClientOnce()
    {
        var client = new Client();
        var widget = WidgetFactory.HEADING.constructWidget();
        widget.setLabel("My custom heading");
        var delegate = new HeadingWidget(widget, data(client));
        delegate.createControl(shell, null);
        var touches = new AtomicInteger();
        client.addPropertyChangeListener("touch", event -> touches.incrementAndGet());

        var action = reset(delegate);
        assertEquals(Messages.ColumnLabel + ": " + WidgetFactory.HEADING.getLabel(),
                        delegate.get(LabelConfig.class).getLabel());
        action.run();

        assertEquals(WidgetFactory.HEADING.getLabel(), widget.getLabel());
        assertEquals(widget.getLabel(), ((Label) delegate.getTitleControl()).getText());
        assertEquals(1, touches.get());
        assertTrue(widget.getConfiguration().isEmpty());
    }

    @Test
    public void resetUsesCurrentDataSeriesWithoutChangingConfiguration()
    {
        var client = new Client();
        var account = new AccountBuilder().addTo(client);
        account.setName("Selected account");
        var data = data(client);
        var widget = WidgetFactory.TOTAL_SUM.constructWidget();
        var delegate = new TestDelegate(widget, data);
        var config = new DataSeriesConfig(delegate, false);
        delegate.addConfig(config);
        var selected = data.getDataSeriesSet().getAvailableSeries().stream()
                        .filter(s -> s.getType() == DataSeries.Type.ACCOUNT).findFirst().orElseThrow();
        config.setDataSeries(selected);
        widget.setLabel("Old label in another language");
        var before = Map.copyOf(widget.getConfiguration());
        delegate.updates = 0;

        reset(delegate).run();

        assertEquals(WidgetFactory.TOTAL_SUM.getLabel() + ", " + selected.getLabel(), widget.getLabel());
        assertEquals(widget.getLabel(), delegate.displayedLabel);
        assertEquals(1, delegate.updates);
        assertEquals(before, widget.getConfiguration());
    }

    @Test
    public void ratioResetKeepsBothSelectedSeriesAndExistingLabelComposition()
    {
        var client = new Client();
        new AccountBuilder().addTo(client).setName("Primary");
        new AccountBuilder().addTo(client).setName("Secondary");
        var data = data(client);
        var delegate = new TestRatio(WidgetFactory.RATIO.constructWidget(), data);
        var selected = data.getDataSeriesSet().getAvailableSeries().stream()
                        .filter(s -> s.getType() == DataSeries.Type.ACCOUNT).toList();
        delegate.get(DataSeriesConfig.class).setDataSeries(selected.get(0));
        delegate.get(RatioWidget.BaseDataSeriesConfig.class).setDataSeries(selected.get(1));
        delegate.getWidget().setLabel("Old ratio label");
        var before = Map.copyOf(delegate.getWidget().getConfiguration());

        var action = reset(delegate);
        assertEquals(Messages.ColumnLabel + ": " + WidgetFactory.RATIO.getLabel() + ", "
                        + selected.get(0).getLabel() + " / " + selected.get(1).getLabel(),
                        delegate.get(LabelConfig.class).getLabel());
        action.run();

        assertEquals(WidgetFactory.RATIO.getLabel() + ", " + selected.get(0).getLabel() + " / "
                        + selected.get(1).getLabel(), delegate.getWidget().getLabel());
        assertEquals(delegate.getWidget().getLabel(), delegate.displayedLabel);
        assertEquals(before, delegate.getWidget().getConfiguration());
    }

    @Test
    public void resetWithNoSelectedSeriesUsesTypeDefault()
    {
        var widget = WidgetFactory.TOTAL_SUM.constructWidget();
        var delegate = new TestDelegate(widget, data(new Client()));
        delegate.addConfig(new DataSeriesConfig(delegate, false, true, null, Messages.LabelDataSeries,
                        Dashboard.Config.DATA_SERIES));
        widget.setLabel("Old label");

        reset(delegate).run();

        assertEquals(WidgetFactory.TOTAL_SUM.getLabel(), widget.getLabel());
        assertTrue(widget.getConfiguration().isEmpty());
    }

    @Test
    public void resetLabelPersistsThroughExistingXmlWithoutNewKeys() throws Exception
    {
        var client = new Client();
        var dashboard = new Dashboard("widget-reset-label-test");
        var column = new Dashboard.Column();
        var widget = WidgetFactory.HEADING.constructWidget();
        widget.setLabel("Old stored translation");
        widget.getConfiguration().put(Dashboard.Config.LAYOUT.name(), "existing-setting");
        column.getWidgets().add(widget);
        dashboard.getColumns().add(column);
        client.addDashboard(dashboard);
        var loaded = ClientFactory.duplicate(client);
        var loadedWidget = loaded.getDashboards().findFirst().orElseThrow().getColumns().get(0).getWidgets().get(0);
        var before = Map.copyOf(loadedWidget.getConfiguration());

        reset(new TestDelegate(loadedWidget, data(loaded))).run();

        var saved = ClientFactory.duplicate(loaded).getDashboards().findFirst().orElseThrow().getColumns().get(0)
                        .getWidgets().get(0);
        assertEquals(WidgetFactory.HEADING.getLabel(), saved.getLabel());
        assertEquals(before, saved.getConfiguration());
    }

    @Test
    public void resetMenuHasEnglishAndCzechTranslations() throws Exception
    {
        var loader = Messages.class.getClassLoader();
        var english = new Properties();
        var czech = new Properties();
        try (var input = loader.getResourceAsStream("name/abuchen/portfolio/ui/messages.properties"))
        {
            english.load(input);
        }
        try (var input = loader.getResourceAsStream("name/abuchen/portfolio/ui/messages_cs.properties"))
        {
            czech.load(input);
        }
        assertEquals("Reset label", english.getProperty("MenuResetLabel"));
        assertEquals("Obnovit původní popisek", czech.getProperty("MenuResetLabel"));
        assertNotNull(Messages.MenuRenameLabel);
    }

    @Test
    public void defaultLabelAndMenuPreviewHaveNoSideEffects()
    {
        var client = new Client();
        new AccountBuilder().addTo(client).setName("Current series");
        var data = data(client);
        var widget = WidgetFactory.TOTAL_SUM.constructWidget();
        var delegate = new TestDelegate(widget, data);
        var config = new DataSeriesConfig(delegate, false);
        delegate.addConfig(config);
        var selected = data.getDataSeriesSet().getAvailableSeries().stream()
                        .filter(s -> s.getType() == DataSeries.Type.ACCOUNT).findFirst().orElseThrow();
        config.setDataSeries(selected);
        widget.setLabel("Keep my label");
        var before = Map.copyOf(widget.getConfiguration());
        var touches = new AtomicInteger();
        client.addPropertyChangeListener("touch", event -> touches.incrementAndGet());
        delegate.updates = 0;

        var expected = WidgetFactory.TOTAL_SUM.getLabel() + ", " + selected.getLabel();
        assertEquals(expected, delegate.getDefaultLabel());
        assertEquals(expected, delegate.getDefaultLabel());
        assertEquals(Messages.ColumnLabel + ": " + expected, delegate.get(LabelConfig.class).getLabel());
        assertNull(reset(delegate).getToolTipText());

        assertEquals("Keep my label", widget.getLabel());
        assertEquals(before, widget.getConfiguration());
        assertEquals(0, delegate.updates);
        assertEquals(0, touches.get());
    }

    @Test
    public void unchangedLabelIsDisabledButStillPresentInNativeMenu()
    {
        var widget = WidgetFactory.HEADING.constructWidget();
        var delegate = new TestDelegate(widget, data(new Client()));
        widget.setLabel(delegate.getDefaultLabel());
        var manager = menu(delegate);
        try
        {
            var nativeMenu = manager.createContextMenu(shell);
            manager.updateAll(true);
            var items = Arrays.stream(nativeMenu.getItems())
                            .filter(item -> Messages.MenuResetLabel.equals(item.getText())).toList();
            assertEquals(1, items.size());
            assertFalse(items.get(0).getEnabled());
            assertNull(items.get(0).getToolTipText());
        }
        finally
        {
            manager.dispose();
        }
        assertEquals(0, delegate.updates);
    }

    @Test
    public void onlyExactLabelMatchDisablesResetAndReopeningReevaluatesIt()
    {
        var widget = WidgetFactory.HEADING.constructWidget();
        var delegate = new TestDelegate(widget, data(new Client()));
        widget.setLabel(delegate.getDefaultLabel());
        assertFalse(reset(delegate).isEnabled());
        widget.setLabel(delegate.getDefaultLabel() + " ");
        assertTrue(reset(delegate).isEnabled());
        widget.setLabel(delegate.getDefaultLabel().toUpperCase(java.util.Locale.ROOT));
        assertTrue(reset(delegate).isEnabled());
        reset(delegate).run();
        assertFalse(reset(delegate).isEnabled());
    }

    @Test
    public void configurationTooltipPreservesLiteralAmpersands()
    {
        var client = new Client();
        new AccountBuilder().addTo(client).setName("Cash & bonds && more");
        var data = data(client);
        var delegate = new TestDelegate(WidgetFactory.TOTAL_SUM.constructWidget(), data);
        var config = new DataSeriesConfig(delegate, false);
        delegate.addConfig(config);
        var selected = data.getDataSeriesSet().getAvailableSeries().stream()
                        .filter(s -> s.getType() == DataSeries.Type.ACCOUNT).findFirst().orElseThrow();
        config.setDataSeries(selected);
        delegate.getWidget().setLabel("Custom");
        var expected = delegate.getDefaultLabel();
        var action = reset(delegate);
        assertTrue(expected.endsWith("Cash & bonds && more"));
        assertEquals(Messages.ColumnLabel + ": " + expected, delegate.get(LabelConfig.class).getLabel());
        action.run();
        assertEquals(expected, delegate.getWidget().getLabel());
        assertFalse(reset(delegate).isEnabled());
    }

    @Test
    public void firstInformationItemShowsDefaultAndKeepsOtherEntriesInOrder()
    {
        var client = new Client();
        var widget = WidgetFactory.TOTAL_SUM.constructWidget();
        var delegate = new TestDelegate(widget, data(client));
        var config = new DataSeriesConfig(delegate, false);
        delegate.addConfig(config);
        widget.setLabel("Custom title");
        var manager = new MenuManager();
        manager.add(new Separator(DashboardView.INFO_MENU_GROUP_NAME));
        manager.add(new Separator("edit"));
        delegate.getWidgetConfigs().forEach(c -> c.menuAboutToShow(manager));
        try
        {
            var nativeMenu = manager.createContextMenu(shell);
            manager.updateAll(true);
            var items = Arrays.stream(nativeMenu.getItems()).filter(item -> !item.getText().isEmpty()).toList();
            assertEquals(delegate.getDefaultLabel(), items.get(0).getText());
            assertFalse(items.get(0).getEnabled());
            assertEquals(config.getLabel(), items.get(1).getText());
            assertEquals(Messages.MenuRenameLabel, items.get(2).getText());
            assertEquals(Messages.MenuResetLabel, items.get(3).getText());
            assertTrue(items.get(3).getEnabled());
            assertEquals("Custom title", widget.getLabel());
        }
        finally
        {
            manager.dispose();
        }
    }

    @Test
    public void configurationLabelWorksForEveryWidgetType()
    {
        var client = new Client();
        var dashboardData = data(client);
        for (var factory : WidgetFactory.values())
        {
            var widget = factory.constructWidget();
            var delegate = factory.constructDelegate(widget, dashboardData);
            widget.setLabel("Custom title");
            var configuration = Map.copyOf(widget.getConfiguration());
            assertEquals(factory.name(), Messages.ColumnLabel + ": " + delegate.getDefaultLabel(),
                            delegate.get(LabelConfig.class).getLabel());
            assertTrue(factory.name(), delegate.getDefaultLabel().startsWith(factory.getLabel()));
            assertEquals("Custom title", widget.getLabel());
            assertEquals(configuration, widget.getConfiguration());
        }
    }

    @Test
    public void newlyAddedWidgetsAlreadyHaveTheirDefaultLabel()
    {
        var dashboardData = data(new Client());
        for (var factory : WidgetFactory.values())
        {
            var delegate = factory.constructNewWidget(dashboardData);
            assertEquals(factory.name(), delegate.getDefaultLabel(), delegate.getWidget().getLabel());
            assertFalse(factory.name(), reset(delegate).isEnabled());
        }
    }

    @Test
    public void changingEitherRatioSeriesUpdatesOnlyTheDefaultLabel()
    {
        var client = new Client();
        new AccountBuilder().addTo(client).setName("Primary");
        new AccountBuilder().addTo(client).setName("Secondary");
        var dashboardData = data(client);
        var widget = WidgetFactory.RATIO.constructNewWidget(dashboardData).getWidget();
        var delegate = new TestRatio(widget, dashboardData);
        var selected = dashboardData.getDataSeriesSet().getAvailableSeries().stream()
                        .filter(s -> s.getType() == DataSeries.Type.ACCOUNT).toList();
        var primary = delegate.get(DataSeriesConfig.class);
        var secondary = delegate.get(RatioWidget.BaseDataSeriesConfig.class);

        primary.setDataSeries(selected.get(0));
        assertEquals(delegate.getDefaultLabel(), widget.getLabel());
        assertFalse(reset(delegate).isEnabled());
        secondary.setDataSeries(selected.get(1));
        assertEquals(WidgetFactory.RATIO.getLabel() + ", " + selected.get(0).getLabel() + " / "
                        + selected.get(1).getLabel(), widget.getLabel());
        assertFalse(reset(delegate).isEnabled());

        widget.setLabel("My ratio");
        primary.setDataSeries(selected.get(1));
        secondary.setDataSeries(selected.get(0));
        assertEquals("My ratio", widget.getLabel());
        assertTrue(reset(delegate).isEnabled());
    }

    @Test
    public void copiedWidgetsKeepTheirStoredLabels()
    {
        var factory = WidgetFactory.TOTAL_SUM;
        var dashboardData = data(new Client());
        var widget = factory.constructNewWidget(dashboardData).getWidget();
        var defaultCopy = factory.constructDelegate(widget.copy(), dashboardData);
        assertFalse(reset(defaultCopy).isEnabled());

        widget.setLabel("My portfolio total");
        var customCopy = factory.constructDelegate(widget.copy(), dashboardData);
        assertEquals(widget.getLabel(), customCopy.getWidget().getLabel());
        assertEquals(widget.getConfiguration(), customCopy.getWidget().getConfiguration());
        assertTrue(reset(customCopy).isEnabled());
    }

    @Test
    public void monthlyFeesUsesItsPortfolioFilterAndConfiguredPeriod()
    {
        var client = new Client();
        var account = new AccountBuilder().addTo(client);
        account.setName("Account");
        var portfolio = new PortfolioBuilder(account).addTo(client);
        portfolio.setName("ETF");
        var dashboardData = data(client);
        var period = new ReportingPeriod.YearX(2026);
        dashboardData.setDefaultReportingPeriod(period);
        var widget = WidgetFactory.HEATMAP_FEES.constructWidget();
        widget.getConfiguration().put(Dashboard.Config.CLIENT_FILTER.name(),
                        portfolio.getUUID() + "," + account.getUUID());

        assertEquals(WidgetFactory.HEATMAP_FEES.getLabel() + ", ETF + Account",
                        WidgetFactory.HEATMAP_FEES.constructDelegate(widget, dashboardData).getDefaultLabel());
        widget.getConfiguration().put(Dashboard.Config.REPORTING_PERIOD.name(), period.getCode());
        assertEquals(WidgetFactory.HEATMAP_FEES.getLabel() + ", ETF + Account",
                        WidgetFactory.HEATMAP_FEES.constructDelegate(widget, dashboardData).getDefaultLabel());
        dashboardData.setDefaultReportingPeriod(new ReportingPeriod.YearX(2025));
        assertEquals(WidgetFactory.HEATMAP_FEES.getLabel() + ", ETF + Account, 2026",
                        WidgetFactory.HEATMAP_FEES.constructDelegate(widget, dashboardData).getDefaultLabel());
    }

    @Test
    public void chartLabelsKeepThePeriodThroughSeriesChangesAndReset()
    {
        for (var factory : List.of(WidgetFactory.ASSET_CHART, WidgetFactory.CHART))
        {
            boolean assets = factory == WidgetFactory.ASSET_CHART;
            var useCase = assets ? DataSeries.UseCase.STATEMENT_OF_ASSETS : DataSeries.UseCase.PERFORMANCE;
            var chartView = assets ? StatementOfAssetsHistoryView.class : PerformanceChartView.class;
            var client = new Client();
            var account = new AccountBuilder().addTo(client);
            new PortfolioBuilder(account).addTo(client).setName("Project ETF");
            var data = data(client);
            var series = new DataSeriesSet(client, data.getPreferences(), useCase).getAvailableSeries().stream()
                            .filter(s -> s.getType() == DataSeries.Type.PORTFOLIO).findFirst().orElseThrow();
            var configSet = client.getSettings().getConfigurationSet(
                            chartView.getSimpleName() + BasicDataSeriesConfigurator.IDENTIFIER_POSTFIX);
            var configured = new ConfigurationSet.Configuration("Portfolio series",
                            new DataSeriesSerializer().toString(List.of(series)));
            var empty = new ConfigurationSet.Configuration("Empty chart", "");
            configSet.add(configured);
            configSet.add(empty);

            var widget = factory.constructWidget();
            String name = assets ? Messages.LabelAssetChart : Messages.LabelPerformanceChart;
            var ownPeriod = new ReportingPeriod.YearX(2026);
            var otherPeriod = new ReportingPeriod.LastX(1, 0);
            widget.getConfiguration().put(Dashboard.Config.REPORTING_PERIOD.name(), ownPeriod.getCode());
            widget.getConfiguration().put(Dashboard.Config.CONFIG_UUID.name(), configured.getUUID());
            var originalConfig = Map.copyOf(widget.getConfiguration());
            widget.setLabel(name + ", " + series.getLabel() + ", " + ownPeriod);
            factory.constructDelegate(widget, data);
            var chart = new TestChart(widget, data, useCase);

            assertEquals(name + ", " + ownPeriod, widget.getLabel());
            assertEquals(originalConfig, widget.getConfiguration());
            assertFalse(reset(chart).isEnabled());

            selectChartConfiguration(chart, configured.getName(), empty.getName());
            assertEquals(empty.getUUID(), widget.getConfiguration().get(Dashboard.Config.CONFIG_UUID.name()));
            assertEquals(name + ", " + ownPeriod, widget.getLabel());

            chart.get(ReportingPeriodConfig.class).setReportingPeriod(otherPeriod);
            assertEquals(name + ", " + otherPeriod, widget.getLabel());

            widget.setLabel(name + " (my saved title)");
            var reopened = new TestChart(widget, data, useCase);
            assertEquals(name + " (my saved title)", widget.getLabel());
            selectChartConfiguration(reopened, empty.getName(), configured.getName());
            assertEquals(configured.getUUID(), widget.getConfiguration().get(Dashboard.Config.CONFIG_UUID.name()));
            reopened.get(ReportingPeriodConfig.class).setReportingPeriod(ownPeriod);
            assertEquals(name + " (my saved title)", widget.getLabel());
            reset(reopened).run();
            assertEquals(name + ", " + ownPeriod, widget.getLabel());
            assertEquals(originalConfig, widget.getConfiguration());
        }
    }

    @Test
    public void chartLabelsShowOnlyPeriodsThatDifferFromTheDashboard()
    {
        var client = new Client();
        var initial = new ReportingPeriod.YearX(2025);
        var next = new ReportingPeriod.YearX(2026);
        var relative = new ReportingPeriod.LastX(2, 0);
        var data = data(client);
        data.setDefaultReportingPeriod(initial);

        var board = new Dashboard("charts");
        client.addDashboard(board);
        var column = new Dashboard.Column();
        board.getColumns().add(column);

        var asset = WidgetFactory.ASSET_CHART.constructNewWidget(data).getWidget();
        var performance = WidgetFactory.CHART.constructWidget();
        performance.setLabel(Messages.LabelPerformanceChart + ", " + initial);
        WidgetFactory.CHART.constructDelegate(performance, data);
        var chart = new TestChart(performance, data, DataSeries.UseCase.PERFORMANCE);
        var heading = WidgetFactory.HEADING.constructWidget();
        column.getWidgets().addAll(List.of(asset, performance, heading));
        String assetName = Messages.LabelAssetChart;
        String performanceName = Messages.LabelPerformanceChart;
        assertEquals(assetName, asset.getLabel());
        assertEquals(performanceName, performance.getLabel());

        data.setDefaultReportingPeriod(next);
        assertEquals(assetName, asset.getLabel());
        assertEquals(performanceName, performance.getLabel());

        var periodConfig = chart.get(ReportingPeriodConfig.class);
        periodConfig.setReportingPeriod(new ReportingPeriod.YearX(2026));
        assertEquals(performanceName, performance.getLabel());
        var assetChart = new TestChart(asset, data, DataSeries.UseCase.STATEMENT_OF_ASSETS);
        assetChart.get(ReportingPeriodConfig.class).setReportingPeriod(next);
        asset.setLabel("My asset chart");
        data.setDefaultReportingPeriod(relative);
        assertEquals("My asset chart", asset.getLabel());
        assertEquals(performanceName + ", " + next, performance.getLabel());
        assertEquals(WidgetFactory.HEADING.getLabel(), heading.getLabel());

        data.setDefaultReportingPeriod(next);
        assertEquals(performanceName, performance.getLabel());
        periodConfig.setReportingPeriod(null);
        assertEquals(performanceName, performance.getLabel());
        reset(assetChart).run();
        assertEquals(assetName, asset.getLabel());
    }

    private void selectChartConfiguration(ChartWidget chart, String current, String selected)
    {
        var manager = new MenuManager();
        manager.add(new Separator(DashboardView.INFO_MENU_GROUP_NAME));
        chart.getWidgetConfigs().filter(config -> (Messages.ClientEditorLabelChart + ": " + current).equals(config.getLabel()))
                        .findFirst().orElseThrow().menuAboutToShow(manager);
        var chartMenu = Arrays.stream(manager.getItems()).filter(MenuManager.class::isInstance)
                        .map(MenuManager.class::cast).findFirst().orElseThrow();
        var nativeMenu = chartMenu.createContextMenu(shell);
        chartMenu.update(true);
        Arrays.stream(nativeMenu.getItems()).filter(item -> selected.equals(item.getText())).findFirst().orElseThrow()
                        .notifyListeners(SWT.Selection, new Event());
        manager.dispose();
    }

    @Test
    public void switchingBetweenSharedAndOwnPeriodsFollowsOnlyTheDefaultLabel()
    {
        var dashboardData = data(new Client());
        var year = new ReportingPeriod.YearX(2026);
        dashboardData.setDefaultReportingPeriod(year);
        var widget = WidgetFactory.TOTAL_SUM.constructWidget();
        var delegate = new TestDelegate(widget, dashboardData);
        delegate.addConfig(new DataSeriesConfig(delegate, false));
        var config = new ReportingPeriodConfig(delegate);
        delegate.addConfig(config);
        var shared = delegate.getDefaultLabel();
        widget.setLabel(shared);

        config.setReportingPeriod(year);
        assertEquals(shared, delegate.displayedLabel);
        assertFalse(reset(delegate).isEnabled());
        var relative = new ReportingPeriod.LastX(1, 0);
        config.setReportingPeriod(relative);
        assertEquals(shared + ", " + relative, delegate.displayedLabel);
        assertFalse(reset(delegate).isEnabled());
        config.setReportingPeriod(null);
        assertEquals(shared, delegate.displayedLabel);
        assertFalse(widget.getConfiguration().containsKey(Dashboard.Config.REPORTING_PERIOD.name()));

        widget.setLabel("My exact text");
        config.setReportingPeriod(year);
        assertEquals("My exact text", delegate.displayedLabel);
        assertTrue(reset(delegate).isEnabled());
        reset(delegate).run();
        assertEquals(shared, delegate.displayedLabel);
        assertFalse(reset(delegate).isEnabled());
    }

    @Test
    public void globalPeriodUpdatesAutomaticLabelsForEveryWidgetType()
    {
        var client = new Client();
        var dashboardData = data(client);
        var local = new ReportingPeriod.YearX(2025);
        var other = new ReportingPeriod.YearX(2024);
        dashboardData.setDefaultReportingPeriod(other);

        var board = new Dashboard("saved widgets");
        client.addDashboard(board);
        var column = new Dashboard.Column();
        board.getColumns().add(column);
        var matchingLabels = new HashMap<Dashboard.Widget, String>();
        var differingLabels = new HashMap<Dashboard.Widget, String>();

        for (var factory : WidgetFactory.values())
        {
            var inherited = factory.constructNewWidget(dashboardData);
            var base = inherited.getDefaultLabel();
            var widget = inherited.getWidget().copy();
            String expected = base;
            if (inherited.optionallyGet(ReportingPeriodConfig.class).isPresent())
            {
                widget.getConfiguration().put(Dashboard.Config.REPORTING_PERIOD.name(), local.getCode());
                expected += ", " + local;
            }
            var own = factory.constructDelegate(widget, dashboardData);
            assertEquals(factory.name(), expected, own.getDefaultLabel());
            widget.setLabel(expected);
            column.getWidgets().addAll(List.of(widget, inherited.getWidget()));
            matchingLabels.put(widget, base);
            differingLabels.put(widget, expected);
            matchingLabels.put(inherited.getWidget(), base);
            differingLabels.put(inherited.getWidget(), base);

            var custom = widget.copy();
            custom.setLabel(base + " ");
            matchingLabels.put(custom, custom.getLabel());
            differingLabels.put(custom, custom.getLabel());
            column.getWidgets().add(custom);
        }

        dashboardData.setDefaultReportingPeriod(new ReportingPeriod.YearX(2025));
        matchingLabels.forEach((widget, label) -> assertEquals(widget.getType(), label, widget.getLabel()));

        dashboardData.setDefaultReportingPeriod(other);
        differingLabels.forEach((widget, label) -> assertEquals(widget.getType(), label, widget.getLabel()));
    }

    @Test
    public void feeAndTaxRateTitlesRefreshOnPeriodChangesAndReset()
    {
        var client = new Client();
        var board = new Dashboard("rates");
        client.addDashboard(board);
        var column = new Dashboard.Column();
        board.getColumns().add(column);
        var dashboardData = data(client);
        var resources = new DashboardResources(shell);
        var local = new ReportingPeriod.YearX(2025);
        var other = new ReportingPeriod.YearX(2024);

        for (var factory : List.of(WidgetFactory.PORTFOLIO_FEE_RATE, WidgetFactory.PORTFOLIO_TAX_RATE))
        {
            dashboardData.setDefaultReportingPeriod(other);
            var delegate = factory.constructNewWidget(dashboardData);
            column.getWidgets().add(delegate.getWidget());
            delegate.createControl(shell, resources);
            var title = (Label) delegate.getTitleControl();
            var base = title.getText();
            var period = delegate.get(ReportingPeriodConfig.class);

            period.setReportingPeriod(local);
            assertEquals(base + ", " + local, title.getText());
            dashboardData.setDefaultReportingPeriod(new ReportingPeriod.YearX(2025));
            delegate.update();
            assertEquals(base, title.getText());
            assertFalse(reset(delegate).isEnabled());

            delegate.getWidget().setLabel("My exact text");
            dashboardData.setDefaultReportingPeriod(other);
            delegate.update();
            assertEquals("My exact text", title.getText());
            reset(delegate).run();
            assertEquals(base + ", " + local, title.getText());
            assertFalse(reset(delegate).isEnabled());
            period.setReportingPeriod(null);
            assertEquals(base, title.getText());
        }
    }

    @Test
    public void reopeningAnExactPreviousDefaultRemovesTheRedundantPeriod()
    {
        var dashboardData = data(new Client());
        var period = new ReportingPeriod.LastX(2, 0);
        var factory = WidgetFactory.PORTFOLIO_FEE_RATE;
        var widget = factory.constructNewWidget(dashboardData).getWidget();
        var base = widget.getLabel();
        widget.getConfiguration().put(Dashboard.Config.REPORTING_PERIOD.name(), period.getCode());
        var legacy = base + ", " + period;
        widget.setLabel(legacy);
        dashboardData.setDefaultReportingPeriod(period);

        var custom = widget.copy();
        custom.setLabel(legacy + " ");
        assertEquals(legacy + " ", factory.constructDelegate(custom, dashboardData).getWidget().getLabel());
        assertEquals(base, factory.constructDelegate(widget, dashboardData).getWidget().getLabel());
        assertEquals(period.getCode(), widget.getConfiguration().get(Dashboard.Config.REPORTING_PERIOD.name()));
    }

    @Test
    public void changingPortfolioFilterUpdatesOnlyTheDefaultLabel()
    {
        var client = new Client();
        var account = new AccountBuilder().addTo(client);
        var portfolio = new PortfolioBuilder(account).addTo(client);
        portfolio.setName("ETF");
        var widget = WidgetFactory.HEATMAP_FEES.constructWidget();
        var delegate = new TestDelegate(widget, data(client));
        var config = new ClientFilterConfig(delegate);
        delegate.addConfig(config);
        widget.setLabel(delegate.getDefaultLabel());

        var manager = new MenuManager();
        manager.add(new Separator(DashboardView.INFO_MENU_GROUP_NAME));
        config.menuAboutToShow(manager);
        var submenu = Arrays.stream(manager.getItems()).filter(MenuManager.class::isInstance)
                        .map(MenuManager.class::cast).findFirst().orElseThrow();
        var nativeMenu = new Menu(shell);
        try
        {
            for (var item : submenu.getItems())
                item.fill(nativeMenu, -1);
            Arrays.stream(nativeMenu.getItems()).filter(item -> item.getText().equals("ETF")).findFirst().orElseThrow()
                            .notifyListeners(SWT.Selection, new Event());
            assertEquals(WidgetFactory.HEATMAP_FEES.getLabel() + ", ETF", delegate.displayedLabel);
            assertFalse(reset(delegate).isEnabled());
        }
        finally
        {
            nativeMenu.dispose();
            manager.dispose();
        }
    }

    @Test
    public void olderDefaultIsPreservedUntilExplicitResetAndWhenCopied()
    {
        var dashboardData = data(new Client());
        var widget = WidgetFactory.HEATMAP_FEES.constructWidget();
        var oldLabel = WidgetFactory.HEATMAP_FEES.getLabel();
        widget.setLabel(oldLabel);
        var copy = WidgetFactory.HEATMAP_FEES.constructDelegate(widget.copy(), dashboardData);
        assertEquals(oldLabel, copy.getWidget().getLabel());
        assertTrue(reset(copy).isEnabled());
        assertEquals(oldLabel + ", " + Messages.PerformanceChartLabelEntirePortfolio, copy.getDefaultLabel());

        var delegate = new TestDelegate(copy.getWidget(), dashboardData);
        delegate.addConfig(new ClientFilterConfig(delegate));
        var period = new ReportingPeriodConfig(delegate);
        delegate.addConfig(period);
        period.setReportingPeriod(new ReportingPeriod.YearX(2026));
        assertEquals(oldLabel, delegate.displayedLabel);
        reset(delegate).run();
        assertEquals(oldLabel + ", " + Messages.PerformanceChartLabelEntirePortfolio + ", 2026",
                        delegate.displayedLabel);
        assertFalse(reset(delegate).isEnabled());
    }

    @Test
    public void widgetsWithoutSeriesOrPeriodsKeepOnlyTheirLocalizedName()
    {
        var widget = WidgetFactory.HEADING.constructNewWidget(data(new Client()));
        assertEquals(WidgetFactory.HEADING.getLabel(), widget.getDefaultLabel());
        assertFalse(reset(widget).isEnabled());
    }
}
