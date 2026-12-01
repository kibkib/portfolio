package name.abuchen.portfolio.ui.views;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.number.IsCloseTo.closeTo;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.jface.preference.PreferenceStore;
import org.junit.Test;

import name.abuchen.portfolio.junit.PortfolioBuilder;
import name.abuchen.portfolio.junit.SecurityBuilder;
import name.abuchen.portfolio.junit.TestCurrencyConverter;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Portfolio;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.money.CurrencyConverter;
import name.abuchen.portfolio.money.CurrencyUnit;
import name.abuchen.portfolio.money.Quote;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.snapshot.filter.ClientFilter;
import name.abuchen.portfolio.snapshot.filter.PortfolioClientFilter;
import name.abuchen.portfolio.snapshot.security.LazySecurityPerformanceSnapshot;
import name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.Element;
import name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.Model;
import name.abuchen.portfolio.util.Interval;

@SuppressWarnings("nls")
public class StatementOfAssetsLastPurchaseTest
{
    @Test
    public void testLastPurchaseRespectsDateAndPortfolioFilter()
    {
        var client = new Client();
        var security = new SecurityBuilder().addPrice("2015-01-10", Values.Quote.factorize(90)).addTo(client);
        var selected = new PortfolioBuilder() //
                        .buyPrice(security, "2015-01-01", 1, 80) //
                        .buy(security, "2015-01-03", Values.Share.factorize(1), Values.Amount.factorize(105),
                                        Values.Amount.factorize(5), 0) //
                        .sellPrice(security, "2015-01-04", 1, 95) //
                        .inbound_delivery(security, "2015-01-05", Values.Share.factorize(1),
                                        Values.Amount.factorize(115)) //
                        .buyPrice(security, "2015-01-11", 1, 120).addTo(client);
        new PortfolioBuilder().buyPrice(security, "2015-01-06", 1, 110).addTo(client);

        // The filter includes the portfolio but not its reference account.
        var filtered = createModel(client, new PortfolioClientFilter(selected));
        var element = findSecurity(filtered, security);
        assertThat(filtered.getLastPurchaseDate(element), is(LocalDate.parse("2015-01-03")));
        assertThat(filtered.getLastPurchasePrice(element),
                        is(Quote.of(CurrencyUnit.EUR, Values.Quote.factorize(100))));
        assertThat(filtered.getChangeSinceLastPurchase(element), closeTo(-0.1, 0.000001));

        var unfiltered = createModel(client, ClientFilter.NO_FILTER);
        element = findSecurity(unfiltered, security);
        assertThat(unfiltered.getLastPurchaseDate(element), is(LocalDate.parse("2015-01-06")));
        assertThat(unfiltered.getLastPurchasePrice(element),
                        is(Quote.of(CurrencyUnit.EUR, Values.Quote.factorize(110))));
    }

    @Test
    public void testNoPurchase()
    {
        var client = new Client();
        var security = new SecurityBuilder().addPrice("2015-01-10", Values.Quote.factorize(90)).addTo(client);
        new PortfolioBuilder().inbound_delivery(security, "2015-01-05", Values.Share.factorize(1),
                        Values.Amount.factorize(100)).addTo(client);

        var model = createModel(client, ClientFilter.NO_FILTER);
        var element = findSecurity(model, security);
        assertThat(model.getLastPurchaseDate(element), nullValue());
        assertThat(model.getLastPurchasePrice(element), nullValue());
        assertThat(model.getChangeSinceLastPurchase(element), nullValue());
    }

