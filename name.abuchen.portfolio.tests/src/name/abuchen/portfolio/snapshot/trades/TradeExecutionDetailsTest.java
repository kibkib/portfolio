package name.abuchen.portfolio.snapshot.trades;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.Test;

import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Portfolio;
import name.abuchen.portfolio.model.PortfolioTransaction;
import name.abuchen.portfolio.model.PortfolioTransaction.Type;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.model.Transaction.Unit;
import name.abuchen.portfolio.model.TransactionPair;
import name.abuchen.portfolio.money.CurrencyConverterImpl;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.Quote;
import name.abuchen.portfolio.money.Values;

@SuppressWarnings("nls")
public class TradeExecutionDetailsTest
{
    private final LocalDate firstDate = LocalDate.of(2024, 1, 2);
    private final LocalDateTime dateTime = firstDate.atStartOfDay();
    private final Security security = new Security("US security", "USD");
    private final Portfolio portfolio = new Portfolio();

    @Test
    public void executionColumnsUseRecordedRatesWeightedGrossPricesAndNativeFees()
    {
        var client = new Client();
        var exchangeRate = new Security("Historical USD/CZK", "USD");
        exchangeRate.setTargetCurrencyCode("CZK");
        exchangeRate.addPrice(new SecurityPrice(firstDate, Values.Quote.factorize(22)));
        client.addSecurity(exchangeRate);
        var converter = new CurrencyConverterImpl(new ExchangeRateProviderFactory(client), "CZK");

        var trade = new Trade(security, portfolio, Values.Share.factorize(4));
        trade.getTransactions().add(new TransactionPair<>(portfolio, new PortfolioTransaction(dateTime, "USD", 10_200,
                        security, Values.Share.factorize(1), Type.BUY, 200, 0)));
        trade.getTransactions().add(new TransactionPair<>(portfolio, converted(Type.BUY, 3, 36_000, 300, 24, 0)));
        trade.getTransactions().add(new TransactionPair<>(portfolio, converted(Type.SELL, 4, 50_000, 400, 25, 5000)));

        var result = TradeExecutionDetails.calculate(trade, converter);
        assertEquals(Quote.of("USD", Values.Quote.factorize(115)), result.purchases().price());
        assertEquals(Quote.of("USD", Values.Quote.factorize(125)), result.sales().price());
        assertEquals(Money.of("USD", 500), result.purchases().fees());
        assertEquals(Money.of("USD", 400), result.sales().fees());
        assertEquals(23.56521739, result.purchases().exchangeRate().doubleValue(), 0.00000001);
        assertEquals(0, BigDecimal.valueOf(25).compareTo(result.sales().exchangeRate()));

        var inUsd = TradeExecutionDetails.calculate(trade, converter.with("USD"));
        assertEquals(0, BigDecimal.ONE.compareTo(inUsd.purchases().exchangeRate()));
        assertEquals(result.purchases().price(), inUsd.purchases().price());
        assertEquals(result.sales().fees(), inUsd.sales().fees());
    }

    @Test
    public void anUnexecutedSideStaysEmptyForLongAndShortTrades()
    {
        var converter = new CurrencyConverterImpl(new ExchangeRateProviderFactory(new Client()), "USD");
        for (Type type : new Type[] { Type.BUY, Type.SELL })
        {
            var trade = new Trade(security, portfolio, Values.Share.factorize(1));
            trade.getTransactions().add(new TransactionPair<>(portfolio, new PortfolioTransaction(dateTime, "USD",
                            10_000, security, Values.Share.factorize(1), type, 0, 0)));
            var result = TradeExecutionDetails.calculate(trade, converter);
            var unexecuted = type.isPurchase() ? result.sales() : result.purchases();
            var executed = type.isPurchase() ? result.purchases() : result.sales();
            assertNull(unexecuted.price());
            assertNull(unexecuted.fees());
            assertNull(unexecuted.exchangeRate());
            assertEquals(Quote.of("USD", Values.Quote.factorize(100)), executed.price());
        }
    }

    private PortfolioTransaction converted(Type type, long shares, long gross, long fee, long rate, long taxes)
    {
        long localGross = gross * rate;
        long localFee = fee * rate;
        long total = type.isPurchase() ? localGross + localFee + taxes : localGross - localFee - taxes;
        var transaction = new PortfolioTransaction(dateTime.plusDays(1), "CZK", total, security,
                        Values.Share.factorize(shares), type, 0, taxes);
        transaction.addUnit(new Unit(Unit.Type.GROSS_VALUE, Money.of("CZK", localGross), Money.of("USD", gross),
                        BigDecimal.valueOf(rate)));
        transaction.addUnit(new Unit(Unit.Type.FEE, Money.of("CZK", localFee), Money.of("USD", fee),
                        BigDecimal.valueOf(rate)));
        return transaction;
    }
}
