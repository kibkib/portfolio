package name.abuchen.portfolio.ui.views;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import java.time.LocalDate;
import java.util.List;

import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.swt.widgets.Display;
import org.junit.Test;

import name.abuchen.portfolio.junit.SecurityBuilder;
import name.abuchen.portfolio.junit.TaxonomyBuilder;
import name.abuchen.portfolio.math.IRR;
import name.abuchen.portfolio.model.Account;
import name.abuchen.portfolio.model.AccountTransaction;
import name.abuchen.portfolio.model.BuySellEntry;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Dashboard;
import name.abuchen.portfolio.model.Portfolio;
import name.abuchen.portfolio.model.PortfolioTransaction;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.model.Transaction.Unit;
import name.abuchen.portfolio.money.CurrencyConverterImpl;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.snapshot.ReportingPeriod;
import name.abuchen.portfolio.snapshot.filter.PortfolioClientFilter;
import name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.CurrencyMetric;
import name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.Element;
import name.abuchen.portfolio.ui.views.StatementOfAssetsViewer.Model;
import name.abuchen.portfolio.ui.views.dashboard.DashboardData;
import name.abuchen.portfolio.ui.views.dashboard.WidgetFactory;
import name.abuchen.portfolio.ui.views.dataseries.DataSeries;
import name.abuchen.portfolio.ui.views.dataseries.DataSeriesCache;
import name.abuchen.portfolio.util.Interval;

@SuppressWarnings("nls")
public class CurrencyNeutralIrrTest
{
    private static final String USD = "USD";
    private static final LocalDate START = LocalDate.of(2023, 1, 1);
    private static final LocalDate END = LocalDate.of(2024, 1, 2);
    private static final double TOLERANCE = 1e-10;

