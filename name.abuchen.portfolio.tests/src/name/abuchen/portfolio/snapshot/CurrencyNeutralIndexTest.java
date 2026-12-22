package name.abuchen.portfolio.snapshot;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import name.abuchen.portfolio.model.Account;
import name.abuchen.portfolio.model.AccountTransaction;
import name.abuchen.portfolio.model.AccountTransferEntry;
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
public class CurrencyNeutralIndexTest
{
    @Test
    public void reconcilesInternalCurrencyTransferAndRetainsExplicitFee()
    {
        var client = new Client();
        client.setBaseCurrency("CZK");
        var start = LocalDate.of(2023, 1, 1);
        var conversion = start.plusDays(1);
        var end = conversion.plusDays(1);
        var rate = new Security("USD/CZK", "USD");
        rate.setTargetCurrencyCode("CZK");
        rate.addPrice(new SecurityPrice(start, Values.Quote.factorize(22)));
        rate.addPrice(new SecurityPrice(conversion, Values.Quote.factorize(22)));
        rate.addPrice(new SecurityPrice(end, Values.Quote.factorize(21)));
        client.addSecurity(rate);
        var czk = new Account("CZK");
        czk.setCurrencyCode("CZK");
        client.addAccount(czk);
        var usd = new Account("USD");
        usd.setCurrencyCode("USD");
        client.addAccount(usd);
        czk.addTransaction(new AccountTransaction(start.atStartOfDay(), "CZK", money("CZK", 2200).getAmount(),
                        null, AccountTransaction.Type.DEPOSIT));
        var transfer = new AccountTransferEntry(czk, usd);
        transfer.setDate(conversion.atStartOfDay());
        transfer.getSourceTransaction().setMonetaryAmount(money("CZK", 2200));
        transfer.getTargetTransaction().setMonetaryAmount(money("USD", 100));
        transfer.insert();
        var converter = new CurrencyConverterImpl(new ExchangeRateProviderFactory(client), "CZK");
        var interval = Interval.of(start, end);

        var actual = PerformanceIndex.forClient(client, converter, interval, new ArrayList<>());
        assertEquals(2100d / 2200 - 1, actual.getFinalAccumulatedPercentage(), 1e-12);
        assertEquals(0, CurrencyNeutralIndex.calculate(actual), 1e-12);
        assertEquals(0, CurrencyNeutralIndex.calculateIrr(actual), 1e-12);
        assertEquals(0L, CurrencyNeutralIndex.calculateIndex(actual).calculateDelta()[2]);

        usd.addTransaction(new AccountTransaction(end.atStartOfDay(), "USD", money("USD", 1).getAmount(),
                        null, AccountTransaction.Type.FEES));
        actual = PerformanceIndex.forClient(client, converter, interval, new ArrayList<>());
        assertEquals(-0.01, CurrencyNeutralIndex.calculate(actual), 1e-12);
        assertEquals(money("CZK", -21).getAmount(), CurrencyNeutralIndex.calculateIndex(actual).calculateDelta()[2]);
        assertEquals(money("USD", 100), transfer.getTargetTransaction().getMonetaryAmount());
    }

    @Test
    public void keepsAnExplicitTransferFeeInTheFirstDayReturn()
    {
        var client = new Client();
        client.setBaseCurrency("CZK");
        var start = LocalDate.of(2023, 1, 1);
        var end = start.plusDays(1);
        var rate = new Security("USD/CZK", "USD");
        rate.setTargetCurrencyCode("CZK");
        rate.addPrice(new SecurityPrice(start, Values.Quote.factorize(22)));
        rate.addPrice(new SecurityPrice(end, Values.Quote.factorize(21)));
        client.addSecurity(rate);
        var czk = new Account("CZK");
        czk.setCurrencyCode("CZK");
        client.addAccount(czk);
        var usd = new Account("USD");
        usd.setCurrencyCode("USD");
        client.addAccount(usd);
        czk.addTransaction(new AccountTransaction(start.atStartOfDay(), "CZK", money("CZK", 2210).getAmount(),
                        null, AccountTransaction.Type.DEPOSIT));
        var transfer = new AccountTransferEntry(czk, usd);
        transfer.setDate(end.atStartOfDay());
        transfer.getSourceTransaction().setMonetaryAmount(money("CZK", 2210));
        transfer.getSourceTransaction().addUnit(new Unit(Unit.Type.FEE, money("CZK", 10)));
        transfer.getTargetTransaction().setMonetaryAmount(money("USD", 100));
        transfer.insert();
        var converter = new CurrencyConverterImpl(new ExchangeRateProviderFactory(client), "CZK");
        var actual = PerformanceIndex.forClient(client, converter, Interval.of(start, end), new ArrayList<>());
        assertEquals(-10d / 2210, CurrencyNeutralIndex.calculate(actual), 1e-12);
    }

