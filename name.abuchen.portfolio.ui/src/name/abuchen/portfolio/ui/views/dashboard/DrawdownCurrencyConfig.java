package name.abuchen.portfolio.ui.views.dashboard;

import java.text.MessageFormat;

import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IMenuManager;

import name.abuchen.portfolio.model.Dashboard.Config;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.snapshot.CurrencyNeutralIndex;
import name.abuchen.portfolio.snapshot.PerformanceIndex;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.util.SimpleAction;
import name.abuchen.portfolio.ui.views.dataseries.DataSeries;
import name.abuchen.portfolio.util.Interval;

public final class DrawdownCurrencyConfig implements WidgetConfig
{
    private final WidgetDelegate<?> delegate;

    public DrawdownCurrencyConfig(WidgetDelegate<?> delegate)
    {
        this.delegate = delegate;
    }

    public boolean isEnabled()
    {
        return Boolean.parseBoolean(delegate.getWidget().getConfiguration().get(Config.FLAG_EXCLUDE_DRAWDOWN_FX.name()));
    }

    void setEnabled(boolean enabled)
    {
        delegate.updateLabelAndRefresh(() -> delegate.getWidget().getConfiguration()
                        .put(Config.FLAG_EXCLUDE_DRAWDOWN_FX.name(), Boolean.toString(enabled)));
    }

    public PerformanceIndex calculateIndex(DataSeries series, Interval period)
    {
        var data = delegate.getDashboardData();
        if (!isEnabled())
            return data.calculate(series, period);

        if (series.getType() == DataSeries.Type.SECURITY_BENCHMARK)
        {
            // Keep the benchmark's date alignment and reprice it with the neutral client's converter.
            var clientSeries = data.getDataSeriesSet().getAvailableSeries().stream()
                            .filter(candidate -> candidate.getType() == DataSeries.Type.CLIENT).findFirst().orElseThrow();
            var neutralClient = CurrencyNeutralIndex.calculateIndex(data.calculate(clientSeries, period));
            return PerformanceIndex.forSecurity(neutralClient, (Security) series.getInstance());
        }

        return CurrencyNeutralIndex.calculateIndex(data.calculate(series, period));
    }

    @Override
    public void menuAboutToShow(IMenuManager manager)
    {
        var action = new SimpleAction(Messages.LabelDrawdownExcludeFx, IAction.AS_CHECK_BOX, event -> setEnabled(!isEnabled()));
        action.setChecked(isEnabled());
        manager.add(action);
    }

    @Override
    public String getLabel()
    {
        return MessageFormat.format(Messages.LabelColonSeparated, Messages.LabelDrawdownExcludeFx,
                        isEnabled() ? Messages.LabelYes : Messages.LabelNo);
    }

    @Override
    public String getDataSeriesLabel()
    {
        return isEnabled() ? Messages.LabelDrawdownExcludingFx : ""; //$NON-NLS-1$
    }
}
