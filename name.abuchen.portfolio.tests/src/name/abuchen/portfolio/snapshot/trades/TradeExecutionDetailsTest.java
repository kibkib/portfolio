package name.abuchen.portfolio.snapshot.trades;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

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
import name.abuchen.portfolio.snapshot.trades.TradeExecutionDetails.ConversionRate;
import name.abuchen.portfolio.snapshot.trades.TradeExecutionDetails.DatedRate;

@SuppressWarnings("nls")
public class TradeExecutionDetailsTest
{
    private final LocalDate firstDate = LocalDate.of(2024, 1, 2);
    private final LocalDateTime dateTime = firstDate.atStartOfDay();
    private final Security security = new Security("US security", "USD");
    private final Portfolio portfolio = new Portfolio();

    @Test
    public void executionColumnsUseActualConversionFactorsWeightedGrossPricesAndNativeFees()
    {
        var client = new Client();
        var exchangeRate = new Security("Historical USD/CZK", "USD");
        exchangeRate.setTargetCurrencyCode("CZK");
        exchangeRate.addPrice(new SecurityPrice(firstDate, Values.Quote.factorize(22.004)));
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
        assertNull(result.purchases().commonRate());
        assertEquals(List.of(new DatedRate(firstDate, rate("USD", "22.004")),
                        new DatedRate(firstDate.plusDays(1), rate("CZK", "1"))), result.purchases().rates());
        assertEquals(rate("CZK", "1"), result.sales().commonRate());

        var usdConverter = converter.with("USD");
        var inUsd = TradeExecutionDetails.calculate(trade, usdConverter);
        assertNull(inUsd.purchases().commonRate());
        assertEquals(List.of(new DatedRate(firstDate, rate("USD", "1")),
                        new DatedRate(firstDate.plusDays(1), rate("CZK", "0.0416666667"))), inUsd.purchases().rates());
        assertEquals(rate("CZK", "0.04"), inUsd.sales().commonRate());
        var sale = trade.getTransactions().getLast().getTransaction();
        assertEquals(Money.of("USD", 49_400), sale.getMonetaryAmount(usdConverter));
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
            assertEquals(List.of(), unexecuted.rates());
            assertEquals(Quote.of("USD", Values.Quote.factorize(100)), executed.price());
        }
    }

    @Test
    public void dailyRateIsNotReconstructedFromRoundedAmounts()
    {
        var client = new Client();
        var exchangeRate = new Security("Historical USD/CZK", "USD");
        exchangeRate.setTargetCurrencyCode("CZK");
        exchangeRate.addPrice(new SecurityPrice(firstDate, Values.Quote.factorize(22.004)));
        client.addSecurity(exchangeRate);
        var converter = new CurrencyConverterImpl(new ExchangeRateProviderFactory(client), "CZK");
        var trade = new Trade(security, portfolio, Values.Share.factorize(1));
        var buy = new PortfolioTransaction(dateTime, "USD", 1, security, Values.Share.factorize(1), Type.BUY, 0, 0);
        trade.getTransactions().add(new TransactionPair<>(portfolio, buy));

        assertEquals(rate("USD", "22.004"), TradeExecutionDetails.calculate(trade, converter).purchases().commonRate());
        assertEquals(Money.of("CZK", 22), buy.getMonetaryAmount(converter));
    }

    private static ConversionRate rate(String currency, String value)
    {
        return new ConversionRate(currency, new BigDecimal(value));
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
