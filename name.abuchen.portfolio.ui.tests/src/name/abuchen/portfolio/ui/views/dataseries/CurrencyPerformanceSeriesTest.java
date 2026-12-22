package name.abuchen.portfolio.ui.views.dataseries;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import java.time.LocalDate;

import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.junit.Test;

import name.abuchen.portfolio.model.Account;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Portfolio;
import name.abuchen.portfolio.model.PortfolioTransaction;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.ui.util.chart.TimelineChart;
import name.abuchen.portfolio.ui.views.dataseries.CurrencyPerformanceSeries.Metric;
import name.abuchen.portfolio.ui.views.dataseries.DataSeries.ClientDataSeries;
import name.abuchen.portfolio.util.Interval;

@SuppressWarnings("nls")
public class CurrencyPerformanceSeriesTest
{
    @Test
    public void dailyValuesMatchEndpointsWithOneClosingRate()
    {
        var start = LocalDate.of(2023, 1, 1);
        var end = start.plusDays(2);
        var client = new Client();
        client.setBaseCurrency("CZK");
        var account = new Account("Account");
        account.setCurrencyCode("CZK");
        client.addAccount(account);
        var portfolio = new Portfolio();
        portfolio.setReferenceAccount(account);
        client.addPortfolio(portfolio);
        var exchange = new Security("USD/CZK", "USD");
        exchange.setTargetCurrencyCode("CZK");
        exchange.addPrice(new SecurityPrice(start, Values.Quote.factorize(22)));
        exchange.addPrice(new SecurityPrice(start.plusDays(1), Values.Quote.factorize(23)));
        exchange.addPrice(new SecurityPrice(end, Values.Quote.factorize(21)));
        client.addSecurity(exchange);
        var security = new Security("Security", "USD");
        security.addPrice(new SecurityPrice(start, Values.Quote.factorize(100)));
        security.addPrice(new SecurityPrice(start.plusDays(1), Values.Quote.factorize(110)));
        security.addPrice(new SecurityPrice(end, Values.Quote.factorize(120)));
        client.addSecurity(security);
        portfolio.addTransaction(new PortfolioTransaction(start.atStartOfDay(), "USD", Values.Amount.factorize(100),
                        security, Values.Share.factorize(1), PortfolioTransaction.Type.DELIVERY_INBOUND, 0, 0));
        var cache = new DataSeriesCache(client, new ExchangeRateProviderFactory(client));
        var base = new DataSeries(DataSeries.Type.CLIENT, ClientDataSeries.TOTALS, "Client", null);
        var interval = Interval.of(start, end);
        var result = cache.lookupCurrency(base, interval);
        var actual = cache.lookup(base, interval).calculateDelta()[2];
        var neutral = result.amount(Metric.ABSOLUTE);
        assertEquals(Values.Amount.factorize(420), neutral.getAmount());
        var daily = result.series(Metric.ABSOLUTE);
        assertEquals(0, daily.values()[0], 0);
        assertEquals(210, daily.values()[1], 0);
        assertEquals(420, daily.values()[2], 0);
        assertEquals(neutral, result.amount(Metric.ABSOLUTE));
        assertEquals(actual - neutral.getAmount(), result.amount(Metric.ABSOLUTE_EFFECT).getAmount());
        assertEquals(cache.lookup(base, interval).getFinalAccumulatedPercentage() - result.percentage(Metric.TTWROR),
                        result.percentage(Metric.POINTS_EFFECT), 0);
        var derived = new DataSeries(DataSeries.Type.DERIVED_DATA_SERIES,
                        new DerivedDataSeries(base, ClientDataSeries.FX_NEUTRAL_ABSOLUTE_SELECTED), "Derived", new RGB(32, 64, 128));
        assertSame(result, cache.lookupCurrency(derived, interval));
        assertEquals(32000, actual);
        assertEquals(-100, result.series(Metric.ABSOLUTE_EFFECT).values()[2], 0);
        var performance = new DataSeries(DataSeries.Type.DERIVED_DATA_SERIES,
                        new DerivedDataSeries(base, ClientDataSeries.FX_NEUTRAL_TTWROR), "Performance", new RGB(32, 64, 128));
        var shell = new Shell(Display.getDefault());
        try
        {
            var chart = new TimelineChart(shell);
            var builder = new PerformanceChartSeriesBuilder(chart, cache);
            builder.build(performance, interval, null);
            assertEquals(result.percentage(Metric.TTWROR), chart.getSeriesSet().getSeries(performance.getUUID()).getYSeries()[2], 0);
            new StatementOfAssetsSeriesBuilder(chart, cache).build(derived, interval);
            assertEquals(neutral.getAmount() / Values.Amount.divider(), chart.getSeriesSet().getSeries(derived.getUUID()).getYSeries()[2], 0);
        }
        finally
        {
            shell.dispose();
        }
        assertEquals(result.percentage(Metric.POINTS_EFFECT), result.series(Metric.POINTS_EFFECT).values()[2], 0);
    }
}