    @Test
    public void agreesWithStandardIrrWithoutFxAndKeepsActualCashDates()
    {
        var client = new Client();
        var account = new Account("Cash");
        account.setCurrencyCode("EUR");
        client.addAccount(account);
        var start = LocalDate.of(2023, 1, 1);
        var end = start.plusYears(1);
        for (var entry : List.of(
                        new AccountTransaction(start.atStartOfDay(), "EUR", 10000, null, AccountTransaction.Type.DEPOSIT),
                        new AccountTransaction(start.plusMonths(3).atStartOfDay(), "EUR", 3000, null,
                                        AccountTransaction.Type.DEPOSIT),
                        new AccountTransaction(start.plusMonths(6).atStartOfDay(), "EUR", 2000, null,
                                        AccountTransaction.Type.REMOVAL),
                        new AccountTransaction(end.atStartOfDay(), "EUR", 2000, null, AccountTransaction.Type.INTEREST),
                        new AccountTransaction(end.atStartOfDay(), "EUR", 300, null, AccountTransaction.Type.TAXES),
                        new AccountTransaction(end.atStartOfDay(), "EUR", 200, null, AccountTransaction.Type.FEES)))
            account.addTransaction(entry);

        var converter = new CurrencyConverterImpl(new ExchangeRateProviderFactory(client), "EUR");
        var index = PerformanceIndex.forClient(client, converter, Interval.of(start, end), new ArrayList<>());
        assertEquals(index.getPerformanceIRR(), CurrencyNeutralIndex.calculateIrr(index), 1e-12);
    }

    @Test
    public void combinesFixedClosingValuesAndCashFlowsFromMultipleCurrencies()
    {
        var client = new Client();
        var start = LocalDate.of(2023, 1, 1);
        var firstFlow = start.plusDays(1);
        var end = firstFlow.plusYears(1);
        var rate = new Security("USD/EUR", "USD");
        rate.setTargetCurrencyCode("EUR");
        rate.addPrice(new SecurityPrice(firstFlow, Values.Quote.factorize(0.9)));
        rate.addPrice(new SecurityPrice(end, Values.Quote.factorize(0.8)));
        client.addSecurity(rate);

        var account = new Account("EUR");
        account.setCurrencyCode("EUR");
        client.addAccount(account);
        var portfolio = new Portfolio();
        portfolio.setReferenceAccount(account);
        client.addPortfolio(portfolio);
        for (String currency : List.of("USD", "EUR"))
        {
            var security = new Security(currency + " stock", currency);
            security.addPrice(new SecurityPrice(firstFlow, Values.Quote.factorize(100)));
            security.addPrice(new SecurityPrice(end, Values.Quote.factorize(currency.equals("USD") ? 150 : 100)));
            client.addSecurity(security);
            portfolio.addTransaction(new PortfolioTransaction(firstFlow.atStartOfDay(), currency,
                            money(currency, 100).getAmount(), security, Values.Share.factorize(1),
                            PortfolioTransaction.Type.DELIVERY_INBOUND, 0, 0));
        }

        for (String currency : List.of("EUR", "USD", "CZK"))
        {
            client.setBaseCurrency(currency);
            var converter = new CurrencyConverterImpl(new ExchangeRateProviderFactory(client), currency);
            var index = PerformanceIndex.forClient(client, converter, Interval.of(start, end), new ArrayList<>());
            assertEquals(220d / 180 - 1, CurrencyNeutralIndex.calculateIrr(index), 1e-10);
        }
    }

