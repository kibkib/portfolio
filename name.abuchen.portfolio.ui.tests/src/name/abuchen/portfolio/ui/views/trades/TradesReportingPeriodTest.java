package name.abuchen.portfolio.ui.views.trades;

import static name.abuchen.portfolio.ui.views.trades.TradeDetailsView.NO_HOLDING_PERIOD_FILTER;
import static name.abuchen.portfolio.ui.views.trades.TradeDetailsView.PeriodDate.END;
import static name.abuchen.portfolio.ui.views.trades.TradeDetailsView.PeriodDate.START;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.ToolBar;
import org.junit.Test;

import name.abuchen.portfolio.junit.TestCurrencyConverter;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.money.CurrencyConverter;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.snapshot.trades.Trade;
import name.abuchen.portfolio.ui.util.DropDown;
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
        assertEquals(List.of(included, last), TradeDetailsView.filterTrades(source, year, START, false, false, false, false,
                        NO_HOLDING_PERIOD_FILTER, null));
        assertEquals(4, source.size());
    }

    @Test
    public void openClosedAndProfitFiltersComposeWithThePeriod()
    {
        var open = trade("2024-02-01", false, "EUR", 100, 120);
        var closed = trade("2024-03-01", true, "EUR", 100, 80);
        var source = List.of(open, closed);
        assertEquals(List.of(open), TradeDetailsView.filterTrades(source, year, START, true, false, true, false,
                        NO_HOLDING_PERIOD_FILTER, null));
        assertEquals(List.of(closed), TradeDetailsView.filterTrades(source, year, START, false, true, false, true,
                        NO_HOLDING_PERIOD_FILTER, null));
        assertTrue(TradeDetailsView.filterTrades(source, year, START, true, true, false, false,
                        NO_HOLDING_PERIOD_FILTER, null).isEmpty());
    }

    @Test
    public void explicitDashboardInputCanBypassThePeriod()
    {
        var old = trade("2020-01-01", true, "EUR", 100, 120);
        assertEquals(List.of(old), TradeDetailsView.filterTrades(List.of(old), null, END, false, false, false, false,
                        NO_HOLDING_PERIOD_FILTER, null));
    }

    @Test
    public void endDateIncludesEarlierStartsAndOnlyClosedTradesInsideBothBoundaries()
    {
        var before = tradeClosingAt("2023-01-01", "2023-12-31T23:59:59", 120);
        var first = tradeClosingAt("2023-01-01", "2024-01-01T00:00:00", 120);
        var last = tradeClosingAt("2024-03-01", "2024-12-31T23:59:59", 150);
        var after = tradeClosingAt("2024-03-01", "2025-01-01T00:00:00", 120);
        var open = trade("2024-02-01", false, "EUR", 100, 120);

        assertEquals(List.of(first, last), TradeDetailsView.filterTrades(List.of(before, first, last, after, open),
                        year, END, false, false, false, false, NO_HOLDING_PERIOD_FILTER, null));
    }

    @Test
    public void endDateCombinesWithStatusProfitAndSearchBeforeComputingTotals() throws Exception
    {
        var matching = tradeClosingAt("2023-01-01", "2024-01-01T12:00:00", 120);
        var loss = tradeClosingAt("2024-04-04", "2024-12-31T12:00:00", 80);
        var otherSecurity = tradeClosingAt("2024-04-04", "2024-12-31T12:00:00", 180);
        when(matching.getSecurity()).thenReturn(new Security("Target", "EUR"));
        when(otherSecurity.getSecurity()).thenReturn(new Security("Other", "EUR"));

        var source = List.of(matching, loss, otherSecurity);
        var selected = TradeDetailsView.filterTrades(source, year, END, false, true, true, false,
                        NO_HOLDING_PERIOD_FILTER,
                        Pattern.compile("Target"));
        var result = rows(selected, false, true);
        var total = ((TradeElement) result.getFirst()).getTotals();

        assertEquals(1L, total.getTradeCount());
        assertEquals(Money.of("EUR", 120), total.getTotalExitValue());
        assertSame(matching, result.get(1));
        assertTrue(TradeDetailsView.filterTrades(source, year, END, true, false, false, false,
                        NO_HOLDING_PERIOD_FILTER, null).isEmpty());
    }

    @Test
    public void holdingPeriodFilterUsesStrictBoundaryWithOpenTradesAndTotals() throws Exception
    {
        var below = trade("2024-01-01", false, "EUR", 100, 110);
        var equal = trade("2024-04-04", false, "EUR", 200, 220);
        var above = trade("2024-04-04", false, "EUR", 300, 330);
        var closed = trade("2024-04-04", true, "EUR", 100, 110);
        when(below.getHoldingPeriod()).thenReturn(1095L);
        when(equal.getHoldingPeriod()).thenReturn(1096L);
        when(above.getHoldingPeriod()).thenReturn(1097L);
        when(closed.getHoldingPeriod()).thenReturn(1098L);
        var source = List.of(below, equal, above, closed);

        var filtered = TradeDetailsView.filterTrades(source, year, START, true, false, false, false, 1096, null);
        assertEquals(List.of(above), filtered);
        var total = ((TradeElement) rows(filtered, false, true).getFirst()).getTotals();
        assertEquals(1L, total.getTradeCount());
        assertEquals(Money.of("EUR", 300), total.getTotalEntryValue());

        assertEquals(List.of(equal, above), TradeDetailsView.filterTrades(source, year, START, true, false, false,
                        false, 1095, null));
    }

    @Test
    public void holdingPeriodPreferencesRestoreTheThresholdAndWhetherTheFilterIsEnabled()
    {
        var preferences = new PreferenceStore();
        var view = new TradeDetailsView();
        view.readPreferences(preferences);
        assertEquals(NO_HOLDING_PERIOD_FILTER, view.getActiveHoldingPeriodThreshold());

        preferences.setValue(TradeDetailsView.PREF_HOLDING_PERIOD_FILTER, true);
        view.readPreferences(preferences);
        assertEquals(1096, view.getActiveHoldingPeriodThreshold());

        preferences.setValue(TradeDetailsView.PREF_HOLDING_PERIOD_THRESHOLD, 0);
        var reopened = new TradeDetailsView();
        reopened.readPreferences(preferences);
        assertEquals(0, reopened.getActiveHoldingPeriodThreshold());
        preferences.setValue(TradeDetailsView.PREF_HOLDING_PERIOD_THRESHOLD, -1);
        reopened.readPreferences(preferences);
        assertEquals(1096, reopened.getActiveHoldingPeriodThreshold());
    }

    @Test
    public void holdingPeriodThresholdInputRequiresAWholeNonNegativeNumber()
    {
        for (String valid : List.of("0", "1096", " 1500 "))
            assertNull(TradeDetailsView.validateHoldingPeriodThreshold(valid));
        for (String invalid : List.of("", "-1", "3.5", "1096 days", "2147483648"))
            assertNotNull(TradeDetailsView.validateHoldingPeriodThreshold(invalid));
    }

    private Trade tradeClosingAt(String start, String end, long exit)
    {
        var t = trade(start, true, "EUR", 100, exit);
        when(t.getEnd()).thenReturn(Optional.of(LocalDateTime.parse(end)));
        return t;
    }

    @Test
    public void readsSavedDateModeOnOpeningTheView()
    {
        var preferences = new PreferenceStore();
        var original = new TradeDetailsView();
        original.readPreferences(preferences);
        assertEquals(START, original.getPeriodDate());

        preferences.setValue(TradeDetailsView.PREF_FILTER_BY_END_DATE, true);
        var reopened = new TradeDetailsView();
        reopened.readPreferences(preferences);
        assertEquals(END, reopened.getPeriodDate());
    }

    @Test
    public void toolbarTooltipKeepsTheFilterHintWhenTheBaseTextIsRefreshed()
    {
        Shell shell = new Shell(Display.getDefault());
        try
        {
            var toolbar = new ToolBar(shell, SWT.NONE);
            var dropdown = new DropDown("Period");
            dropdown.setToolTip("2024");
            dropdown.setToolTipPrefix("Start date");
            dropdown.fill(toolbar, 0);
            var item = toolbar.getItem(0);

            assertEquals("Start date\n2024", item.getToolTipText());
            dropdown.setToolTip("Updated note\n2025");
            assertEquals("Start date\nUpdated note\n2025", item.getToolTipText());
            dropdown.setToolTipPrefix("End date");
            assertEquals("End date\nUpdated note\n2025", item.getToolTipText());

            dropdown.dispose();
            var reopened = new DropDown("Period");
            reopened.setToolTip("2025");
            reopened.setToolTipPrefix("End date");
            reopened.fill(toolbar, 0);
            assertEquals("End date\n2025", toolbar.getItem(0).getToolTipText());
        }
        finally
        {
            shell.dispose();
        }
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
        var selected = TradeDetailsView.filterTrades(List.of(old, a, b), year, START, false, false, false, false,
                        NO_HOLDING_PERIOD_FILTER, null);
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
