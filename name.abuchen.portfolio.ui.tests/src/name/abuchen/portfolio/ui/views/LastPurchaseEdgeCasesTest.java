package name.abuchen.portfolio.ui.views;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;

import name.abuchen.portfolio.junit.AccountBuilder;
import name.abuchen.portfolio.junit.PortfolioBuilder;
import name.abuchen.portfolio.junit.SecurityBuilder;
import name.abuchen.portfolio.junit.TestCurrencyConverter;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Portfolio;
import name.abuchen.portfolio.model.PortfolioTransaction;
import name.abuchen.portfolio.model.PortfolioTransferEntry;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.model.Transaction.Unit;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.Quote;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.snapshot.filter.PortfolioClientFilter;
import name.abuchen.portfolio.ui.util.viewers.Column;
import name.abuchen.portfolio.ui.wizards.splits.StockSplitModel;

@SuppressWarnings("nls")
public class LastPurchaseEdgeCasesTest
{
    private final LocalDate date = LocalDate.of(2015, 1, 10);

    private PortfolioTransaction buy(Security security, String time, long shares, long amount)
    {
        var tx = new PortfolioTransaction();
        tx.setType(PortfolioTransaction.Type.BUY);
        tx.setSecurity(security);
        tx.setDateTime(LocalDateTime.parse(time));
        tx.setCurrencyCode("EUR");
        tx.setShares(shares);
        tx.setAmount(amount);
        return tx;
    }

    @Test
    public void recordedExchangeRateAndGrossPriceExcludeFees()
    {
        var client = new Client();
        var security = new SecurityBuilder("USD").addTo(client);
        var portfolio = new PortfolioBuilder().addTo(client);
        var tx = buy(security, "2015-01-03T15:00", Values.Share.factorize(2), 8500);
        tx.addUnit(new Unit(Unit.Type.FEE, Money.of("EUR", 500)));
        tx.addUnit(new Unit(Unit.Type.GROSS_VALUE, Money.of("EUR", 8000), Money.of("USD", 10000),
                        new BigDecimal("0.8")));
        portfolio.addTransaction(tx);
        var snapshot = new LastPurchaseSnapshot(client, new TestCurrencyConverter(), date);
        assertEquals(Quote.of("USD", Values.Quote.factorize(50)), snapshot.getPrice(security));
        assertEquals(0.1, snapshot.getChange(security, new SecurityPrice(date, Values.Quote.factorize(55))), 0.000001);
    }

    @Test
    public void transfersAreNotPurchasesAndDoNotImportSenderHistory()
    {
        var client = new Client();
        var security = new SecurityBuilder().addTo(client);
        var sender = new PortfolioBuilder().buyPrice(security, "2015-01-01", 2, 100).addTo(client);
        var receiver = new PortfolioBuilder().addTo(client);
        receiver.setReferenceAccount(new AccountBuilder().addTo(client));
        var transfer = new PortfolioTransferEntry(sender, receiver);
        transfer.setDate(LocalDateTime.parse("2015-01-05T12:00"));
        transfer.setSecurity(security);
        transfer.setShares(Values.Share.factorize(1));
        transfer.setCurrencyCode("EUR");
        transfer.setAmount(10000);
        transfer.insert();
        var onlyReceiver = new PortfolioClientFilter(receiver).filter(client);
        assertNull(new LastPurchaseSnapshot(onlyReceiver, new TestCurrencyConverter(), date).getDate(security));
        assertEquals(LocalDate.of(2015, 1, 1),
                        new LastPurchaseSnapshot(client, new TestCurrencyConverter(), date).getDate(security));
    }

    @Test
    public void realStockSplitRefreshUsesAdjustedTransactionShares()
    {
        var client = new Client();
        var security = new SecurityBuilder().addPrice("2015-01-01", Values.Quote.factorize(100)).addTo(client);
        new PortfolioBuilder().buyPrice(security, "2015-01-01", 2, 100).addTo(client);
        var split = new StockSplitModel(client, security);
        split.setExDate(LocalDate.of(2015, 1, 5));
        split.setNewShares(new BigDecimal(2));
        split.setOldShares(BigDecimal.ONE);
        split.setChangeTransactions(true);
        split.setChangeHistoricalQuotes(true);
        split.applyChanges();
        var snapshot = new LastPurchaseSnapshot(client, new TestCurrencyConverter(), date);
        assertEquals(Quote.of("EUR", Values.Quote.factorize(50)), snapshot.getPrice(security));
        assertEquals(0.0, snapshot.getChange(security, security.getSecurityPrice(date)), 0.000001);
    }

