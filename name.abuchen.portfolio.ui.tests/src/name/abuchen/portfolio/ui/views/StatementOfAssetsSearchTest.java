package name.abuchen.portfolio.ui.views;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.eclipse.jface.preference.PreferenceStore;
import org.junit.Test;

import name.abuchen.portfolio.junit.AccountBuilder;
import name.abuchen.portfolio.junit.PortfolioBuilder;
import name.abuchen.portfolio.junit.SecurityBuilder;
import name.abuchen.portfolio.junit.TaxonomyBuilder;
import name.abuchen.portfolio.junit.TestCurrencyConverter;
import name.abuchen.portfolio.model.Account;
import name.abuchen.portfolio.model.Classification;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Portfolio;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.Taxonomy;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.MoneyCollectors;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.snapshot.filter.ClientFilter;
import name.abuchen.portfolio.snapshot.filter.PortfolioClientFilter;
import name.abuchen.portfolio.snapshot.security.LazySecurityPerformanceRecord;
import name.abuchen.portfolio.ui.util.searchfilter.SecuritySearchField;
import name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.Element;
import name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.ElementValueProvider;
import name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.Model;
import name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.SearchFilter;
import name.abuchen.portfolio.util.Interval;

@SuppressWarnings("nls")
public class StatementOfAssetsSearchTest
{
    private static final LocalDate END = LocalDate.of(2023, 1, 10);
    private static final Interval PERIOD = Interval.of(LocalDate.of(2023, 1, 1), END);

    private final Client client = new Client();
    private final Taxonomy taxonomy = new TaxonomyBuilder().addClassification("stocks")
                    .addClassification("stocks", "us").addClassification("bonds").addTo(client);
    private final Security alpha = new SecurityBuilder().addPrice(END.toString(), Values.Quote.factorize(130))
                    .assign(taxonomy, "us", 10000).addTo(client);
    private final Security beta = new SecurityBuilder().addPrice(END.toString(), Values.Quote.factorize(240))
                    .assign(taxonomy, "us", 10000).addTo(client);
    private final Account cash = new AccountBuilder().deposit_("2023-01-02", Values.Amount.factorize(500))
                    .addTo(client);
    private final Account otherCash = new AccountBuilder().addTo(client);
    private final Portfolio first = new PortfolioBuilder(cash)
                    .inbound_delivery(alpha, "2023-01-02", Values.Share.factorize(1), Values.Amount.factorize(100))
                    .addTo(client);

    public StatementOfAssetsSearchTest()
    {
        alpha.setName("Alpha [fund]");
        alpha.setTickerSymbol("ALP");
        alpha.setIsin("US0000000001");
        alpha.setWkn("A12345");
        alpha.setNote("long-term allocation");
        beta.setName("Beta bond");
        cash.setName("Cash reserve");
        new PortfolioBuilder(otherCash)
                        .inbound_delivery(beta, "2023-01-02", Values.Share.factorize(1), Values.Amount.factorize(200))
                        .addTo(client);
    }

    @Test
    public void searchMatchesTheExistingSecurityFieldsAndPreservesRelevantGroups()
    {
        var model = model(ClientFilter.NO_FILTER, taxonomy);
        var search = new SearchFilter();
        for (String query : List.of("alpha", "[fund]", " alp ", "us0000000001", "A12345", "long-term"))
        {
            search.setPattern(SecuritySearchField.pattern(query));
            var matches = visible(model, search);
            assertEquals(List.of(alpha), matches.stream().filter(Element::isSecurity).map(Element::getSecurity).toList());
            var row = matches.stream().filter(Element::isSecurity).findFirst().orElseThrow();
            assertTrue(matches.contains(row.getParent()));
            assertEquals(1, matches.stream().filter(Element::isCategory).count());
            assertEquals(2, matches.stream().filter(Element::isGroupByTaxonomy).count());
        }

        search.setPattern(SecuritySearchField.pattern("cash reserve"));
        assertTrue(visible(model, search).stream().anyMatch(Element::isAccount));
        assertFalse(visible(model, search).stream().anyMatch(Element::isSecurity));
        search.setPattern(SecuritySearchField.pattern("missing"));
        assertTrue(visible(model, search).stream().allMatch(Element::isGroupByTaxonomy));
        search.setPattern(SecuritySearchField.pattern("   "));
        assertEquals(model.getElements(), visible(model, search));
    }

