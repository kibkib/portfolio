package name.abuchen.portfolio.ui.views;

import static org.junit.Assert.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.eclipse.jface.preference.PreferenceStore;
import org.junit.Test;

import name.abuchen.portfolio.junit.SecurityBuilder;
import name.abuchen.portfolio.junit.TaxonomyBuilder;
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
import name.abuchen.portfolio.snapshot.filter.ClientFilter;
import name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.CurrencyMetric;
import name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.Element;
import name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.Model;
import name.abuchen.portfolio.util.Interval;

@SuppressWarnings("nls")
public class StatementOfAssetsCurrencyColumnsTest
{
    @Test
    public void computesNativePerformanceAndConvertsTheAmountAtPeriodEnd()
    {
        var client = new Client();
        client.setBaseCurrency("CZK");
        var start = LocalDate.of(2023, 1, 1);
        var buy = start.plusDays(2);
        var end = buy.plusDays(1);
        var rate = new Security("USD/CZK", "USD");
        rate.setTargetCurrencyCode("CZK");
        rate.addPrice(new SecurityPrice(start, Values.Quote.factorize(24)));
        rate.addPrice(new SecurityPrice(buy, Values.Quote.factorize(22)));
        rate.addPrice(new SecurityPrice(end, Values.Quote.factorize(21)));
        client.addSecurity(rate);
        var taxonomy = new TaxonomyBuilder().addClassification("stocks").addTo(client);
        var security = new SecurityBuilder("USD").addPrice(buy.toString(), Values.Quote.factorize(100))
                        .addPrice(end.toString(), Values.Quote.factorize(120)).assign(taxonomy, "stocks", 5000)
                        .addTo(client);
        var account = new Account("CZK");
        account.setCurrencyCode("CZK");
        client.addAccount(account);
        account.addTransaction(new AccountTransaction(start.atStartOfDay(), "CZK", czk(2200).getAmount(), null,
                        AccountTransaction.Type.DEPOSIT));
        var portfolio = new Portfolio();
        portfolio.setReferenceAccount(account);
        client.addPortfolio(portfolio);
        var entry = new BuySellEntry(portfolio, account);
        entry.setDate(buy.atStartOfDay());
        entry.setSecurity(security);
        entry.setShares(Values.Share.factorize(1));
        entry.setMonetaryAmount(czk(2200));
        entry.setType(PortfolioTransaction.Type.BUY);
        entry.getPortfolioTransaction().addUnit(new Unit(Unit.Type.GROSS_VALUE, czk(2200),
                        Money.of("USD", Values.Amount.factorize(100)), BigDecimal.valueOf(22)));
        entry.insert();

        var converter = new CurrencyConverterImpl(new ExchangeRateProviderFactory(client), "CZK");
        var model = new Model(new PreferenceStore(), client, ClientFilter.NO_FILTER, converter, end, taxonomy);
        var interval = Interval.of(start, end);
        for (var row : model.getElements().stream().filter(Element::isGroupByTaxonomy).toList())
        {
            assertEquals(czk(420), model.currencyValue(row, "CZK", interval, CurrencyMetric.ABSOLUTE));
            assertEquals(czk(-100), model.currencyValue(row, "CZK", interval, CurrencyMetric.ABSOLUTE_EFFECT));
            assertEquals(0.20, (Double) model.currencyValue(row, "CZK", interval, CurrencyMetric.TTWROR), 1e-12);
            assertEquals(320d / 2200 - 0.20, (Double) model.currencyValue(row, "CZK", interval,
                            CurrencyMetric.POINTS_EFFECT), 1e-12);
        }
        for (var row : model.getElements().stream().filter(Element::isSecurity).toList())
        {
            assertEquals(czk(210), model.currencyValue(row, "CZK", interval, CurrencyMetric.ABSOLUTE));
            assertEquals(czk(-50), model.currencyValue(row, "CZK", interval, CurrencyMetric.ABSOLUTE_EFFECT));
            assertEquals(0.20, (Double) model.currencyValue(row, "CZK", interval, CurrencyMetric.TTWROR), 1e-12);
            assertEquals(320d / 2200 - 0.20, (Double) model.currencyValue(row, "CZK", interval,
                            CurrencyMetric.POINTS_EFFECT), 1e-12);
        }
    }

    private static Money czk(double amount)
    {
        return Money.of("CZK", Values.Amount.factorize(amount));
    }
}