    @Test
    public void sameDayLatestTimeAndWeightedPortfolioKeepActualExecutionPrice()
    {
        var client = new Client();
        var security = new SecurityBuilder().addTo(client);
        var selected = new PortfolioBuilder().addTo(client);
        selected.setReferenceAccount(new AccountBuilder().addTo(client));
        selected.addTransaction(buy(security, "2015-01-03T09:00", Values.Share.factorize(3), 30000));
        selected.addTransaction(buy(security, "2015-01-03T15:00", Values.Share.factorize(3), 33000));
        var filtered = new PortfolioClientFilter(List.of(selected), List.of(), Map.of(selected, 3333)).filter(client);
        var snapshot = new LastPurchaseSnapshot(filtered, new TestCurrencyConverter(), date);
        assertEquals(Quote.of("EUR", Values.Quote.factorize(110)), snapshot.getPrice(security));
        assertEquals(LocalDate.of(2015, 1, 3), snapshot.getDate(security));
    }

    @Test
    public void invalidSharesCurrencyAndQuotesProduceEmptyValues()
    {
        var client = new Client();
        var security = new SecurityBuilder().addTo(client);
        var portfolio = new PortfolioBuilder().addTo(client);
        portfolio.addTransaction(buy(security, "2015-01-03T15:00", 0, 10000));
        assertNull(new LastPurchaseSnapshot(client, new TestCurrencyConverter(), date).getPrice(security));
        portfolio.getTransactions().get(0).setShares(Values.Share.factorize(1));
        security.setCurrencyCode(null);
        assertNull(new LastPurchaseSnapshot(client, new TestCurrencyConverter(), date).getPrice(security));
        security.setCurrencyCode("EUR");
        var snapshot = new LastPurchaseSnapshot(client, new TestCurrencyConverter(), date);
        assertNull(snapshot.getChange(security, null));
        assertNull(snapshot.getChange(security, security.getSecurityPrice(date)));
        assertNull(snapshot.getChange(security, new SecurityPrice(date, 0)));
        assertNull(snapshot.getChange(security, new SecurityPrice(date, -1)));
    }

    @Test
    public void largeHistoryIsLazyAndScannedOnceWithInitiallyHiddenColumns() throws Exception
    {
        var reads = new AtomicInteger();
        var client = new Client();
        var portfolio = new Portfolio()
        {
            @Override
            public List<PortfolioTransaction> getTransactions()
            {
                reads.incrementAndGet();
                return super.getTransactions();
            }
        };
        client.addPortfolio(portfolio);
        for (int i = 0; i < 1000; i++)
        {
            var security = new SecurityBuilder().addTo(client);
            for (int j = 0; j < 30; j++)
                portfolio.addTransaction(buy(security, "2015-01-03T12:00", Values.Share.factorize(1), 10000 + j));
        }
        reads.set(0);
        var snapshot = new LastPurchaseSnapshot(client, new TestCurrencyConverter(), date);
        var columns = LastPurchaseColumns.createFor("EUR", () -> snapshot, e -> (Security) e,
                        e -> new SecurityPrice(date, Values.Quote.factorize(100)));
        assertEquals(0, reads.get());
        Method visible = Column.class.getDeclaredMethod("isVisible");
        visible.setAccessible(true);
        Method group = Column.class.getDeclaredMethod("getGroupLabel");
        group.setAccessible(true);
        assertEquals(3, columns.size());
        for (var column : columns)
        {
            assertFalse((Boolean) visible.invoke(column));
            assertEquals(name.abuchen.portfolio.ui.Messages.GroupLabelLastPurchase, group.invoke(column));
        }
        for (var security : client.getSecurities())
        {
            snapshot.getDate(security);
            snapshot.getPrice(security);
            snapshot.getPrice(security);
        }
        assertEquals(1, reads.get());
    }
}