    @Test
    public void widgetAndColumnAgreeForASecurityAndFilteredPortfolioInEachReportCurrency()
    {
        Display.getDefault();
        var client = new Client();
        var account = new Account("Selected cash");
        account.setCurrencyCode(USD);
        client.addAccount(account);
        addCashEntry(account, null, START, 1000, AccountTransaction.Type.DEPOSIT);

        var excluded = new Account("Excluded cash");
        excluded.setCurrencyCode(USD);
        client.addAccount(excluded);
        addCashEntry(excluded, null, START, 500, AccountTransaction.Type.DEPOSIT);
        addCashEntry(excluded, null, END, 500, AccountTransaction.Type.INTEREST);

        var portfolio = new Portfolio("Selected portfolio");
        portfolio.setReferenceAccount(account);
        client.addPortfolio(portfolio);
        var taxonomy = new TaxonomyBuilder().addClassification("Stocks").addTo(client);
        var firstBuy = START.plusDays(1);
        var secondBuy = START.plusMonths(2);
        var sale = START.plusMonths(4);
        var dividendDate = START.plusMonths(6);
        var feeDate = START.plusMonths(8);
        var security = new SecurityBuilder(USD).addPrice(firstBuy.toString(), Values.Quote.factorize(100))
                        .addPrice(END.toString(), Values.Quote.factorize(140)).assign(taxonomy, "Stocks", 10000).addTo(client);

        addTrade(portfolio, account, security, firstBuy, PortfolioTransaction.Type.BUY, 2, 202, 1, 1);
        addTrade(portfolio, account, security, secondBuy, PortfolioTransaction.Type.BUY, 1, 112, 1, 1);
        addTrade(portfolio, account, security, sale, PortfolioTransaction.Type.SELL, 1, 127, 1, 2);
        var dividend = addCashEntry(account, security, dividendDate, 8, AccountTransaction.Type.DIVIDENDS);
        dividend.addUnit(new Unit(Unit.Type.TAX, money(2)));
        addCashEntry(account, security, feeDate, 2, AccountTransaction.Type.FEES);
        addCashEntry(account, security, feeDate, 1, AccountTransaction.Type.TAXES);
        addExchangeRates(client, "EUR", 0.9, 0.8);
        addExchangeRates(client, "CZK", 22, 24);

        var interval = Interval.of(START, END);
        var filter = new PortfolioClientFilter(portfolio, account);
        // Existing security IRR excludes taxes and keeps explicitly charged fees.
        double expectedSecurity = IRR.calculate(List.of(firstBuy, secondBuy, sale, dividendDate, feeDate, END),
                        List.of(-201.0, -111.0, 129.0, 10.0, -2.0, 280.0));
        double expectedPortfolio = Math.pow(1098d / 1000, 365d / interval.getDays()) - 1;
        for (String currency : List.of("CZK", USD, "EUR"))
        {
            client.setBaseCurrency(currency);
            var factory = new ExchangeRateProviderFactory(client);
            var converter = new CurrencyConverterImpl(factory, currency);
            var model = new Model(new PreferenceStore(), client, filter, converter, END, taxonomy);
            var row = model.getElements().stream().filter(Element::isSecurity).findFirst().orElseThrow();
            var total = model.getElements().stream().filter(Element::isGroupByTaxonomy).findFirst().orElseThrow();
            var data = new DashboardData(client, new PreferenceStore(), null, factory, new DataSeriesCache(client, factory));
            data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(interval));

            assertEquals(expectedSecurity, (Double) model.currencyValue(row, currency, interval, CurrencyMetric.IRR), TOLERANCE);
            assertEquals(expectedSecurity, widgetIrr(data, DataSeries.Type.SECURITY, security), TOLERANCE);
            assertEquals(expectedPortfolio, (Double) model.currencyValue(total, currency, interval, CurrencyMetric.IRR), TOLERANCE);
            assertEquals(expectedPortfolio, widgetIrr(data, DataSeries.Type.PORTFOLIO_PLUS_ACCOUNT, portfolio), TOLERANCE);
            assertNotEquals(expectedPortfolio, widgetIrr(data, DataSeries.Type.CLIENT, null), TOLERANCE);
            assertEquals(0.4, widgetIrr(data, DataSeries.Type.SECURITY_BENCHMARK, security), TOLERANCE);
        }
    }

    private static double widgetIrr(DashboardData data, DataSeries.Type type, Object instance)
    {
        var series = data.getDataSeriesSet().getAvailableSeries().stream().filter(item -> item.getType() == type
                        && (instance == null || item.getInstance() == instance)).findFirst().orElseThrow();
        var factory = WidgetFactory.CURRENCY_NEUTRAL_IRR;
        var widget = factory.constructWidget();
        widget.getConfiguration().put(Dashboard.Config.DATA_SERIES.name(), series.getUUID());
        return (Double) factory.constructDelegate(widget, data).getUpdateTask().get();
    }

    private static void addTrade(Portfolio portfolio, Account account, Security security, LocalDate date,
                    PortfolioTransaction.Type type, int shares, int amount, int fee, int tax)
    {
        var entry = new BuySellEntry(portfolio, account);
        entry.setDate(date.atStartOfDay());
        entry.setType(type);
        entry.setSecurity(security);
        entry.setShares(Values.Share.factorize(shares));
        entry.setMonetaryAmount(money(amount));
        entry.getPortfolioTransaction().addUnit(new Unit(Unit.Type.FEE, money(fee)));
        entry.getPortfolioTransaction().addUnit(new Unit(Unit.Type.TAX, money(tax)));
        entry.insert();
    }

    private static AccountTransaction addCashEntry(Account account, Security security, LocalDate date, int amount,
                    AccountTransaction.Type type)
    {
        var entry = new AccountTransaction(date.atStartOfDay(), USD, money(amount).getAmount(), security, type);
        account.addTransaction(entry);
        return entry;
    }

    private static Money money(int amount)
    {
        return Money.of(USD, Values.Amount.factorize(amount));
    }

    private static void addExchangeRates(Client client, String target, double opening, double closing)
    {
        var rate = new Security("USD/" + target, USD);
        rate.setTargetCurrencyCode(target);
        rate.addPrice(new SecurityPrice(START, Values.Quote.factorize(opening)));
        rate.addPrice(new SecurityPrice(END, Values.Quote.factorize(closing)));
        client.addSecurity(rate);
    }
}
