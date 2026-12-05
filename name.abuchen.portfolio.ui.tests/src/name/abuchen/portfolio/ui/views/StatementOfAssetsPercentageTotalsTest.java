package name.abuchen.portfolio.ui.views;

import static name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.PercentageMetric.ABSOLUTE_PERFORMANCE;
import static name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.PercentageMetric.FIFO;
import static name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.PercentageMetric.MOVING_AVERAGE;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import name.abuchen.portfolio.junit.AccountBuilder;
import name.abuchen.portfolio.junit.PortfolioBuilder;
import name.abuchen.portfolio.junit.SecurityBuilder;
import name.abuchen.portfolio.junit.TaxonomyBuilder;
import name.abuchen.portfolio.junit.TestCurrencyConverter;
import name.abuchen.portfolio.model.AccountTransaction;
import name.abuchen.portfolio.model.Classification;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.CostMethod;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.Taxonomy;
import name.abuchen.portfolio.money.CurrencyUnit;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.MoneyCollectors;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.snapshot.filter.ClientFilter;
import name.abuchen.portfolio.snapshot.filter.PortfolioClientFilter;
import name.abuchen.portfolio.snapshot.security.LazySecurityPerformanceRecord;
import name.abuchen.portfolio.ui.util.TableViewerCSVExporter;
import name.abuchen.portfolio.ui.util.viewers.OptionLabelProvider;
import name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.Element;
import name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.ElementValueProvider;
import name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.Model;
import name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.PercentageMetric;
import name.abuchen.portfolio.util.Interval;
import name.abuchen.portfolio.util.TextUtil;

@SuppressWarnings("nls")
public class StatementOfAssetsPercentageTotalsTest
{
    private static final String EUR = CurrencyUnit.EUR;
    private static final String USD = CurrencyUnit.USD;
    private static final LocalDate END = LocalDate.parse("2015-01-16");
    private static final Interval PERIOD = Interval.of(LocalDate.parse("2014-12-31"), END);
    private static final long ONE_SHARE = Values.Share.factorize(1);

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void testUsesCombinedBasesAndMatchesMonetaryTotalsAtEveryGroupingLevel()
    {
        var client = new Client();
        var taxonomy = new TaxonomyBuilder().addClassification("stocks").addClassification("stocks", "europe")
                        .addTo(client);
        var a = new SecurityBuilder().addPrice("2015-01-16", Values.Quote.factorize(300))
                        .assign(taxonomy, "stocks", 4000).assign(taxonomy, "europe", 6000).addTo(client);
        var b = new SecurityBuilder().addPrice("2015-01-16", Values.Quote.factorize(180)).addTo(client);
        var account = new AccountBuilder().addTo(client);
        new PortfolioBuilder(account).buy(a, "2015-01-02", ONE_SHARE, 10_000)
                        .buy(a, "2015-01-05", ONE_SHARE, 20_000).sell(a, "2015-01-07", ONE_SHARE, 25_000)
                        .buy(b, "2015-01-02", ONE_SHARE, 30_000).addTo(client);

        for (int level : List.of(1, 2, Integer.MAX_VALUE))
        {
            var model = model(client, ClientFilter.NO_FILTER, taxonomy, level, END);
            for (Element total : model.getElements().stream().filter(Element::isGroupByTaxonomy).toList())
                assertCombined(model, total);

            var stocks = category(model, "stocks");
            assertPercentages(model, stocks, 0.5, 1, 250d / 300);
            assertMoney(stocks, r -> r.getCapitalGainsOnHoldings(CostMethod.FIFO), level == 1 ? 10_000 : 4_000);
            if (level > 1)
            {
                var europe = category(model, "europe");
                assertPercentages(model, europe, 0.5, 1, 250d / 300);
                assertMoney(europe, r -> r.getCapitalGainsOnHoldings(CostMethod.FIFO), 6_000);
            }
            assertPercentages(model, category(model, Classification.UNASSIGNED_ID), -0.4, -0.4, -0.4);

            model.setHideTotalsAtTheTop(true);
            assertCombined(model, total(model));
        }

        var ungrouped = model(client, ClientFilter.NO_FILTER, null, 1, END);
        assertCombined(ungrouped, total(ungrouped));
    }

