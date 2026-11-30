package name.abuchen.portfolio.ui.views.trades;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.Test;

import name.abuchen.portfolio.junit.TestCurrencyConverter;
import name.abuchen.portfolio.money.CurrencyConverter;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.snapshot.trades.Trade;
import name.abuchen.portfolio.util.Interval;

@SuppressWarnings("nls")
public class TradesReportingPeriodTest
{
    private final Interval year = Interval.of(LocalDate.of(2023, 12, 31), LocalDate.of(2024, 12, 31));

    private Trade trade(String start, boolean closed, String currency, long entry, long exit)
    {
        Trade t = mock(Trade.class);
        when(t.getStart()).thenReturn(LocalDateTime.parse(start + "T12:00"));
        when(t.getEnd()).thenReturn(closed ? Optional.of(LocalDateTime.parse("2025-06-01T12:00")) : Optional.empty());
        when(t.isClosed()).thenReturn(closed);
        when(t.getShares()).thenReturn(100000000L);
        when(t.getEntryValue()).thenReturn(Money.of(currency, entry));
        when(t.getEntryValueMovingAverage()).thenReturn(Money.of(currency, entry));
        when(t.getExitValue()).thenReturn(Money.of(currency, exit));
        when(t.getProfitLoss()).thenReturn(Money.of(currency, exit - entry));
        when(t.getProfitLossWithoutTaxesAndFees()).thenReturn(Money.of(currency, exit - entry));
        when(t.isLoss()).thenReturn(exit < entry);
        when(t.getProfitLossMovingAverage()).thenReturn(Money.of(currency, exit - entry));
        when(t.getProfitLossMovingAverageWithoutTaxesAndFees()).thenReturn(Money.of(currency, exit - entry));
        return t;
    }

    @Test
    public void entryDateControlsInclusionEvenWhenClosingOutsideThePeriod()
    {
        var included = trade("2024-01-01", true, "EUR", 100, 120);
        var old = trade("2023-12-31", true, "EUR", 100, 120);
        when(old.getEnd()).thenReturn(Optional.of(LocalDateTime.parse("2024-06-01T12:00")));
        var last = trade("2024-12-31", false, "EUR", 100, 120);
        var future = trade("2025-01-01", false, "EUR", 100, 120);
        var source = List.of(old, included, last, future);
        assertEquals(List.of(included, last), TradeDetailsView.filterTrades(source, year, false, false, false, false, null));
        assertEquals(4, source.size());
    }

    @Test
    public void openClosedAndProfitFiltersComposeWithThePeriod()
    {
        var open = trade("2024-02-01", false, "EUR", 100, 120);
        var closed = trade("2024-03-01", true, "EUR", 100, 80);
        var source = List.of(open, closed);
        assertEquals(List.of(open), TradeDetailsView.filterTrades(source, year, true, false, true, false, null));
        assertEquals(List.of(closed), TradeDetailsView.filterTrades(source, year, false, true, false, true, null));
        assertTrue(TradeDetailsView.filterTrades(source, year, true, true, false, false, null).isEmpty());
    }

    @Test
    public void explicitDashboardInputCanBypassThePeriod()
    {
        var old = trade("2020-01-01", true, "EUR", 100, 120);
        assertEquals(List.of(old), TradeDetailsView.filterTrades(List.of(old), null, false, false, false, false, null));
    }

    private List<?> rows(List<Trade> trades, boolean hideTop, boolean hideBottom) throws Exception
    {
        Method m = TradeDetailsView.class.getDeclaredMethod("flattenWithoutTaxonomy", List.class,
                        CurrencyConverter.class, boolean.class, boolean.class);
        m.setAccessible(true);
        return (List<?>) m.invoke(null, trades, new TestCurrencyConverter(), hideTop, hideBottom);
    }

    @Test
    public void totalsUseOnlySelectedTradesAndPreserveTradeIdentity() throws Exception
    {
        var old = trade("2020-01-01", true, "EUR", 9000, 9500);
        var a = trade("2024-01-01", true, "EUR", 100, 120);
        var b = trade("2024-02-01", false, "EUR", 200, 210);
        var selected = TradeDetailsView.filterTrades(List.of(old, a, b), year, false, false, false, false, null);
        var result = rows(selected, false, false);
        var total = ((TradeElement) result.get(0)).getTotals();
        assertEquals(Money.of("EUR", 300), total.getTotalEntryValue());
        assertEquals(Money.of("EUR", 330), total.getTotalExitValue());
        assertEquals(2L, total.getTradeCount());
        assertSame(a, result.get(1));
        assertSame(b, result.get(2));
        assertTrue(((TradeElement) result.get(0)).getSortOrder() < 0);
        assertTrue(((TradeElement) result.get(3)).getSortOrder() > 0);
    }

    @Test
    public void currenciesAreNotAddedTogether() throws Exception
    {
        var eur = trade("2024-01-01", true, "EUR", 100, 110);
        var usd = trade("2024-01-01", true, "USD", 200, 220);
        var result = rows(List.of(usd, eur), false, true);
        var first = ((TradeElement) result.get(0)).getTotals();
        var second = ((TradeElement) result.get(1)).getTotals();
        assertEquals(Money.of("EUR", 100), first.getTotalEntryValue());
        assertEquals(Money.of("USD", 200), second.getTotalEntryValue());
    }

    @Test
    public void hiddenTotalsAndEmptyPeriodsDoNotInventRows() throws Exception
    {
        var source = List.of(trade("2024-01-01", true, "EUR", 100, 110));
        assertSame(source, rows(source, true, true));
        assertTrue(rows(List.of(), false, false).isEmpty());
        assertEquals(2, rows(source, true, false).size());
    }
}
