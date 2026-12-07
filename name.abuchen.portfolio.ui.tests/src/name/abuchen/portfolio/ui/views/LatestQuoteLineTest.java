package name.abuchen.portfolio.ui.views;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.Test;

import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.ui.views.SecuritiesChart.ChartInterval;
import name.abuchen.portfolio.ui.views.SecuritiesChart.ChartRange;

public class LatestQuoteLineTest
{
    private static final LocalDate START = LocalDate.of(2026, 11, 1);
    private static final LocalDate END = START.plusDays(2);
    private static final LocalDate LATEST = END.plusDays(5);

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

    private static SecurityPrice price(LocalDate date, double amount)
    {
        return new SecurityPrice(date, Values.Quote.factorize(amount));
    }
}