    @Test
    public void testMatchesExistingFeesTaxesAndDividendsAndExcludesAnEntirelySoldSecurity()
    {
        var client = new Client();
        var a = security(client, 120);
        var sold = security(client, 110);
        var account = new AccountBuilder().dividend("2015-01-08", 500, 100, a).addTo(client);
        var fee = new AccountTransaction(LocalDate.parse("2015-01-09").atStartOfDay(), EUR, 100, a,
                        AccountTransaction.Type.FEES);
        account.addTransaction(fee);
        new PortfolioBuilder(account).buy(a, "2015-01-02", ONE_SHARE, 10_300, 200, 100)
                        .buy(sold, "2015-01-02", ONE_SHARE, 10_000).sell(sold, "2015-01-08", ONE_SHARE, 11_000)
                        .addTo(client);

        var snapshot = name.abuchen.portfolio.snapshot.security.LazySecurityPerformanceSnapshot.create(client,
                        new TestCurrencyConverter(), PERIOD);
        assertEquals(Money.of(EUR, 1000), snapshot.getRecord(sold).orElseThrow().getDelta());
        var model = model(client, ClientFilter.NO_FILTER, null, 1, END);
        var total = total(model);
        assertPercentages(model, total, 17d / 103, 17d / 103, 21d / 103);
        assertMoney(total, LazySecurityPerformanceRecord::getDelta, 2100);
        assertMoney(total, r -> r.getCapitalGainsOnHoldings(CostMethod.FIFO), 1700);
    }

    @Test
    public void testRoundsTheGroupInputsWithoutChangingTheReportTotal()
    {
        var client = new Client();
        var taxonomy = new TaxonomyBuilder().addClassification("a").addClassification("b").addTo(client);
        var security = new SecurityBuilder().addPrice("2015-01-16", Values.Quote.factorize(0.03))
                        .assign(taxonomy, "a", 5000).assign(taxonomy, "b", 5000).addTo(client);
        new PortfolioBuilder(new AccountBuilder().addTo(client))
                        .inbound_delivery(security, "2015-01-02", ONE_SHARE, 2).addTo(client);
        var model = model(client, ClientFilter.NO_FILTER, taxonomy, 1, END);

        for (String id : List.of("a", "b"))
        {
            var category = category(model, id);
            assertPercentages(model, category, 1, 1, 1);
            assertMoney(category, LazySecurityPerformanceRecord::getDelta, 1);
        }
        assertPercentages(model, total(model), 0.5, 0.5, 0.5);
        assertMoney(total(model), LazySecurityPerformanceRecord::getDelta, 1);
    }

    @Test
    public void testLeavesUndefinedAndCashOnlyAggregatesBlankAndShowsRealZero()
    {
        var client = new Client();
        var empty = model(client, ClientFilter.NO_FILTER, null, 1, END);
        for (var metric : PercentageMetric.values())
            assertNull(empty.getPercentageTotal(total(empty), EUR, PERIOD, metric));

        var taxonomy = new TaxonomyBuilder().addClassification("cash").addClassification("free")
                        .addClassification("unchanged").addTo(client);
        var cash = new AccountBuilder().deposit_("2015-01-02", 5000)
                        .assign(taxonomy, "cash", Classification.ONE_HUNDRED_PERCENT).addTo(client);
        var free = new SecurityBuilder().addPrice("2015-01-16", Values.Quote.factorize(10))
                        .assign(taxonomy, "free").addTo(client);
        var unchanged = new SecurityBuilder().addPrice("2015-01-16", Values.Quote.factorize(10))
                        .assign(taxonomy, "unchanged").addTo(client);
        new PortfolioBuilder(cash).inbound_delivery(free, "2015-01-02", ONE_SHARE, 0)
                        .inbound_delivery(unchanged, "2015-01-02", ONE_SHARE, 1000).addTo(client);
        var model = model(client, ClientFilter.NO_FILTER, taxonomy, 1, END);
        for (var metric : PercentageMetric.values())
        {
            assertNull(model.getPercentageTotal(category(model, "cash"), EUR, PERIOD, metric));
            assertNull(model.getPercentageTotal(category(model, "free"), EUR, PERIOD, metric));
        }
        assertPercentages(model, category(model, "unchanged"), 0, 0, 0);
    }

