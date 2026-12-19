package name.abuchen.portfolio.snapshot.filter;

import static org.junit.Assert.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.Test;

import name.abuchen.portfolio.model.Account;
import name.abuchen.portfolio.model.AccountTransaction;
import name.abuchen.portfolio.model.BuySellEntry;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Portfolio;
import name.abuchen.portfolio.model.PortfolioTransaction;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.model.Transaction.Unit;
import name.abuchen.portfolio.money.CurrencyConverterImpl;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.util.Interval;

@SuppressWarnings("nls")
public class NativeCurrencyPerformanceTest
{
    @Test
    public void usesStoredTradeRateWithNoEarlierExposure()
    {
        var client = new Client();
        client.setBaseCurrency("CZK");
        var start = LocalDate.of(2023, 1, 1);
        var buy = start.plusDays(2);
        var end = buy.plusDays(1);
        rates(client, "USD", "CZK", start, 24, 24, 25, 21);
        var security = new Security("USD investment", "USD");
        security.addPrice(new SecurityPrice(buy, Values.Quote.factorize(100)));
        security.addPrice(new SecurityPrice(end, Values.Quote.factorize(120)));
        client.addSecurity(security);
        var account = new Account("CZK");
        account.setCurrencyCode("CZK");
        client.addAccount(account);
        var portfolio = new Portfolio();
        portfolio.setReferenceAccount(account);
        client.addPortfolio(portfolio);
        trade(portfolio, account, security, buy, PortfolioTransaction.Type.BUY, "CZK", 2200, 100, 22);
        var converter = new CurrencyConverterImpl(new ExchangeRateProviderFactory(client), "CZK");

        var result = NativeCurrencyPerformance.calculate(client, security, converter, Interval.of(start, end));
        assertEquals(money("USD", 20), result.getDelta());
        assertEquals(money("CZK", 420), converter.convert(end, result.getDelta()));
        assertEquals(0.20, result.getTrueTimeWeightedRateOfReturn(), 1e-12);
        assertEquals(money("CZK", 2200), portfolio.getTransactions().get(0).getMonetaryAmount());
        var historical = NativeCurrencyPerformance.calculate(client, security, converter, Interval.of(buy, end));
        assertEquals(money("USD", 20), historical.getDelta());
        var earlierEnd = NativeCurrencyPerformance.calculate(client, security, converter, Interval.of(start, buy));
        assertEquals(money("USD", 0), earlierEnd.getDelta());
    }

    @Test
    public void usesForeignGrossAndUnitsForThirdCurrencyTradesAndDividends()
    {
        var client = new Client();
        client.setBaseCurrency("CZK");
        var start = LocalDate.of(2023, 1, 1);
        var day = start.plusDays(1);
        var end = day.plusDays(2);
        rates(client, "EUR", "USD", start, 1, 1, 1, 1);
        rates(client, "USD", "CZK", start, 24, 24, 22, 21);
        var security = new Security("USD investment", "USD");
        security.addPrice(new SecurityPrice(day, Values.Quote.factorize(100)));
        security.addPrice(new SecurityPrice(day.plusDays(1), Values.Quote.factorize(120)));
        security.addPrice(new SecurityPrice(end, Values.Quote.factorize(120)));
        client.addSecurity(security);
        var account = new Account("EUR");
        account.setCurrencyCode("EUR");
        client.addAccount(account);
        var portfolio = new Portfolio();
        portfolio.setReferenceAccount(account);
        client.addPortfolio(portfolio);
        var purchase = trade(portfolio, account, security, day, PortfolioTransaction.Type.BUY, "EUR", 80, 100, 0.8);
        ((BuySellEntry) purchase.getCrossEntry()).setAmount(money("EUR", 82).getAmount());
        purchase.addUnit(new Unit(Unit.Type.FEE, money("EUR", 2), money("USD", 2.5), BigDecimal.valueOf(0.8)));
        trade(portfolio, account, security, end, PortfolioTransaction.Type.SELL, "EUR", 96, 120, 0.8);
        var dividend = new AccountTransaction(day.plusDays(1).atStartOfDay(), "EUR", money("EUR", 4).getAmount(),
                        security, AccountTransaction.Type.DIVIDENDS);
        dividend.addUnit(new Unit(Unit.Type.GROSS_VALUE, money("EUR", 4.8), money("USD", 6), BigDecimal.valueOf(0.8)));
        dividend.addUnit(new Unit(Unit.Type.TAX, money("EUR", 0.8), money("USD", 1), BigDecimal.valueOf(0.8)));
        account.addTransaction(dividend);
        var converter = new CurrencyConverterImpl(new ExchangeRateProviderFactory(client), "CZK");
        var record = NativeCurrencyPerformance.calculate(client, security, converter, Interval.of(start, end));
        assertEquals(money("USD", 22.5), record.getDelta());
        assertEquals(money("CZK", 472.5), converter.convert(end, record.getDelta()));
    }

    private static PortfolioTransaction trade(Portfolio portfolio, Account account, Security security, LocalDate date,
                    PortfolioTransaction.Type type, String currency, double amount, double nativeAmount, double rate)
    {
        var entry = new BuySellEntry(portfolio, account);
        entry.setDate(date.atStartOfDay());
        entry.setSecurity(security);
        entry.setShares(Values.Share.factorize(1));
        entry.setMonetaryAmount(money(currency, amount));
        entry.setType(type);
        entry.getPortfolioTransaction().addUnit(new Unit(Unit.Type.GROSS_VALUE, money(currency, amount),
                        money(security.getCurrencyCode(), nativeAmount), BigDecimal.valueOf(rate)));
        entry.insert();
        return entry.getPortfolioTransaction();
    }

    private static void rates(Client client, String source, String target, LocalDate start, int... prices)
    {
        var exchange = new Security(source + "/" + target, source);
        exchange.setTargetCurrencyCode(target);
        for (int i = 0; i < prices.length; i++)
            exchange.addPrice(new SecurityPrice(start.plusDays(i), Values.Quote.factorize(prices[i])));
        client.addSecurity(exchange);
    }

    private static Money money(String currency, double amount)
    {
        return Money.of(currency, Values.Amount.factorize(amount));
    }
}
