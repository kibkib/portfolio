package name.abuchen.portfolio.ui.views.dashboard;

import static org.junit.Assert.assertEquals;

import java.time.LocalDate;

import org.junit.Test;

import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Dashboard;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.ui.wizards.security.EditSecurityModel;

@SuppressWarnings("nls")
public class ExchangeRateSeriesConfigTest
{
    @Test
    public void existingWidgetUsesTheNewSourceAfterEditingActivity()
    {
        var date = LocalDate.of(2024, 12, 31);
        var client = new Client();
        var custom = new Security("Custom rate", "EUR");
        custom.setTargetCurrencyCode("CHF");
        custom.addPrice(new SecurityPrice(date, Values.Quote.factorize(2)));
        client.addSecurity(custom);

        var widget = WidgetFactory.EXCHANGE_RATE.constructWidget();
        String key = Dashboard.Config.EXCHANGE_RATE_SERIES.name();
        widget.getConfiguration().put(key, "EUR/CHF");
        var delegate = WidgetFactory.EXCHANGE_RATE.constructDelegate(widget, new DashboardData(client));
        var config = delegate.get(ExchangeRateSeriesConfig.class);

        assertEquals(2, config.getSeries().lookupRate(date).orElseThrow().getValue().doubleValue(), 0);
        var edit = new EditSecurityModel(client, custom);
        edit.setRetired(true);
        edit.applyChanges();

        var standard = new ExchangeRateProviderFactory(new Client()).getTimeSeries("EUR", "CHF");
        assertEquals(standard.lookupRate(date), config.getSeries().lookupRate(date));
        assertEquals("EUR/CHF", widget.getConfiguration().get(key));

        edit.setRetired(false);
        edit.applyChanges();
        assertEquals(2, config.getSeries().lookupRate(date).orElseThrow().getValue().doubleValue(), 0);
    }
}
