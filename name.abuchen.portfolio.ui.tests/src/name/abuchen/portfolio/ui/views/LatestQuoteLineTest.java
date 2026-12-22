package name.abuchen.portfolio.ui.views;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.function.ToDoubleFunction;

import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.junit.Test;

import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.LatestSecurityPrice;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.util.chart.TimelineSeriesModel;
import name.abuchen.portfolio.ui.views.SecuritiesChart.ChartInterval;
import name.abuchen.portfolio.ui.views.SecuritiesChart.ChartRange;
import name.abuchen.portfolio.ui.views.securitychart.ChartCurrencyConverter;
import name.abuchen.portfolio.ui.views.securitychart.PriceTimelineChart;

@SuppressWarnings("nls")
public class LatestQuoteLineTest
{
    private static final LocalDate START = LocalDate.of(2026, 11, 1);
    private static final LocalDate END = START.plusDays(2);
    private static final LocalDate LATEST = END.plusDays(5);

    @Test
    public void supplementaryCurveUsesTheLiveValuationQuoteWithoutAddingAReferenceLine()
    {
        var shell = new Shell(Display.getDefault());
        try
        {
            var client = new Client();
            client.setBaseCurrency("EUR");
            client.setProperty("security-chart-details", "SCALING_LINEAR,SHOW_LATEST_QUOTE,SHOW_MAIN_HORIZONTAL_LINES");
            var exchange = new Security("USD/EUR", "USD");
            exchange.setTargetCurrencyCode("EUR");
            exchange.addPrice(price(START, 0.9));
            exchange.addPrice(price(END, 0.8));
            client.addSecurity(exchange);
            var security = new Security("Security", "USD");
            security.addPrice(price(START, 120));
            security.addPrice(price(END, 129.16));
            security.setLatest(latest(END, 129.25));
            client.addSecurity(security);
            SecuritiesChart.savePreferredCurrency(client, "EUR");
            SecuritiesChart.toggleAdditionalCurrency(client, SecuritiesChart.SECURITY_CURRENCY);
            var view = new SecuritiesChart(shell, client, new ExchangeRateProviderFactory(client));
            view.setIntervalOption(SecuritiesChart.IntervalOption.ALL);
            view.updateChart(client, client, new Security[] { security });
            var chart = (PriceTimelineChart) ((Composite) view.getControl()).getChildren()[0];
            assertEquals(3, chart.getSeriesSet().getSeries().length);
            var primary = chart.getSeriesSet().getSeries(Messages.ColumnQuote);
            var supplementary = chart.getSeriesSet().getSeries(SecuritiesChart.ADDITIONAL_SERIES_PREFIX + "USD");
            var latestLine = chart.getSeriesSet().getSeries("security-chart:latest-quote");
            assertEquals(103.4, primary.getYSeries()[1], 1e-10);
            assertEquals(108 * (129.25 / 120), supplementary.getYSeries()[1], 1e-10);
            assertEquals(129.25, ((TimelineSeriesModel) supplementary.getDataModel())
                            .getTooltipValue(1, supplementary.getYSeries()[1]), 1e-10);
            assertArrayEquals(new double[] { 103.4, 103.4 }, latestLine.getYSeries(), 1e-10);
        }
        finally
        {
            shell.dispose();
        }
    }

    @Test
    public void usesTheLatestQuoteOutsideTheVisiblePeriod()
    {
        var prices = List.of(price(START, 90), price(END, 100), price(LATEST, 200));
        var range = ChartRange.createFor(prices, new ChartInterval(START, END));
        var model = SecuritiesChart.latestQuoteLine(prices, range, point -> {
            assertEquals(LATEST, point.getDate());
            assertEquals(Values.Quote.factorize(200), point.getValue());
            return 180;
        }).orElseThrow();

        assertArrayEquals(new LocalDate[] { START, END }, model.getXDateSeries());
        assertArrayEquals(new double[] { 180, 180 }, new double[] { model.getY(0).doubleValue(), model.getY(1).doubleValue() }, 0);
    }

    @Test
    public void drawsAcrossTheSingleQuote()
    {
        var prices = List.of(price(START, 90));
        var range = ChartRange.createFor(prices, new ChartInterval(START, START));
        var model = SecuritiesChart.latestQuoteLine(prices, range, point -> 90).orElseThrow();

        assertArrayEquals(new LocalDate[] { START.minusDays(1), START.plusDays(1) }, model.getXDateSeries());
        assertArrayEquals(new double[] { 90, 90 }, new double[] { model.getY(0).doubleValue(), model.getY(1).doubleValue() }, 0);
    }