    @Test
    public void testSeparatesCachedPeriodsAndCurrenciesAndRefreshesWithANewModel()
    {
        var client = new Client();
        var a = new SecurityBuilder().addPrice("2015-01-02", Values.Quote.factorize(100))
                        .addPrice("2015-01-05", Values.Quote.factorize(110))
                        .addPrice("2015-01-16", Values.Quote.factorize(120)).addTo(client);
        var b = security(client, 80);
        var accountA = new AccountBuilder().addTo(client);
        var accountB = new AccountBuilder().addTo(client);
        var portfolioA = new PortfolioBuilder(accountA).buy(a, "2015-01-02", ONE_SHARE, 10_000).addTo(client);
        new PortfolioBuilder(accountB).buy(b, "2015-01-02", ONE_SHARE, 10_000).addTo(client);
        var model = model(client, new PortfolioClientFilter(portfolioA), null, 1, END);
        var total = total(model);

        assertEquals(0.2, model.getPercentageTotal(total, EUR, PERIOD, ABSOLUTE_PERFORMANCE), 1e-10);
        var shorter = Interval.of(LocalDate.parse("2015-01-05"), END);
        assertEquals(10d / 110, model.getPercentageTotal(total, EUR, shorter, ABSOLUTE_PERFORMANCE), 1e-10);
        assertEquals(1863d / 12043, model.getPercentageTotal(total, USD, PERIOD, ABSOLUTE_PERFORMANCE), 1e-10);
        assertEquals(0.2, model.getPercentageTotal(total, EUR, PERIOD, ABSOLUTE_PERFORMANCE), 1e-10);

        var unfiltered = model(client, ClientFilter.NO_FILTER, null, 1, END);
        assertPercentages(unfiltered, total(unfiltered), 0, 0, 0);
        var earlier = LocalDate.parse("2015-01-05");
        var historical = model(client, new PortfolioClientFilter(portfolioA), null, 1, earlier);
        assertEquals(0.1, historical.getPercentageTotal(total(historical), EUR, Interval.of(PERIOD.getStart(), earlier),
                        ABSOLUTE_PERFORMANCE), 1e-10);

        a.getSecurityPrice(END).setValue(Values.Quote.factorize(130));
        var refreshed = model(client, new PortfolioClientFilter(portfolioA), null, 1, END);
        assertPercentages(refreshed, total(refreshed), 0.3, 0.3, 0.3);
    }

