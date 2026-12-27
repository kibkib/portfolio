package name.abuchen.portfolio.ui.views.dashboard;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;

import name.abuchen.portfolio.model.Dashboard;
import name.abuchen.portfolio.money.CurrencyUnit;
import name.abuchen.portfolio.money.ExchangeRateProvider;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.ExchangeRateTimeSeries;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.util.LabelOnly;
import name.abuchen.portfolio.ui.util.SimpleAction;

public class ExchangeRateSeriesConfig implements WidgetConfig
{
    private final WidgetDelegate<?> delegate;
    private final ExchangeRateProviderFactory factory;
    private List<ExchangeRateTimeSeries> available;
    private ExchangeRateTimeSeries preferred;
    private ExchangeRateTimeSeries series;
    private long revision = -1;

    public ExchangeRateSeriesConfig(WidgetDelegate<?> delegate)
    {
        this.delegate = delegate;

        this.factory = delegate.getDashboardData().getExchangeRateProviderFactory();
        refreshSeries();
    }

    private void refreshSeries()
    {
        long currentRevision = factory.getCacheRevision();
        if (revision == currentRevision)
            return;

        available = factory.getAvailableTimeSeries().stream()
                        .sorted(Comparator.comparing(ExchangeRateTimeSeries::getBaseCurrency)
                                        .thenComparing(ExchangeRateTimeSeries::getTermCurrency)).toList();

        String code = delegate.getWidget().getConfiguration().get(Dashboard.Config.EXCHANGE_RATE_SERIES.name());
        int slash = code != null ? code.indexOf('/') : -1;
        String base = slash > 0 ? code.substring(0, slash) : CurrencyUnit.EUR;
        String term = slash > 0 ? code.substring(slash + 1) : CurrencyUnit.USD;

        series = available.stream().filter(t -> sameSource(t, preferred)).findFirst()
                        .orElseGet(() -> factory.getTimeSeries(base, term));
        revision = currentRevision;
    }

    private static boolean sameSource(ExchangeRateTimeSeries series, ExchangeRateTimeSeries other)
    {
        return other != null && series.getBaseCurrency().equals(other.getBaseCurrency())
                        && series.getTermCurrency().equals(other.getTermCurrency())
                        && series.getProvider().equals(other.getProvider()) && series.getLabel().equals(other.getLabel());
    }

    @Override
    public void menuAboutToShow(IMenuManager manager)
    {
        manager.appendToGroup(DashboardView.INFO_MENU_GROUP_NAME, new LabelOnly(getLabel()));

        MenuManager subMenu = new MenuManager(Messages.LabelExchangeRate);

        available.stream().forEach(ts -> {
            SimpleAction action = new SimpleAction(ts.getLabel(), a -> delegate.updateLabelAndRefresh(() -> {
                preferred = ts;
                series = ts;
                String code = ts.getBaseCurrency() + '/' + ts.getTermCurrency();
                delegate.getWidget().getConfiguration().put(Dashboard.Config.EXCHANGE_RATE_SERIES.name(), code);
            }));
            action.setChecked(sameSource(ts, series));
            subMenu.add(action);
        });

        manager.add(subMenu);
    }

    @Override
    public String getLabel()
    {
        ExchangeRateTimeSeries selected = getSeries();
        Optional<ExchangeRateProvider> provider = selected.getProvider();
        return provider.isPresent() ? selected.getLabel() + ' ' + provider.get().getName() : selected.getLabel();
    }

    public ExchangeRateTimeSeries getSeries()
    {
        refreshSeries();
        return series;
    }

    @Override
    public String getDataSeriesLabel()
    {
        return getSeries().getLabel();
    }
}
