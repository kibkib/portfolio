package name.abuchen.portfolio.ui.views.dashboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.util.function.Supplier;

import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.junit.Test;

import name.abuchen.portfolio.model.Account;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Dashboard;
import name.abuchen.portfolio.ui.views.dataseries.DataSeries;
import name.abuchen.portfolio.ui.views.dataseries.DataSeriesSet;

@SuppressWarnings("nls")
public class DataSeriesApplyToAllTest
{
    @Test
    public void updatesSupportedWidgetsAcrossColumnsOfOnlyTheSelectedDashboard()
    {
        Shell shell = new Shell(Display.getDefault());
        try
        {
            var board = new Composite(shell, SWT.NONE);
            var firstColumn = new Composite(board, SWT.NONE);
            var secondColumn = new Composite(board, SWT.NONE);
            var otherBoard = new Composite(shell, SWT.NONE);
            var otherColumn = new Composite(otherBoard, SWT.NONE);

            var first = new Dashboard.Widget();
            first.getConfiguration().put(Dashboard.Config.REPORTING_PERIOD.name(), "period");
            var original = first.copy();
            var second = new Dashboard.Widget();
            var unsupported = new Dashboard.Widget();
            var firstConfig = addWidget(firstColumn, first, true);
            addWidget(secondColumn, second, true);
            addWidget(secondColumn, unsupported, false);
            addWidget(otherColumn, original, true);
            new Composite(secondColumn, SWT.NONE); // column menu filler

            var client = new Client();
            var account = new Account();
            account.setName("Savings");
            client.addAccount(account);
            var seriesSet = new DataSeriesSet(client, new PreferenceStore(), DataSeries.UseCase.RETURN_VOLATILITY);
            var series = seriesSet.getAvailableSeries().stream().filter(ds -> ds.getType() == DataSeries.Type.ACCOUNT)
                            .findFirst().orElseThrow();
            DataSeriesApplyToAll.applyToDashboard(series, board);

            String seriesKey = Dashboard.Config.DATA_SERIES.name();
            assertEquals(series.getUUID(), first.getConfiguration().get(seriesKey));
            assertEquals(series.getUUID(), second.getConfiguration().get(seriesKey));
            assertEquals("period", first.getConfiguration().get(Dashboard.Config.REPORTING_PERIOD.name()));
            assertEquals("Custom title", first.getLabel());
            assertFalse(unsupported.getConfiguration().containsKey(seriesKey));
            assertFalse(original.getConfiguration().containsKey(seriesKey));

            var individual = seriesSet.getAvailableSeries().stream().filter(ds -> ds.getType() == DataSeries.Type.CLIENT)
                            .findFirst().orElseThrow();
            firstConfig.setDataSeries(individual);
            assertEquals(individual.getUUID(), first.getConfiguration().get(seriesKey));
            assertEquals(series.getUUID(), second.getConfiguration().get(seriesKey));
        }
        finally
        {
            shell.dispose();
        }
    }

    private DataSeriesConfig addWidget(Composite column, Dashboard.Widget widget, boolean supportsDataSeries)
    {
        widget.setType(WidgetFactory.TTWROR.name());
        widget.setLabel("Custom title");

        var control = new Composite(column, SWT.NONE);
        var delegate = new WidgetDelegate<Object>(widget, new DashboardData(new Client()))
        {
            @Override
            public Composite createControl(Composite parent, DashboardResources resources)
            {
                return control;
            }

            @Override
            public Supplier<Object> getUpdateTask()
            {
                return () -> null;
            }

            @Override
            public void update(Object data)
            {
                // No calculation is needed to verify the saved widget configuration.
            }

            @Override
            public Control getTitleControl()
            {
                return control;
            }
        };
        control.setData(DashboardView.DELEGATE_KEY, delegate);

        if (!supportsDataSeries)
            return null;

        var config = new DataSeriesConfig(delegate, false, true, null, "", Dashboard.Config.DATA_SERIES);
        delegate.addConfig(config);
        return config;
    }
}