    @Test
    public void testTableAndCsvUseTheSamePercentageAndFoldingKeepsTheTotal() throws Exception
    {
        var client = new Client();
        var taxonomy = new TaxonomyBuilder().addClassification("stocks").addTo(client);
        var security = new SecurityBuilder().addPrice("2015-01-16", Values.Quote.factorize(120))
                        .assign(taxonomy, "stocks").addTo(client);
        new PortfolioBuilder(new AccountBuilder().addTo(client)).buy(security, "2015-01-02", ONE_SHARE, 10_000)
                        .addTo(client);
        var model = model(client, ClientFilter.NO_FILTER, taxonomy, 1, END);
        var viewer = new StatementOfAssetsViewer(mock(StatementOfAssetsView.class), client);
        var tableViewer = mock(TableViewer.class);
        setField(viewer, "assets", tableViewer);
        setField(viewer, "model", model);
        setField(viewer, "preference", new PreferenceStore());
        setField(viewer, "taxonomy", taxonomy);
        var providerClass = Class.forName(StatementOfAssetsViewer.class.getName() + "$ReportingPeriodLabelProvider");
        var constructor = providerClass.getDeclaredConstructor(StatementOfAssetsViewer.class, PercentageMetric.class);
        constructor.setAccessible(true);
        var label = (OptionLabelProvider<?>) constructor.newInstance(viewer, ABSOLUTE_PERFORMANCE);
        var group = category(model, "stocks");
        var total = total(model);
        assertNull(label.getText(total, null));

        viewer.enablePercentageTotals();
        String formatted = Values.Percent2.format(0.2);
        assertEquals(formatted, label.getText(total, null));
        assertEquals(formatted, label.getText(group, null));

        var fold = StatementOfAssetsViewer.class.getDeclaredMethod("setCollapsed", Element.class, boolean.class);
        fold.setAccessible(true);
        fold.invoke(viewer, group, true);
        assertEquals(formatted, label.getText(total, null));
        assertEquals(formatted, label.getText(group, null));

        var table = mock(Table.class);
        var column = mock(TableColumn.class);
        var totalRow = mock(TableItem.class);
        when(tableViewer.getTable()).thenReturn(table);
        when(tableViewer.getLabelProvider(0)).thenReturn(label);
        when(table.getColumnCount()).thenReturn(1);
        when(table.getColumns()).thenReturn(new TableColumn[] { column });
        when(table.getItems()).thenReturn(new TableItem[] { totalRow });
        when(column.getText()).thenReturn("Absolute Performance %");
        when(totalRow.getText(0)).thenReturn(label.getText(total, null));
        var file = temporaryFolder.newFile();
        var exporter = new TableViewerCSVExporter(tableViewer)
        {
            void write() throws java.io.IOException
            {
                writeToFile(file);
            }
        };
        exporter.write();
        assertEquals(List.of("Absolute Performance %", TextUtil.sanitizeFormattedNumber(formatted)),
                        Files.readAllLines(file.toPath()));
    }

    private static void setField(StatementOfAssetsViewer viewer, String name, Object value)
                    throws ReflectiveOperationException
    {
        var field = StatementOfAssetsViewer.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(viewer, value);
    }

    private static Security security(Client client, int price)
    {
        return new SecurityBuilder().addPrice("2015-01-16", Values.Quote.factorize(price)).addTo(client);
    }

    private static Model model(Client client, ClientFilter filter, Taxonomy taxonomy, int level, LocalDate date)
    {
        return new Model(new PreferenceStore(), client, filter, new TestCurrencyConverter(), date, taxonomy, level);
    }

    private static Element total(Model model)
    {
        return model.getElements().stream().filter(Element::isGroupByTaxonomy).findFirst().orElseThrow();
    }

    private static Element category(Model model, String id)
    {
        return model.getElements().stream().filter(Element::isCategory)
                        .filter(e -> id.equals(e.getCategory().getClassification().getId())).findFirst().orElseThrow();
    }

    private static void assertPercentages(Model model, Element row, double fifo, double average, double absolute)
    {
        assertEquals(fifo, model.getPercentageTotal(row, EUR, PERIOD, FIFO), 1e-10);
        assertEquals(average, model.getPercentageTotal(row, EUR, PERIOD, MOVING_AVERAGE), 1e-10);
        assertEquals(absolute, model.getPercentageTotal(row, EUR, PERIOD, ABSOLUTE_PERFORMANCE), 1e-10);
    }

    private static void assertMoney(Element row, Function<LazySecurityPerformanceRecord, Money> metric, long amount)
    {
        var provider = new ElementValueProvider(metric,
                        values -> values.map(Money.class::cast).collect(MoneyCollectors.sum(EUR)));
        assertEquals(Money.of(EUR, amount), provider.getValue(row, EUR, PERIOD));
    }

    private static void assertCombined(Model model, Element total)
    {
        assertPercentages(model, total, -20d / 500, 30d / 450, 130d / 600);
        assertMoney(total, r -> r.getCapitalGainsOnHoldings(CostMethod.FIFO), -2000);
        assertMoney(total, r -> r.getCapitalGainsOnHoldings(CostMethod.MOVING_AVERAGE), 3000);
        assertMoney(total, LazySecurityPerformanceRecord::getDelta, 13_000);
    }
}
