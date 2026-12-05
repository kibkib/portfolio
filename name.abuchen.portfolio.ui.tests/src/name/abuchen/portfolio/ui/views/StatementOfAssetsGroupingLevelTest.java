package name.abuchen.portfolio.ui.views;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.preference.PreferenceStore;
import org.junit.Test;

import name.abuchen.portfolio.junit.AccountBuilder;
import name.abuchen.portfolio.junit.PortfolioBuilder;
import name.abuchen.portfolio.junit.SecurityBuilder;
import name.abuchen.portfolio.junit.TaxonomyBuilder;
import name.abuchen.portfolio.junit.TestCurrencyConverter;
import name.abuchen.portfolio.model.Classification;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.money.CurrencyUnit;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.MoneyCollectors;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.snapshot.PerformanceIndex;
import name.abuchen.portfolio.model.CostMethod;
import name.abuchen.portfolio.model.TaxesAndFees;
import name.abuchen.portfolio.snapshot.filter.ClientFilter;
import name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.Element;
import name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.ElementValueProvider;
import name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.Model;
import name.abuchen.portfolio.util.Interval;

@SuppressWarnings("nls")
public class StatementOfAssetsGroupingLevelTest
{
    @Test
    public void testFinancialColumnsUseTheSameAssignmentsAsTheirGroups()
    {
        var client = new Client();
        var taxonomy = new TaxonomyBuilder().addClassification("stocks").addClassification("stocks", "europe")
                        .addTo(client);
        var rising = new SecurityBuilder().addPrice("2020-01-02", Values.Quote.factorize(100))
                        .addPrice("2020-02-01", Values.Quote.factorize(120)).assign(taxonomy, "stocks", 5000)
                        .assign(taxonomy, "europe", 5000).addTo(client);
        var falling = new SecurityBuilder().addPrice("2020-01-02", Values.Quote.factorize(100))
                        .addPrice("2020-02-01", Values.Quote.factorize(90)).assign(taxonomy, "europe").addTo(client);
        var account = new AccountBuilder().addTo(client);
        new PortfolioBuilder(account).inbound_delivery(rising, "2020-01-02", Values.Share.factorize(10), 100_001)
                        .inbound_delivery(falling, "2020-01-02", Values.Share.factorize(10), 100_000).addTo(client);

        var converter = new TestCurrencyConverter();
        var period = Interval.of(LocalDate.parse("2020-01-01"), LocalDate.parse("2020-02-01"));
        var stocks = taxonomy.getClassificationById("stocks");
        var directOnly = new Classification(null, "check", "check");
        directOnly.getAssignments().addAll(stocks.getAssignments());
        var directIndex = PerformanceIndex.forClassification(client, converter, directOnly, period, new ArrayList<>());
        var fullIndex = PerformanceIndex.forClassification(client, converter, stocks, period, new ArrayList<>());

        var cost = new ElementValueProvider(record -> record.getCost(CostMethod.FIFO, TaxesAndFees.INCLUDED),
                        values -> values.map(Money.class::cast).collect(MoneyCollectors.sum(CurrencyUnit.EUR)));
        var gains = new ElementValueProvider(record -> record.getCapitalGainsOnHoldings(CostMethod.FIFO),
                        values -> values.map(Money.class::cast).collect(MoneyCollectors.sum(CurrencyUnit.EUR)));
        var clientIndex = PerformanceIndex.forClient(client, converter, period, new ArrayList<>());
        var currency = CurrencyUnit.EUR;

        assertNotEquals(fullIndex.getFinalAccumulatedPercentage(), directIndex.getFinalAccumulatedPercentage(), 1e-10);
        assertNotEquals(fullIndex.getPerformanceIRR(), directIndex.getPerformanceIRR(), 1e-10);
        for (int level : List.of(1, 2, Integer.MAX_VALUE))
        {
            var model = new Model(new PreferenceStore(), client, ClientFilter.NO_FILTER, converter, period.getEnd(),
                            taxonomy, level);
            model.calculatePerformanceAndInjectIntoElements(currency, period);
            var category = model.getElements().stream().filter(e -> e.getSubject() == stocks).findFirst().orElseThrow();
            var total = model.getElements().stream().filter(Element::isGroupByTaxonomy).findFirst().orElseThrow();

            var expected = level == 1 ? fullIndex : directIndex;
            var actual = category.getPerformanceForCategoryTotals(currency, period);
            assertEquals(expected.getFinalAccumulatedPercentage(), actual.getFinalAccumulatedPercentage(), 1e-10);
            assertEquals(expected.getPerformanceIRR(), actual.getPerformanceIRR(), 1e-10);
            assertEquals(Money.of(currency, level == 1 ? 200_001 : 50_001), cost.getValue(category, currency, period));
            assertEquals(Money.of(currency, level == 1 ? 9999 : 10_000), gains.getValue(category, currency, period));
            assertEquals(Money.of(currency, 200_001), cost.getValue(total, currency, period));
            assertEquals(Money.of(currency, 9999), gains.getValue(total, currency, period));
            assertEquals(clientIndex.getFinalAccumulatedPercentage(),
                            total.getPerformanceForCategoryTotals(currency, period).getFinalAccumulatedPercentage(), 1e-10);
            assertEquals(clientIndex.getPerformanceIRR(),
                            total.getPerformanceForCategoryTotals(currency, period).getPerformanceIRR(), 1e-10);
        }
    }
}