    @Test
    public void ignoresUnusableQuotes()
    {
        var prices = List.of(price(START, 90));
        var range = ChartRange.createFor(prices, new ChartInterval(START, START));

        assertTrue(SecuritiesChart.latestQuoteLine(List.of(), range, point -> 90).isEmpty());
        assertTrue(SecuritiesChart.latestQuoteLine(prices, null, point -> 90).isEmpty());
        assertTrue(SecuritiesChart.latestQuoteLine(List.of(price(START, 0)), range, point -> 90).isEmpty());
        assertTrue(SecuritiesChart.latestQuoteLine(prices, range, point -> -1).isEmpty());
        assertTrue(SecuritiesChart.latestQuoteLine(prices, range, point -> Double.NaN).isEmpty());
    }

    @Test
    public void sameDayLiveQuoteWinsWithoutChangingStoredHistoryOrEarlierPoints()
    {
        Security security = new Security();
        SecurityPrice earlier = price(START, 125);
        SecurityPrice historical = price(END, 129.16);
        security.addPrice(earlier);
        security.addPrice(historical);
        var live = latest(END, 129.25);
        security.setLatest(live);

        // The chart always uses this series, independently of the line option.
        assertEquals(List.of(earlier, live), SecuritiesChart.pricesForChart(security));
        assertEquals(security.getSecurityPrice(END), SecuritiesChart.pricesForChart(security).getLast());
        assertEquals(List.of(earlier, historical), security.getPrices());
        assertEquals(List.of(earlier, historical), security.getPricesIncludingLatest());

        var prices = SecuritiesChart.pricesForChart(security);
        var oldRange = ChartRange.createFor(prices, new ChartInterval(START, START));
        assertEquals(List.of(earlier), prices.subList(oldRange.start, oldRange.start + oldRange.size));
        var model = SecuritiesChart.latestQuoteLine(prices, oldRange, point -> point.getValue() / Values.Quote.divider())
                        .orElseThrow();
        assertEquals(129.25, model.getY(0).doubleValue(), 0);
    }

    @Test
    public void appendsNewerLiveQuoteAndKeepsNewerHistoricalQuoteOverStaleLiveQuote()
    {
        Security security = new Security();
        var historical = price(END, 129.16);
        security.addPrice(historical);
        var live = latest(LATEST, 129.25);
        security.setLatest(live);
        assertEquals(List.of(historical, live), SecuritiesChart.pricesForChart(security));

        security.setLatest(null);
        var stale = latest(START, 123);
        security.setLatest(stale);
        var prices = SecuritiesChart.pricesForChart(security);
        assertEquals(List.of(stale, historical), prices);
        assertEquals(security.getSecurityPrice(END), prices.getLast());

        security.setLatest(null);
        assertEquals(List.of(historical), SecuritiesChart.pricesForChart(security));
        assertEquals(List.of(historical), security.getPrices());
    }

    @Test
    public void supportsLiveOnlyQuotesAndAnEmptySecurity()
    {
        Security security = new Security();
        assertTrue(SecuritiesChart.pricesForChart(security).isEmpty());

        var live = latest(END, 129.25);
        security.setLatest(live);
        assertEquals(List.of(live), SecuritiesChart.pricesForChart(security));
        assertTrue(security.getPrices().isEmpty());
    }

    @Test
    public void liveUpdateChangesBothTheLastPointAndLineInTheChartCurrency()
    {
        Client client = new Client();
        Security exchange = new Security();
        exchange.setCurrencyCode("USD");
        exchange.setTargetCurrencyCode("EUR");
        exchange.addPrice(price(START, 0.9));
        exchange.addPrice(price(END, 0.8));
        client.addSecurity(exchange);
        var converter = new ChartCurrencyConverter(new ExchangeRateProviderFactory(client), "EUR");
        ToDoubleFunction<SecurityPrice> quote = point -> converter.convertQuote(point.getDate(), "USD", point.getValue());

        Security security = new Security();
        security.addPrice(price(START, 120));
        security.addPrice(price(END, 129.16));
        security.setLatest(latest(END, 129.25));
        assertPointAndLine(security, quote, 103.4);

        security.setLatest(latest(END, 130));
        assertPointAndLine(security, quote, 104);
        assertEquals(Values.Quote.factorize(129.16), security.getPrices().getLast().getValue());
    }

    private static void assertPointAndLine(Security security, ToDoubleFunction<SecurityPrice> quote, double expected)
    {
        var series = SecuritiesChart.pricesForChart(security);
        var range = ChartRange.createFor(series, new ChartInterval(START, END));
        var model = SecuritiesChart.latestQuoteLine(series, range, quote).orElseThrow();
        assertEquals(expected, quote.applyAsDouble(series.getLast()), 1e-10);
        assertEquals(expected, model.getY(0).doubleValue(), 1e-10);
    }

    private static LatestSecurityPrice latest(LocalDate date, double amount)
    {
        return new LatestSecurityPrice(date, Values.Quote.factorize(amount));
    }

    private static SecurityPrice price(LocalDate date, double amount)
    {
        return new SecurityPrice(date, Values.Quote.factorize(amount));
    }
}