    @Test
    public void preservesSelectedPortfolioHistoryAndStandardSecurityTaxTreatment()
    {
        var client = new Client();
        client.setBaseCurrency("EUR");
        var start = LocalDate.of(2023, 1, 1);
        var end = start.plusDays(3);
        var account = new Account("Reference account");
        account.setCurrencyCode("EUR");
        client.addAccount(account);
        var portfolio = new Portfolio();
        portfolio.setReferenceAccount(account);
        client.addPortfolio(portfolio);
        var security = new Security("Sold security", "EUR");
        security.addPrice(new SecurityPrice(start, Values.Quote.factorize(100)));
        security.addPrice(new SecurityPrice(end, Values.Quote.factorize(130)));
        client.addSecurity(security);
        portfolio.addTransaction(new PortfolioTransaction(start.atStartOfDay(), "EUR", money("EUR", 100).getAmount(),
                        security, Values.Share.factorize(1), PortfolioTransaction.Type.DELIVERY_INBOUND, 0, 0));
        portfolio.addTransaction(new PortfolioTransaction(end.atStartOfDay(), "EUR", money("EUR", 130).getAmount(),
                        security, Values.Share.factorize(1), PortfolioTransaction.Type.DELIVERY_OUTBOUND, 0, 0));
        var dividend = new AccountTransaction(start.plusDays(1).atStartOfDay(), "EUR", money("EUR", 6).getAmount(),
                        security, AccountTransaction.Type.DIVIDENDS);
        dividend.addUnit(new Unit(Unit.Type.TAX, money("EUR", 4)));
        account.addTransaction(dividend);
        account.addTransaction(new AccountTransaction(start.plusDays(1).atStartOfDay(), "EUR", money("EUR", 2).getAmount(),
                        security, AccountTransaction.Type.FEES));
        account.addTransaction(new AccountTransaction(start.plusDays(1).atStartOfDay(), "EUR", money("EUR", 7).getAmount(),
                        null, AccountTransaction.Type.INTEREST));
        var converter = new CurrencyConverterImpl(new ExchangeRateProviderFactory(client), "EUR");
        var period = Interval.of(start, end);

        var depot = PerformanceIndex.forPortfolio(client, converter, portfolio, period, new ArrayList<>());
        var investment = PerformanceIndex.forInvestment(client, converter, security, period, new ArrayList<>());
        var depotWithCash = PerformanceIndex.forPortfolioPlusAccount(client, converter, portfolio, period, new ArrayList<>());
        assertEquals(money("EUR", 34).getAmount(), depot.calculateDelta()[3]);
        assertEquals(money("EUR", 38).getAmount(), investment.calculateDelta()[3]);
        assertEquals(money("EUR", 41).getAmount(), depotWithCash.calculateDelta()[3]);
        for (var index : new PerformanceIndex[] { depot, investment, depotWithCash })
        {
            var neutral = CurrencyNeutralIndex.calculateIndex(index);
            assertArrayEquals(index.calculateDelta(), neutral.calculateDelta());
            assertEquals(index.getFinalAccumulatedPercentage(), neutral.getFinalAccumulatedPercentage(), 0);
        }
    }

    private static Money money(String currency, double amount)
    {
        return Money.of(currency, Values.Amount.factorize(amount));
    }

    @Test
    public void chainsOneGroupIndexForSecuritiesInTwoCurrencies()
    {
        var client = new Client();
        client.setBaseCurrency("CZK");
        var start = LocalDate.of(2023, 1, 1);
        var purchase = start.plusDays(1);
        var end = purchase.plusDays(1);
        var account = new Account("CZK");
        account.setCurrencyCode("CZK");
        client.addAccount(account);
        var portfolio = new Portfolio();
        portfolio.setReferenceAccount(account);
        client.addPortfolio(portfolio);
        for (String currency : new String[] { "USD", "EUR" })
        {
            var rate = new Security(currency + "/CZK", currency);
            rate.setTargetCurrencyCode("CZK");
            rate.addPrice(new SecurityPrice(purchase, Values.Quote.factorize(24)));
            rate.addPrice(new SecurityPrice(end, Values.Quote.factorize(currency.equals("USD") ? 21 : 25)));
            client.addSecurity(rate);
            var security = new Security(currency + " stock", currency);
            security.addPrice(new SecurityPrice(purchase, Values.Quote.factorize(100)));
            security.addPrice(new SecurityPrice(end, Values.Quote.factorize(120)));
            client.addSecurity(security);
            portfolio.addTransaction(new PortfolioTransaction(purchase.atStartOfDay(), currency,
                            money(currency, 100).getAmount(), security, Values.Share.factorize(1),
                            PortfolioTransaction.Type.DELIVERY_INBOUND, 0, 0));
        }
        var converter = new CurrencyConverterImpl(new ExchangeRateProviderFactory(client), "CZK");
        var actual = PerformanceIndex.forClient(client, converter, Interval.of(start, end), new ArrayList<>());
        assertEquals(0.20, CurrencyNeutralIndex.calculate(actual), 1e-12);
    }
}
