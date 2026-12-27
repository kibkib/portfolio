package name.abuchen.portfolio.ui.views.dashboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.junit.Test;

import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Dashboard;
import name.abuchen.portfolio.ui.views.dataseries.DataSeries;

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

            var series = mock(DataSeries.class);
            when(series.getUUID()).thenReturn("selected");
            DataSeriesApplyToAll.applyToDashboard(series, board);

            String seriesKey = Dashboard.Config.DATA_SERIES.name();
            assertEquals("selected", first.getConfiguration().get(seriesKey));
            assertEquals("selected", second.getConfiguration().get(seriesKey));
            assertEquals("period", first.getConfiguration().get(Dashboard.Config.REPORTING_PERIOD.name()));
            assertFalse(unsupported.getConfiguration().containsKey(seriesKey));
            assertFalse(original.getConfiguration().containsKey(seriesKey));

            var individual = mock(DataSeries.class);
            when(individual.getUUID()).thenReturn("individual");
            firstConfig.setDataSeries(individual);
            assertEquals("individual", first.getConfiguration().get(seriesKey));
            assertEquals("selected", second.getConfiguration().get(seriesKey));
        }
        finally
        {
            shell.dispose();
        }
    }

    private DataSeriesConfig addWidget(Composite column, Dashboard.Widget widget, boolean supportsDataSeries)
    {
        WidgetDelegate<?> delegate = mock(WidgetDelegate.class);
        when(delegate.getWidget()).thenReturn(widget);
        when(delegate.getClient()).thenReturn(new Client());
        DataSeriesConfig config = supportsDataSeries
                        ? new DataSeriesConfig(delegate, false, true, null, "", Dashboard.Config.DATA_SERIES) : null;
        when(delegate.optionallyGet(DataSeriesConfig.class)).thenReturn(Optional.ofNullable(config));
        new Composite(column, SWT.NONE).setData(DashboardView.DELEGATE_KEY, delegate);
        return config;
    }
}