    @Test
    public void testLastPurchaseBeforeReportingPeriod()
    {
        var client = new Client();
        var security = new SecurityBuilder().addPrice("2015-01-10", Values.Quote.factorize(90))
                        .addPrice("2015-01-20", Values.Quote.factorize(120)).addTo(client);
        var selected = new PortfolioBuilder().buyPrice(security, "2015-01-01", 1, 100)
                        .buyPrice(security, "2015-01-15", 1, 110).addTo(client);
        new PortfolioBuilder().buyPrice(security, "2015-01-09", 1, 80).addTo(client);

        var converter = new TestCurrencyConverter();
        var period = Interval.of(LocalDate.parse("2015-01-05"), LocalDate.parse("2015-01-10"));
        var filteredClient = new PortfolioClientFilter(selected).filter(client);
        var performance = LazySecurityPerformanceSnapshot.create(filteredClient, converter, period);
        var record = performance.getRecord(security).orElseThrow();
        var purchases = new LastPurchaseSnapshot(filteredClient, converter, period.getEnd());

        assertThat(purchases.getDate(security), is(LocalDate.parse("2015-01-01")));
        assertThat(purchases.getPrice(security), is(Quote.of(CurrencyUnit.EUR, Values.Quote.factorize(100))));
        assertThat(purchases.getChange(security, record.getLatestSecurityPrice()), closeTo(-0.1, 0.000001));
        assertThat(purchases.getChange(security, null), nullValue());
        assertThat(purchases.getChange(security, new SecurityPrice(period.getEnd(), 0)), nullValue());

        // The securities list uses the entire client and the quote at its valuation date.
        var date = LocalDate.parse("2015-01-20");
        var allPurchases = new LastPurchaseSnapshot(client, converter, date);
        assertThat(allPurchases.getDate(security), is(LocalDate.parse("2015-01-15")));
        assertThat(allPurchases.getPrice(security), is(Quote.of(CurrencyUnit.EUR, Values.Quote.factorize(110))));
        assertThat(allPurchases.getChange(security, security.getSecurityPrice(date)),
                        closeTo(120.0 / 110 - 1, 0.000001));
    }

    @Test
    public void testLazyPurchaseLookupAndCachedPrice()
    {
        var portfolioReads = new AtomicInteger();
        var converterCalls = new AtomicInteger();
        var client = new Client()
        {
            @Override
            public List<Portfolio> getPortfolios()
            {
                portfolioReads.incrementAndGet();
                return super.getPortfolios();
            }
        };
        var converter = new TestCurrencyConverter()
        {
            @Override
            public CurrencyConverter with(String currencyCode)
            {
                converterCalls.incrementAndGet();
                return super.with(currencyCode);
            }
        };
        var security = new SecurityBuilder().addTo(client);
        var withoutPurchase = new SecurityBuilder().addTo(client);
        new PortfolioBuilder().buyPrice(security, "2015-01-01", 1, 100).addTo(client);
        portfolioReads.set(0);

        var date = LocalDate.parse("2015-01-10");
        var purchases = new LastPurchaseSnapshot(client, converter, date);
        assertThat(portfolioReads.get(), is(0));
        assertThat(converterCalls.get(), is(0));

        // The first date lookup loads the purchase history but does not calculate prices.
        assertThat(purchases.getDate(security), is(LocalDate.parse("2015-01-01")));
        assertThat(portfolioReads.get(), is(1));
        assertThat(converterCalls.get(), is(0));

        var price = Quote.of(CurrencyUnit.EUR, Values.Quote.factorize(100));
        assertThat(purchases.getPrice(security), is(price));
        assertThat(purchases.getPrice(security), is(price));
        assertThat(purchases.getChange(security, new SecurityPrice(date, Values.Quote.factorize(90))),
                        closeTo(-0.1, 0.000001));
        assertThat(purchases.getChange(security, new SecurityPrice(date, Values.Quote.factorize(120))),
                        closeTo(0.2, 0.000001));
        assertThat(purchases.getPrice(withoutPurchase), nullValue());
        assertThat(purchases.getPrice(withoutPurchase), nullValue());
        assertThat(portfolioReads.get(), is(1));
        assertThat(converterCalls.get(), is(1));

        // Rebuilding the snapshot discards both caches.
        var refreshed = new LastPurchaseSnapshot(client, converter, date);
        assertThat(refreshed.getPrice(security), is(price));
        assertThat(portfolioReads.get(), is(2));
        assertThat(converterCalls.get(), is(2));
    }

    private Model createModel(Client client, ClientFilter filter)
    {
        return new Model(new PreferenceStore(), client, filter, new TestCurrencyConverter(),
                        LocalDate.parse("2015-01-10"), null);
    }

    private Element findSecurity(Model model, Security security)
    {
        return model.getElements().stream().filter(Element::isSecurity).filter(e -> e.getSecurity().equals(security))
                        .findFirst().orElseThrow();
    }
}
