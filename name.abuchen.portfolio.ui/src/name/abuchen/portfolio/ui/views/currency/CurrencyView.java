package name.abuchen.portfolio.ui.views.currency;

import java.util.List;

import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.views.AbstractTabbedView;

public class CurrencyView extends AbstractTabbedView<AbstractTabbedView.Tab>
{
    private ExchangeRatesListTab exchangeRates;
    private CurrencyConverterTab converter;

    @Override
    protected String getDefaultTitle()
    {
        return Messages.LabelCurrencies;
    }

    @Override
    protected List<AbstractTabbedView.Tab> createTabs()
    {
        exchangeRates = make(ExchangeRatesListTab.class);
        converter = make(CurrencyConverterTab.class);
        return List.of(exchangeRates, converter);
    }

    @Override
    public void notifyModelUpdated()
    {
        if (exchangeRates != null)
            exchangeRates.refreshRates();
        if (converter != null)
            converter.refreshConversion();
    }
}