    @Test
    public void searchIntersectsPortfolioFilterAndWorksWithoutTaxonomy()
    {
        var model = model(new PortfolioClientFilter(first, cash), null);
        var search = new SearchFilter();
        search.setPattern(SecuritySearchField.pattern("Beta"));
        assertTrue(visible(model, search).stream().allMatch(Element::isGroupByTaxonomy));
        search.setPattern(SecuritySearchField.pattern("ALP"));
        assertEquals(List.of(alpha), visible(model, search).stream().filter(Element::isSecurity)
                        .map(Element::getSecurity).toList());
        assertFalse(visible(model, search).stream().anyMatch(Element::isCategory));
        search.setPattern(SecuritySearchField.pattern(""));
        assertEquals(model.getElements(), visible(model, search));
        assertFalse(model.getElements().stream().anyMatch(e -> e.isSecurity() && e.getSecurity() == beta));
    }

    @Test
    public void searchOnlyChangesVisibleRowsAndRetainsCalculatedValuesAndFullGroupChildren()
    {
        var model = model(ClientFilter.NO_FILTER, taxonomy);
        var all = model.getElements();
        var total = all.stream().filter(Element::isGroupByTaxonomy).findFirst().orElseThrow();
        var firstRow = all.stream().filter(e -> e.isSecurity() && e.getSecurity() == alpha).findFirst().orElseThrow();
        var amountProvider = new ElementValueProvider(LazySecurityPerformanceRecord::getDelta,
                        values -> values.map(Money.class::cast).collect(MoneyCollectors.sum("EUR")));
        model.calculatePerformanceAndInjectIntoElements("EUR", PERIOD);
        var valuations = all.stream().map(Element::getValuation).toList();
        var absolute = amountProvider.getValue(total, "EUR", PERIOD);
        var record = firstRow.getPerformance("EUR", PERIOD);
        var children = total.getChildren().flatMap(Element::getChildren).count();
        var group = firstRow.getParent();
        var groupAbsolute = amountProvider.getValue(group, "EUR", PERIOD);
        assertEquals(Money.of("EUR", Values.Amount.factorize(70)), absolute);
        assertEquals(absolute, groupAbsolute);

        var search = new SearchFilter();
        search.setPattern(SecuritySearchField.pattern("ALP"));
        assertFalse(visible(model, search).stream().anyMatch(e -> e.isSecurity() && e.getSecurity() == beta));
        assertEquals(all, model.getElements());
        assertEquals(valuations, all.stream().map(Element::getValuation).toList());
        assertEquals(absolute, amountProvider.getValue(total, "EUR", PERIOD));
        assertEquals(groupAbsolute, amountProvider.getValue(group, "EUR", PERIOD));
        assertEquals(record, firstRow.getPerformance("EUR", PERIOD));
        assertEquals(children, total.getChildren().flatMap(Element::getChildren).count());

        search.setPattern(SecuritySearchField.pattern(""));
        assertEquals(all, visible(model, search));
    }

    @Test
    public void searchKeepsEveryGroupContainingAnAllocatedSecurity()
    {
        taxonomy.getClassificationById("us").getAssignments().stream()
                        .filter(assignment -> assignment.getInvestmentVehicle() == alpha).findFirst().orElseThrow()
                        .setWeight(5000);
        taxonomy.getClassificationById("bonds").addAssignment(new Classification.Assignment(alpha, 5000));
        var model = model(ClientFilter.NO_FILTER, taxonomy);
        var search = new SearchFilter();
        search.setPattern(SecuritySearchField.pattern("ALP"));
        var matches = visible(model, search);
        assertEquals(2, matches.stream().filter(Element::isCategory).count());
        assertEquals(2, matches.stream().filter(Element::isSecurity).count());
        for (var row : matches.stream().filter(Element::isSecurity).toList())
        {
            assertEquals(alpha, row.getSecurity());
            assertTrue(matches.contains(row.getParent()));
        }
    }

    private Model model(ClientFilter filter, Taxonomy grouping)
    {
        return new Model(new PreferenceStore(), client, filter, new TestCurrencyConverter(), END, grouping);
    }

    private static List<Element> visible(Model model, SearchFilter filter)
    {
        return model.getElements().stream().filter(row -> filter.select(null, null, row)).toList();
    }
}
