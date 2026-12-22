package name.abuchen.portfolio.ui.views.dashboard;

import static org.junit.Assert.assertEquals;

import java.time.LocalDate;

import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.junit.Test;

import name.abuchen.portfolio.model.Account;
import name.abuchen.portfolio.model.AccountTransaction;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Dashboard;
import name.abuchen.portfolio.model.Portfolio;
import name.abuchen.portfolio.model.PortfolioTransaction;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.snapshot.ReportingPeriod;
import name.abuchen.portfolio.ui.views.dataseries.DataSeries;
import name.abuchen.portfolio.ui.views.dataseries.DataSeriesCache;

@SuppressWarnings("nls")
public class CurrencyPerformanceWidgetTest
{
    @Test
    public void standardAccountSelectionControlsBothAbsoluteIndicators()
    {
        var shell = new Shell(Display.getDefault());
        try
        {
            var client = new Client();
            client.setBaseCurrency("EUR");
            var account = new Account("Account");
            account.setCurrencyCode("EUR");
            client.addAccount(account);
            var start = LocalDate.of(2023, 1, 1);
            var end = start.plusDays(2);
            account.addTransaction(new AccountTransaction(start.atStartOfDay(), "EUR", Values.Amount.factorize(100),
                            null, AccountTransaction.Type.DEPOSIT));
            account.addTransaction(new AccountTransaction(end.atStartOfDay(), "EUR", Values.Amount.factorize(10),
                            null, AccountTransaction.Type.INTEREST));
            var portfolio = new Portfolio("Portfolio");
            portfolio.setReferenceAccount(account);
            client.addPortfolio(portfolio);
            var security = new Security("Sold security", "EUR");
            security.addPrice(new SecurityPrice(start, Values.Quote.factorize(100)));
            security.addPrice(new SecurityPrice(end, Values.Quote.factorize(130)));
            client.addSecurity(security);
            portfolio.addTransaction(new PortfolioTransaction(start.atStartOfDay(), "EUR", Values.Amount.factorize(100),
                            security, Values.Share.factorize(1), PortfolioTransaction.Type.DELIVERY_INBOUND, 0, 0));
            portfolio.addTransaction(new PortfolioTransaction(end.atStartOfDay(), "EUR", Values.Amount.factorize(130),
                            security, Values.Share.factorize(1), PortfolioTransaction.Type.DELIVERY_OUTBOUND, 0, 0));
            var factory = new ExchangeRateProviderFactory(client);
            var data = new DashboardData(client, new PreferenceStore(), null, factory, new DataSeriesCache(client, factory));
            data.setDefaultReportingPeriod(new ReportingPeriod.FromXtoY(start, end));
            for (var type : new DataSeries.Type[] { DataSeries.Type.PORTFOLIO, DataSeries.Type.PORTFOLIO_PLUS_ACCOUNT })
            {
                var series = data.getDataSeriesSet().getAvailableSeries().stream().filter(ds -> ds.getType() == type)
                                .findFirst().orElseThrow();
                var expected = Money.of("EUR", Values.Amount.factorize(type == DataSeries.Type.PORTFOLIO ? 30 : 40));
                assertEquals(expected, evaluate(WidgetFactory.DELTA, data, series));
                assertEquals(expected, evaluate(WidgetFactory.CURRENCY_NEUTRAL_ABSOLUTE, data, series));
                assertEquals(Money.of("EUR", 0), evaluate(WidgetFactory.CURRENCY_EFFECT_ABSOLUTE, data, series));
                assertEquals(evaluate(WidgetFactory.TTWROR, data, series),
                                evaluate(WidgetFactory.CURRENCY_NEUTRAL_TTWROR, data, series));
                assertEquals(0d, evaluate(WidgetFactory.CURRENCY_EFFECT_POINTS, data, series));
            }
        }
        finally
        {
            shell.dispose();
        }
    }

    private static Object evaluate(WidgetFactory factory, DashboardData data, DataSeries series)
    {
        var widget = factory.constructWidget();
        widget.getConfiguration().put(Dashboard.Config.DATA_SERIES.name(), series.getUUID());
        return factory.constructDelegate(widget, data).getUpdateTask().get();
    }

}
