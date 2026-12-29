package name.abuchen.portfolio.ui.views.trades;

import static name.abuchen.portfolio.junit.PortfolioBuilder.amountOf;
import static name.abuchen.portfolio.junit.PortfolioBuilder.quoteOf;
import static name.abuchen.portfolio.junit.PortfolioBuilder.sharesOf;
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
import java.util.Set;
import java.util.regex.Pattern;

import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.ToolBar;
import org.junit.Test;

import name.abuchen.portfolio.junit.PortfolioBuilder;
import name.abuchen.portfolio.junit.SecurityBuilder;
import name.abuchen.portfolio.junit.TestCurrencyConverter;
import name.abuchen.portfolio.model.Account;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.PortfolioTransaction;
import name.abuchen.portfolio.model.PortfolioTransferEntry;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.money.CurrencyConverter;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.snapshot.filter.PortfolioClientFilter;
import name.abuchen.portfolio.snapshot.filter.ReadOnlyPortfolio;
import name.abuchen.portfolio.snapshot.security.SnapshotCache;
import name.abuchen.portfolio.snapshot.trades.Trade;
import name.abuchen.portfolio.snapshot.trades.TradeCollector;
import name.abuchen.portfolio.snapshot.trades.TradeGrouping;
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
        assertEquals(List.of(included, last), TradeDetailsView.filterTrades(source, true, year, START, false, false, false, false,
                        NO_HOLDING_PERIOD_FILTER, null));
        assertEquals(4, source.size());
    }

    @Test
    public void openClosedAndProfitFiltersComposeWithThePeriod()
    {
        var open = trade("2024-02-01", false, "EUR", 100, 120);
        var closed = trade("2024-03-01", true, "EUR", 100, 80);
        var source = List.of(open, closed);
        assertEquals(List.of(open), TradeDetailsView.filterTrades(source, true, year, START, true, false, true, false,
                        NO_HOLDING_PERIOD_FILTER, null));
        assertEquals(List.of(closed), TradeDetailsView.filterTrades(source, true, year, START, false, true, false, true,
                        NO_HOLDING_PERIOD_FILTER, null));
        assertTrue(TradeDetailsView.filterTrades(source, true, year, START, true, true, false, false,
                        NO_HOLDING_PERIOD_FILTER, null).isEmpty());
    }

    @Test
    public void dashboardTradesBypassSavedReportFilters()
    {
        var longHeld = trade("2020-01-01", true, "EUR", 100, 120);
        when(longHeld.getHoldingPeriod()).thenReturn(2000L);
        when(longHeld.getSecurity()).thenReturn(new Security("Selected", "EUR"));
        var shortHeld = trade("2024-01-01", true, "EUR", 100, 90);
        when(shortHeld.getHoldingPeriod()).thenReturn(45L);
        when(shortHeld.getSecurity()).thenReturn(new Security("Another", "EUR"));
        var widgetTrades = List.of(longHeld, shortHeld);

        assertEquals(widgetTrades, TradeDetailsView.filterTrades(widgetTrades, false, year, START, true, false,
                        false, true, 1097, null));
        assertEquals(List.of(longHeld), TradeDetailsView.filterTrades(widgetTrades, false, year, START, true, false,
                        false, true, 1097, Pattern.compile("Selected")));
        assertEquals(List.of(), TradeDetailsView.filterTrades(widgetTrades, true, year, START, true, false,
                        false, true, 1097, null));
    }

    @Test
    public void endDateIncludesEarlierStartsAndOnlyClosedTradesInsideBothBoundaries()
    {
        var before = tradeClosingAt("2023-01-01", "2023-12-31T23:59:59", 120);
        var first = tradeClosingAt("2023-01-01", "2024-01-01T00:00:00", 120);
        var last = tradeClosingAt("2024-03-01", "2024-12-31T23:59:59", 150);
        var after = tradeClosingAt("2024-03-01", "2025-01-01T00:00:00", 120);
        var open = trade("2024-02-01", false, "EUR", 100, 120);

        assertEquals(List.of(first, last), TradeDetailsView.filterTrades(List.of(before, first, last, after, open), true,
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
        var selected = TradeDetailsView.filterTrades(source, true, year, END, false, true, true, false,
                        NO_HOLDING_PERIOD_FILTER,
                        Pattern.compile("Target"));
        var result = rows(selected, false, true);
        var total = ((TradeElement) result.getFirst()).getTotals();

        assertEquals(1L, total.getTradeCount());
        assertEquals(Money.of("EUR", 120), total.getTotalExitValue());
        assertSame(matching, result.get(1));
        assertTrue(TradeDetailsView.filterTrades(source, true, year, END, true, false, false, false,
                        NO_HOLDING_PERIOD_FILTER, null).isEmpty());
    }

    @Test
    public void holdingPeriodFilterUsesStrictBoundaryWithOpenTradesAndTotals() throws Exception
    {
        var below = trade("2024-01-01", false, "EUR", 100, 110);
        var equal = trade("2024-04-04", false, "EUR", 200, 220);
        var above = trade("2024-04-04", false, "EUR", 300, 330);
        var closed = trade("2024-04-04", true, "EUR", 100, 110);
        when(below.getHoldingPeriod()).thenReturn(1096L);
        when(equal.getHoldingPeriod()).thenReturn(1097L);
        when(above.getHoldingPeriod()).thenReturn(1098L);
        when(closed.getHoldingPeriod()).thenReturn(1099L);
        var source = List.of(below, equal, above, closed);

        var filtered = TradeDetailsView.filterTrades(source, true, year, START, true, false, false, false, 1097, null);
        assertEquals(List.of(below), filtered);
        var total = ((TradeElement) rows(filtered, false, true).getFirst()).getTotals();
        assertEquals(1L, total.getTradeCount());
        assertEquals(Money.of("EUR", 100), total.getTotalEntryValue());

        assertEquals(List.of(), TradeDetailsView.filterTrades(source, true, year, START, true, false, false,
                        false, 1096, null));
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
        assertEquals(1097, view.getActiveHoldingPeriodThreshold());

        preferences.setValue(TradeDetailsView.PREF_HOLDING_PERIOD_THRESHOLD, 0);
        var reopened = new TradeDetailsView();
        reopened.readPreferences(preferences);
        assertEquals(0, reopened.getActiveHoldingPeriodThreshold());
        preferences.setValue(TradeDetailsView.PREF_HOLDING_PERIOD_THRESHOLD, -1);
        reopened.readPreferences(preferences);
        assertEquals(1097, reopened.getActiveHoldingPeriodThreshold());
    }

    @Test
    public void holdingPeriodThresholdInputRequiresAWholeNonNegativeNumber()
    {
        for (String valid : List.of("0", "1096", " 1500 "))
            assertNull(TradeDetailsView.validateHoldingPeriodThreshold(valid));
        for (String invalid : List.of("", "-1", "3.5", "1096 days", "2147483648"))
            assertNotNull(TradeDetailsView.validateHoldingPeriodThreshold(invalid));
    }

    @Test
    public void fifoLossesSelectConsecutiveOldestLossesPerSecurityAndPortfolio() throws Exception
    {
        var client = new Client();
        var security = new SecurityBuilder().addPrice("2024-12-31", quoteOf(100)).addTo(client);
        var otherSecurity = new SecurityBuilder().addPrice("2024-12-31", quoteOf(100)).addTo(client);
        var blocked = new PortfolioBuilder(new Account("Blocked"))
                        .buy(security, "2023-12-20", sharesOf(1), amountOf(80))
                        .buy(security, "2024-01-02", sharesOf(1), amountOf(140))
                        .buy(otherSecurity, "2024-02-01", sharesOf(1), amountOf(150)).addTo(client);
        var eligible = new PortfolioBuilder(new Account("Eligible"))
                        .buy(security, "2024-02-01", sharesOf(1), amountOf(140))
                        .buy(security, "2024-03-01", sharesOf(1), amountOf(160))
                        .buy(security, "2024-04-01", sharesOf(1), amountOf(100))
                        .buy(security, "2024-05-01", sharesOf(1), amountOf(180)).addTo(client);
        var shortPosition = new PortfolioBuilder(new Account("Short"))
                        .sell(security, "2024-02-01", sharesOf(1), amountOf(80)).addTo(client);

        var trades = collectOpenLots(client, security);
        trades.addAll(collectOpenLots(client, otherSecurity));
        assertEquals(5, trades.stream().filter(t -> t.isLong() && t.isLoss()).count());
        var losses = TradeDetailsView.selectFifoLosses(trades, Set.of(blocked, eligible, shortPosition));
        assertEquals(3, losses.size());
        assertTrue(losses.stream().anyMatch(t -> t.getPortfolio() == blocked && t.getSecurity() == otherSecurity));
        assertEquals(List.of(LocalDate.of(2024, 2, 1), LocalDate.of(2024, 3, 1)),
                        losses.stream().filter(t -> t.getPortfolio() == eligible && t.getSecurity() == security)
                                        .map(t -> t.getStart().toLocalDate()).toList());

        var filtered = TradeDetailsView.filterTrades(losses, true, year, START, false, false, false, false,
                        NO_HOLDING_PERIOD_FILTER, null);
        assertEquals(losses, filtered);
    }

    @Test
    public void fifoLossesDoNotBypassAProfitableLotHiddenByPeriodOrHoldingFilters() throws Exception
    {
        var client = new Client();
        var security = new SecurityBuilder().addPrice("2024-12-31", quoteOf(100)).addTo(client);
        var portfolio = new PortfolioBuilder(new Account("Portfolio"))
                        .buy(security, "2023-11-20", sharesOf(1), amountOf(140))
                        .buy(security, "2023-12-20", sharesOf(1), amountOf(80))
                        .buy(security, "2024-01-02", sharesOf(1), amountOf(150)).addTo(client);
        var lots = collectOpenLots(client, security);
        var selected = TradeDetailsView.selectFifoLosses(lots, Set.of(portfolio));
        assertEquals(1, selected.size());
        assertEquals(LocalDate.of(2023, 11, 20), selected.getFirst().getStart().toLocalDate());
        assertEquals(List.of(), TradeDetailsView.filterTrades(selected, true, year, START, false, false, false, false,
                        NO_HOLDING_PERIOD_FILTER, null));
        int holdingThreshold = Math.toIntExact(lots.stream().filter(t -> !t.isLoss())
                        .findFirst().orElseThrow().getHoldingPeriod());
        assertEquals(List.of(), TradeDetailsView.filterTrades(selected, true, null, START, false, false, false, false,
                        holdingThreshold, null));
    }

    @Test
    public void fifoLossesUseRemainingSharesAndKeepTransferredLotsInOriginalOrder() throws Exception
    {
        var client = new Client();
        var security = new SecurityBuilder().addPrice("2024-12-31", quoteOf(100)).addTo(client);
        var original = new PortfolioBuilder(new Account("Original"))
                        .buy(security, "2023-11-01", sharesOf(2), amountOf(160)).addTo(client);
        var target = new PortfolioBuilder(new Account("Target"))
                        .buy(security, "2024-01-02", sharesOf(1), amountOf(140))
                        .sell(security, "2024-03-01", sharesOf(1), amountOf(100)).addTo(client);
        var transfer = new PortfolioTransferEntry(original, target);
        transfer.setSecurity(security);
        transfer.setDate(LocalDateTime.parse("2024-02-01T12:00"));
        transfer.setShares(sharesOf(2));
        transfer.setAmount(amountOf(160));
        transfer.setCurrencyCode(security.getCurrencyCode());
        transfer.insert();

        var visible = new PortfolioClientFilter(target).filter(client).getPortfolios().stream()
                        .map(ReadOnlyPortfolio::unwrap).findFirst().orElseThrow();
        assertEquals(List.of(), TradeDetailsView.selectFifoLosses(collectOpenLots(client, security), Set.of(visible)));

        var nextSale = new PortfolioTransaction(LocalDateTime.parse("2024-04-01T12:00"), security.getCurrencyCode(),
                        amountOf(100), security, sharesOf(1), PortfolioTransaction.Type.DELIVERY_OUTBOUND, 0, 0);
        target.addTransaction(nextSale);
        var loss = TradeDetailsView.selectFifoLosses(collectOpenLots(client, security), Set.of(visible));
        assertEquals(1, loss.size());
        assertEquals(LocalDate.of(2024, 1, 2), loss.getFirst().getStart().toLocalDate());
        assertEquals(sharesOf(1), loss.getFirst().getShares());
    }

    private List<Trade> collectOpenLots(Client client, Security security) throws Exception
    {
        return new TradeCollector(client, new TestCurrencyConverter(), TradeGrouping.PER_LOT, new SnapshotCache())
                        .collect(security);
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
        var selected = TradeDetailsView.filterTrades(List.of(old, a, b), true, year, START, false, false, false, false,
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
